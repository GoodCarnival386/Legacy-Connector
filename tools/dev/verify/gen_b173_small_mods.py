#!/usr/bin/env python3
"""Writes tools/dev/verify/scenarios/b173-small-mods.txt: Beta 1.7.3 small-mod sweep checks in a hidden client.

The mods construct or extend Beta vanilla classes the shim used to synthesize (SaplingBlock, DoorItem, MushroomStewItem, StoneBlock,
GlowstoneClusterFeature) or override the entity save envelope (write/read). Each step runs the original mod code on the server thread:
- HOE: IndustrialCraft 1.00's ItemIC2Hoe (a Beta ItemHoe subclass) tills grass through its modern item and wears one point in survival;
- CLAY: a Clay Soldier is hosted and keeps the team its write/read envelope override saves (the team picks its texture);
- GLOW: a Glowstone Seeds seed at full growth under netherrack turns into a glowstone cluster (Beta WorldGenLightStone1);
- STEW: the Potatoes mod's soup (a Beta ItemSoup) leaves an empty bowl;
- LIGHT: IC2's luminator path, World.queueLightUpdate, runs without a stub.
Jar fragments resolve through SEARCH_EXTRA (the Beta test jars are user-supplied and never committed).
"""
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "scenarios", "b173-small-mods.txt")

def step(tag, pattern, body):
    return ("expect ^%s :: (function(){var r='%s none';server.executeBlocking(function(){try{" % (pattern, tag)
            + body + "}catch(x){r='%s err '+x;}});log.info(r);return r;})()" % tag)

PRELUDE = ("var p=server.getPlayerList().getPlayers().get(0);var L=p.level();var BP=Java.type('net.minecraft.core.BlockPos');"
           "var B=Java.type('net.minecraft.world.level.block.Blocks');var px=Math.floor(p.getX()),py=Math.floor(p.getY()),pz=Math.floor(p.getZ());")

HOE = step("HOE", "HOE \\S+ farmland=true damage=1", PRELUDE +
           "var Item=Java.type('legacyconnector.vb1_7_3.net.minecraft.item.Item');var Hoe=Java.type('legacyconnector.vb1_7_3.net.minecraft.item.HoeItem');"
           "var hoe=null;for(var i=0;i<Item.ITEMS.length&&hoe==null;i++){var it=Item.ITEMS[i];if(it!=null&&Hoe.class.isInstance(it)&&it.getClass()!=Hoe.class&&String(it.getClass().getName()).indexOf('legacyconnector.vb1_7_3.')!=0)hoe=it;}"
           "if(hoe==null)return;var pos=new BP(px+2,py+3,pz+2);L.setBlock(pos,B.GRASS_BLOCK.defaultBlockState(),3);L.setBlock(pos.above(),B.AIR.defaultBlockState(),3);"
           "var modern=Java.type('org.kylepitcock.legacyconnector.vb1_7_3.StacksB173').modernItem(hoe.id,0);var H=Java.type('net.minecraft.world.InteractionHand');"
           "p.setItemInHand(H.MAIN_HAND,new (Java.type('net.minecraft.world.item.ItemStack'))(modern));"
           "var hit=new (Java.type('net.minecraft.world.phys.BlockHitResult'))(Java.type('net.minecraft.world.phys.Vec3').atCenterOf(pos).add(0,0.5,0),Java.type('net.minecraft.core.Direction').UP,pos,false);"
           "var GT=Java.type('net.minecraft.world.level.GameType');var mode=p.gameMode.getGameModeForPlayer();p.setGameMode(GT.SURVIVAL);"
           "var res=p.getItemInHand(H.MAIN_HAND).useOn(new (Java.type('net.minecraft.world.item.context.UseOnContext'))(p,H.MAIN_HAND,hit));p.setGameMode(mode);"
           "r='HOE '+hoe.getClass().getSimpleName()+' farmland='+(L.getBlockState(pos).getBlock()==B.FARMLAND)+' damage='+p.getItemInHand(H.MAIN_HAND).getDamageValue()+' result='+res;")

