// #132: Fisk's Superheroes blocks that drop nothing: place each fiskheroes block, break it through the level (loot + the block's own breakBlock hook),
// print what lands as items. usage: LIBS=lib tools/dev/run-server-script.sh fisk-drops 200 20   (jar in run-subtest/mods/1.7.10)
if (typeof FD === "undefined") FD = { names: [] };
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var IE = Java.type("net.minecraft.world.entity.item.ItemEntity");
var AABB = Java.type("net.minecraft.world.phys.AABB");
var RLc = Java.type("net.minecraft.resources.ResourceLocation");
if (tick == 10) {
  var lv = server.overworld();
  R.BLOCK.keySet().forEach(function (k) { if (("" + k).indexOf("fiskheroes:") == 0) FD.names.push("" + k); });
  FD.names.forEach(function (n, i) {
    var b = R.BLOCK.get(RLc.parse(n));
    lv.setBlock(new BP(3000 + i * 4, 120, 3000), b.defaultBlockState(), 3);
  });
  log.info("FD blocks " + FD.names.length);
}
if (tick == 25) {
  var lv = server.overworld();
  FD.names.forEach(function (n, i) { lv.destroyBlock(new BP(3000 + i * 4, 120, 3000), true); });
}
if (tick == 30) {
  var lv = server.overworld();
  var l = lv.getEntitiesOfClass(IE.class, new AABB(2990, 110, 2990, 3000 + FD.names.length * 4 + 10, 130, 3010)), by = {};
  for (var j = 0; j < l.size(); j++) { var e = l.get(j), idx = Math.round((e.getX() - 3000) / 4); (by[idx] = by[idx] || []).push("" + e.getItem()); }
  var none = [];
  FD.names.forEach(function (n, i) { var d = by[i] || []; log.info("FD " + n + " -> [" + d.join(",") + "]"); if (!d.length) none.push(n); });
  log.info("FD NONE " + none.length + ": " + none.join(" "));
}
