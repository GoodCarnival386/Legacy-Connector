// Issue 268 (MineFactory Reloaded energy cable). Jars in run-subtest/mods/1.7.10: CoFHCore, CoFHLib, MineFactoryReloaded 2.8.1.
// Run: LIBS=lib bash tools/dev/run-server-script.sh <abs path of this file> 700 0 --fresh ; output lines start with Q:
function q(s) { log.info("Q: " + s); }
function L(label, fn) { var r = P(label, fn); q(r.replace(/\n$/, "")); }
var BlockPosC = T("net.minecraft.core.BlockPos");
var MBlocks = T("net.minecraft.world.level.block.Blocks");
var Caps = T("net.neoforged.neoforge.capabilities.Capabilities");
var Dir = T("net.minecraft.core.Direction");
if (typeof level === "undefined") { var level = null, sp = null, lp = null, lw = null, cableBlock = null, sink = null; }
var Y = 200;
function setupWorld() {
  level = server.overworld();
  level.setChunkForced(0, 0, true);
  for (var x = -2; x < 20; x++) for (var z = -2; z < 20; z++) {
    for (var y = 200; y < 215; y++) level.setBlock(BlockPosC.containing(x, y, z), MBlocks.AIR.defaultBlockState(), 2);
    level.setBlock(BlockPosC.containing(x, 199, z), MBlocks.STONE.defaultBlockState(), 2);
  }
  sp = realPlayer("QPlayer");
  sp.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE);
  server.getConnection().getConnections().add(sp.connection.getConnection());
  sp.teleportTo(level, 8.5, 200, 14.5, 0, 0);
  lw = lworld(level);
  var it = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK.keySet().iterator(), names = [];
  while (it.hasNext()) { var k = String(it.next()); if (k.indexOf("minefactory") >= 0 && (k.indexOf("cable") >= 0 || k.indexOf("rednet") >= 0 || k.indexOf("harvester") >= 0)) names.push(k); }
  return names.join(",");
}
function bs(n) { return T("net.minecraft.core.registries.BuiltInRegistries").BLOCK.get(T("net.minecraft.resources.ResourceLocation").parse(n)); }
function cap(x, d) { var c = level.getCapability(Caps.EnergyStorage.BLOCK, BlockPosC.containing(x, Y, 5), d); return c ? (c.getEnergyStored() + "/" + c.getMaxEnergyStored() + " r=" + c.canReceive() + " e=" + c.canExtract()) : "none"; }
function placeCables() {
  var lb = T("legacyconnector.v1_7_10.net.minecraft.block.Block");
  var names = ["minefactoryreloaded:tile.mfr.cable.redstone", "minefactoryreloaded:cable.redstone", "minefactoryreloaded:tile.mfr.cable.redstone.name"];
  for (var i = 0; i < names.length && cableBlock == null; i++) { try { cableBlock = lb.func_149684_b(names[i]); } catch (e) {} if (cableBlock != null && String(cableBlock).indexOf("air") >= 0) cableBlock = null; }
  q("cable block: " + cableBlock);
  if (cableBlock == null) return "no cable block";
  for (var x = 4; x <= 8; x++) lw.func_147465_d(x, Y, 5, cableBlock, 2, 3);
  var te = lw.func_147438_o(6, Y, 5);
  return "te=" + te + " cls=" + (te ? te.getClass().getName() : null);
}
if (tick == 0) { L("setup", setupWorld); }
if (tick == 5) L("place", placeCables);
if (tick == 20) L("caps before", function () { return "x4 up:" + cap(4, Dir.UP) + " x6 up:" + cap(6, Dir.UP) + " x8 up:" + cap(8, Dir.UP) + " x6 west:" + cap(6, Dir.WEST); });
if (tick == 21) L("push into x4", function () {
  var c = level.getCapability(Caps.EnergyStorage.BLOCK, BlockPosC.containing(4, Y, 5), Dir.UP);
  return c ? "accepted " + c.receiveEnergy(10000, false) : "no cap";
});
if (tick == 40 || tick == 100 || tick == 200) L("t" + tick, function () { return "x4:" + cap(4, Dir.UP) + " x6:" + cap(6, Dir.UP) + " x8:" + cap(8, Dir.UP); });
if (tick == 201) L("pull from x8", function () {
  var c = level.getCapability(Caps.EnergyStorage.BLOCK, BlockPosC.containing(8, Y, 5), Dir.UP);
  return c ? "extracted " + c.extractEnergy(5000, false) : "no cap";
});
if (tick == 260) L("t260", function () { return "x4:" + cap(4, Dir.UP) + " x6:" + cap(6, Dir.UP) + " x8:" + cap(8, Dir.UP); });
if (tick == 280) q("DONE");
