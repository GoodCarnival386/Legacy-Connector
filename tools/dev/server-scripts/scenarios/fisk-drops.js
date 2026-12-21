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
  var Fake = Java.type("net.neoforged.neoforge.common.util.FakePlayerFactory");
  var p = Fake.getMinecraft(lv);
  p.setGameMode(GM.SURVIVAL);
  var none = [];
  FD.names.forEach(function (n, i) {
    var pos = new BP(3000 + i * 2, 120, 3000);
    var st = lv.getBlockState(pos);
    var ok;
    try { ok = p.gameMode.destroyBlock(pos); } catch (e) { ok = "ERR " + e; }
    var l = lv.getEntitiesOfClass(IE.class, new AABB(3000 + i * 2 - 1, 119, 2999, 3000 + i * 2 + 2, 122, 3002));
    var items = []; for (var j = 0; j < l.size(); j++) items.push("" + l.get(j).getItem());
    log.info("FD " + n + " destroyed=" + ok + " drops=[" + items.join(",") + "] state=" + st);
    if (items.length == 0) none.push(n);
    for (var j = 0; j < l.size(); j++) l.get(j).discard();
  });
  log.info("FD NONE " + none.length + ": " + none.join(" "));
}
