// #132: Fisk's Superheroes blocks that drop nothing: break each fiskheroes block in survival and print what drops, with the legacy drops.
// usage: LIBS=lib tools/dev/run-server-script.sh fisk-drops 400 20   (jar in run-subtest/mods/1.7.10)
if (typeof FD === "undefined") FD = { stage: 0, names: [] };
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var IE = Java.type("net.minecraft.world.entity.item.ItemEntity");
var AABB = Java.type("net.minecraft.world.phys.AABB");
var GM = Java.type("net.minecraft.world.level.GameType");
if (tick == 10) {
  var lv = server.overworld();
  R.BLOCK.keySet().forEach(function (k) { if (("" + k).indexOf("fiskheroes:") == 0) FD.names.push("" + k); });
  FD.names.forEach(function (n, i) {
    var b = R.BLOCK.get(new (Java.type("net.minecraft.resources.ResourceLocation"))(n.split(":")[0], n.split(":")[1]));
    lv.setBlock(new BP(3000 + i * 2, 120, 3000), b.defaultBlockState(), 3);
  });
  log.info("FD blocks " + FD.names.length);
}
if (tick == 25) {
  var lv = server.overworld();
  var Blk = Java.type("net.minecraft.world.level.block.Block");
  var W = Java.type("legacyconnector.v1_7_10.net.minecraft.world.World");
  var none = [];
  FD.names.forEach(function (n, i) {
    var x = 3000 + i * 2, pos = new BP(x, 120, 3000), st = lv.getBlockState(pos), b = st.getBlock(), out;
    try {
      var d = Blk.getDrops(st, lv, pos, null), o = []; for (var j = 0; j < d.size(); j++) o.push("" + d.get(j)); out = o.join(",");
    } catch (e) { out = "ERR " + e; }
    var lg = "?";
    try {
      var fl = null, c = b.getClass();
      while (c != null && fl == null) { try { fl = c.getDeclaredField("legacy"); } catch (e2) { c = c.getSuperclass(); } }
      if (fl != null) { fl.setAccessible(true); var lb = fl.get(b); var ld = lb.getDrops(W.mcc$wrap(lv), x, 120, 3000, 0, 0); lg = "" + ld + " item=" + lb.getItemDropped(0, null, 0) + " qty=" + lb.quantityDropped(null); }
    } catch (e3) { lg = "ERR " + e3; }
    log.info("FD " + n + " modernDrops=[" + out + "] legacyDrops=" + lg + " cls=" + b.getClass().getSimpleName());
    if (out == "") none.push(n);
  });
  log.info("FD NONE " + none.length);
}
