// AbyssalCraft 2.0.0 beta (1.12.2), #720: the keys. In this version a right click with a key picks the destination (stored in the stack's tag
// "Dimension"); a portal is opened by the Silver Key on a Portal Anchor, or by a ritual. Usage (jars in run-subtest/mods/1.12.2):
//   LIBS="lib" bash tools/dev/run-server-script.sh abyssalcraft-keys 300 100 --fresh
// Control: a stick has no such tag after the same right click. Output lines start with KEYS:.
var BR = T("net.minecraft.core.registries.BuiltInRegistries");
var Hand = T("net.minecraft.world.InteractionHand");
function out(s) { log.info("KEYS: " + s); }
function step(label, fn) { try { out(label + ": " + fn()); } catch (e) { out(label + ": EXC " + e); } }
function dimension(st) {
  var d = st.get(T("net.minecraft.core.component.DataComponents").CUSTOM_DATA);
  return d == null ? "none" : "" + d.copyTag().get("Dimension");
}
if (tick == 0) {
  G = { lvl: server.overworld(), x: 40, y: 150, z: 40 };
  var B = T("net.minecraft.world.level.block.Blocks");
  G.lvl.getChunk(2, 2);
  G.lvl.setChunkForced(2, 2, true);
  for (var x = -3; x <= 3; x++) for (var z = -3; z <= 3; z++) G.lvl.setBlock(bp(G.x + x, G.y - 1, G.z + z), B.STONE.defaultBlockState(), 3);
  G.fp = T("net.neoforged.neoforge.common.util.FakePlayerFactory").getMinecraft(G.lvl);
  G.fp.setPos(G.x + 0.5, G.y, G.z + 2.5);
  var dims = [];
  server.levelKeys().forEach(function (k) { dims.push("" + k.location()); });
  out("levels " + dims.sort().join(","));
}
if (tick == 20) {
  ["minecraft:stick", "abyssalcraft:gatewaykey", "abyssalcraft:gatewaykeydl", "abyssalcraft:gatewaykeyjzh", "abyssalcraft:silver_key"].forEach(function (id) {
    step("right click " + id, function () {
      var st = byName(id);
      G.fp.setItemInHand(Hand.MAIN_HAND, st);
      var seen = [];
      for (var i = 0; i < 5; i++) { G.fp.gameMode.useItem(G.fp, G.lvl, st, Hand.MAIN_HAND); seen.push(dimension(st)); }
      return "destinations " + seen.join(" ");
    });
  });
}
if (tick == 30) {
  step("silver key on a portal anchor", function () {
    var anchor = BR.BLOCK.get(T("net.minecraft.resources.ResourceLocation").parse("abyssalcraft:portal_anchor"));
    G.lvl.setBlock(bp(G.x, G.y, G.z), anchor.defaultBlockState(), 3);
    var st = byName("abyssalcraft:silver_key");
    G.fp.setItemInHand(Hand.MAIN_HAND, st);
    for (var i = 0; i < 8 && dimension(st) != "50"; i++) G.fp.gameMode.useItem(G.fp, G.lvl, st, Hand.MAIN_HAND);
    var BHR = T("net.minecraft.world.phys.BlockHitResult");
    var Vec3 = T("net.minecraft.world.phys.Vec3");
    var hit = new BHR(new Vec3(G.x + 0.5, G.y + 1, G.z + 0.5), T("net.minecraft.core.Direction").UP, bp(G.x, G.y, G.z), false);
    var r = G.fp.gameMode.useItemOn(G.fp, G.lvl, st, Hand.MAIN_HAND, hit);
    return "destination " + dimension(st) + ", result " + r + ", block " + G.lvl.getBlockState(bp(G.x, G.y, G.z));
  });
}
if (tick == 60) {
  step("portal entity above the anchor", function () {
    var AABB = T("net.minecraft.world.phys.AABB");
    var found = [];
    G.lvl.getEntities(null, new AABB(bp(G.x, G.y + 1, G.z)).inflate(0.5)).forEach(function (e) { found.push("" + BR.ENTITY_TYPE.getKey(e.getType())); });
    return found.length + " " + found.join(",");
  });
}
