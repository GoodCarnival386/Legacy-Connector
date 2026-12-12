// 1.20.1 lane check (#320, #303): summons the Wither Storm and lets it run, places Thermal ducts with attachments and breaks them as a player.
// prelude: tools/dev/server-scripts/lib.js ; run with tools/dev/run-server-script.sh (LIBS=lib) and autostopTicks about 1500
if (typeof S === "undefined") { var S = { n: 0 }; }
function say(s) { log.info("SERVERSCRIPT: " + s); }
S.n++;
try {
  var RL = T("net.minecraft.resources.ResourceLocation");
  var BI = T("net.minecraft.core.registries.BuiltInRegistries");
  var level = server.overworld();
  if (S.n === 1) {
    var ids = [];
    var it = BI.ITEM.keySet().iterator();
    while (it.hasNext()) { var k = it.next().toString(); if (k.indexOf("thermal:") === 0 && (k.indexOf("duct") >= 0 || k.indexOf("attachment") >= 0)) ids.push(k); }
    say("thermal duct items: " + ids.join(","));
    S.x = 8; S.z = 8;
    level.getChunk(S.x >> 4, S.z >> 4);
    S.y = level.getHeight(T("net.minecraft.world.level.levelgen.Heightmap$Types").WORLD_SURFACE, S.x, S.z);
    S.sp = T("net.neoforged.neoforge.common.util.FakePlayerFactory").getMinecraft(level);
    S.sp.setPos(S.x + 0.5, S.y + 1, S.z + 3.5);
    var stone = T("net.minecraft.world.level.block.Blocks").STONE.defaultBlockState();
    for (var i = -1; i < 6; i++) level.setBlock(bp(S.x + i, S.y - 1, S.z), stone, 3);
    var d = BI.BLOCK.get(RL.parse("thermal:fluid_duct"));
    say("fluid_duct block: " + d);
    for (var i = 0; i < 4; i++) say("place duct " + i + ": " + placeItem(S.sp, level, byName("thermal:fluid_duct"), S.x + i - 1 + (i == 0 ? 0 : 0), S.y - 1, S.z));
  }
  if (S.n === 5) {
    var names = ["thermal:servo_attachment", "thermal:filter_attachment", "thermal:turbo_servo_attachment", "thermal:energy_limiter_attachment"];
    for (var i = 0; i < names.length; i++) {
      var st = byName(names[i]);
      say("attachment " + names[i] + " item=" + st.getItem() + " place=" + placeItem(S.sp, level, st, S.x + i, S.y - 1, S.z));
    }
    for (var i = 0; i < 4; i++) { var p = bp(S.x + i, S.y, S.z); say("duct " + i + " state=" + level.getBlockState(p) + " be=" + level.getBlockEntity(p)); }
  }
  if (S.n === 10) {
    var p = bp(S.x + 1, S.y, S.z);
    var ok = S.sp.gameMode.destroyBlock(p);
    say("player destroyBlock middle duct: " + ok + " state now=" + level.getBlockState(p));
    for (var i = 0; i < 4; i++) { var q = bp(S.x + i, S.y, S.z); say("after break duct " + i + " state=" + level.getBlockState(q)); }
  }
  if (S.n === 20) {
    var t = BI.ENTITY_TYPE.get(RL.parse("witherstormmod:wither_storm"));
    say("wither storm type: " + t);
    var e = t.create(level);
    e.moveTo(S.x + 40.5, S.y + 5, S.z + 40.5, 0, 0);
    say("spawn: " + level.addFreshEntity(e));
    S.storm = e;
  }
  if (S.storm && (S.n === 300 || S.n === 900 || S.n === 1400)) {
    var e = S.storm;
    say("wither storm t=" + S.n + " alive=" + e.isAlive() + " removed=" + e.isRemoved() + " health=" + e.getHealth() + " pos=" + e.position() + " entities near=" + level.getEntities(null, e.getBoundingBox().inflate(80)).size());
  }
} catch (e) {
  var tr = ""; var je = e.javaException ? e.javaException : (e.getStackTrace ? e : null);
  if (je) { var st = je.getStackTrace(); for (var i = 0; i < st.length && i < 14; i++) tr += "\n   " + st[i]; var c = je.getCause(); if (c) tr += "\n cause " + c; }
  say("EXC at " + S.n + ": " + e + tr);
}