# The soldier class is found by its registered path (fixtures may name mods); its team field is set and read by reflection.
CLAY = step("CLAY", "CLAY hosted=true team=3 loaded=3", PRELUDE +
            "var R=Java.type('net.minecraft.core.registries.BuiltInRegistries').ENTITY_TYPE;var type=null;var it=R.keySet().iterator();"
            "while(it.hasNext()){var k=it.next();var s=String(k.getPath());if(s.indexOf('clay')>=0&&s.indexOf('horse')<0&&type==null)type=R.get(k);}"
            "if(type==null){r='CLAY hosted=false';return;}var e=type.create(L);e.moveTo(px+3,py+1,pz+3,0,0);L.addFreshEntity(e);"
            "var leg=e.legacy();var f=null;var c=leg.getClass();while(c!=null&&f==null){try{f=c.getDeclaredField('clayTeam');}catch(x){c=c.getSuperclass();}}f.setAccessible(true);f.setInt(leg,3);"
            "var tag=new (Java.type('net.minecraft.nbt.CompoundTag'))();e.saveWithoutId(tag);var copy=type.create(L);copy.load(tag);"
            "r='CLAY hosted=true team='+f.getInt(leg)+' loaded='+f.getInt(copy.legacy());e.discard();")

GLOW = step("GLOW", "GLOW \\S+ cluster=(?:[2-9]|\\d\\d+)", PRELUDE +
            "var Block=Java.type('legacyconnector.vb1_7_3.net.minecraft.block.Block');var seed=null;"
            "for(var i=0;i<Block.BLOCKS.length&&seed==null;i++){var b=Block.BLOCKS[i];if(b!=null&&String(b.getClass().getName()).indexOf('GlowstoneSeed')>=0)seed=b;}"
            "if(seed==null)return;var W=Java.type('legacyconnector.vb1_7_3.net.minecraft.world.World').mcc$wrap(L);var x=px+6,y=py+24,z=pz+6;"
            "W.setBlock(x,y+1,z,87);W.setBlock(x,y,z,seed.id,15);seed.onTick(W,x,y,z,new (Java.type('java.util.Random'))(7));"
            "var n=0;for(var dx=-8;dx<=8;dx++)for(var dy=-12;dy<=0;dy++)for(var dz=-8;dz<=8;dz++)if(L.getBlockState(new BP(x+dx,y+dy,z+dz)).getBlock()==B.GLOWSTONE)n++;"
            "r='GLOW '+seed.getClass().getSimpleName()+' cluster='+n;")

STEW = step("STEW", "STEW \\S+ bowl=281", PRELUDE +
            "var Item=Java.type('legacyconnector.vb1_7_3.net.minecraft.item.Item');var Stew=Java.type('legacyconnector.vb1_7_3.net.minecraft.item.MushroomStewItem');"
            "var stew=null;for(var i=0;i<Item.ITEMS.length&&stew==null;i++){var it=Item.ITEMS[i];if(it!=null&&it.id!=282&&Stew.class.isInstance(it))stew=it;}"
            "if(stew==null)return;var view=Java.type('org.kylepitcock.legacyconnector.vb1_7_3.PlayerViewB173').of(p);"
            "var S=Java.type('legacyconnector.vb1_7_3.net.minecraft.item.ItemStack');var left=stew.use(new S(stew,1),Java.type('legacyconnector.vb1_7_3.net.minecraft.world.World').mcc$wrap(L),view);"
            "r='STEW '+stew.id+' bowl='+left.itemId;")

LIGHT = step("LIGHT", "LIGHT ok", PRELUDE +
             "var W=Java.type('legacyconnector.vb1_7_3.net.minecraft.world.World').mcc$wrap(L);var LT=Java.type('legacyconnector.vb1_7_3.net.minecraft.world.LightType');"
             "W.queueLightUpdate(LT.BLOCK,px,py,pz,px,py,pz);W.queueLightUpdate(LT.SKY,px,py,pz,px,py,pz);r='LIGHT ok';")

HEADER = """# Beta 1.7.3 small-mod sweep: IC2 1.00's hoe tills, a Clay Soldier keeps its team through its save-envelope override, a Glowstone Seeds
# seed grows a glowstone cluster, the Potatoes soup leaves a bowl, World.queueLightUpdate runs. Original mod code throughout.
# Generated by tools/dev/verify/gen_b173_small_mods.py (edit it there). Jars through SEARCH_EXTRA (user-supplied Beta test jars).
mods: b1.7.3 IndustrialCraft__v1.00
mods: b1.7.3 ClaySoldierModV1
mods: b1.7.3 glowstone_seeds
mods: b1.7.3 potatoes_1-0
world: minecraft:normal
wait 100
"""

lines = [HOE, CLAY, GLOW, STEW, LIGHT, "wait 20", "shot small-mods"]
with open(OUT, "w", encoding="utf-8", newline="\n") as out:
    out.write(HEADER + "\n".join(lines) + "\n")
print(OUT)
