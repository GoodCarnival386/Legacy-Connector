// #516 two adjacent vanilla chests a 1.7.10 generator places (OreSpawn GenericDungeon.makeRubberDuckyPond: setBlock(x, y, z, Blocks.chest, 0, 2) twice)
// are ONE double chest in 1.7.10. Calls the generator inside one chunk and across a chunk border and reads both block states, the container size
// from each side (expect 54) and the legacy metadata (the facing, 2..5). Run: LIBS=lib tools/dev/run-server-script.sh <this file> 400 60 --fresh,
// OreSpawn 1.7.10 jar in run-subtest/mods/1.7.10. Output lines start with CHEST516.
if (typeof G === "undefined") G = { done: false };
function cl(s) { log.info("CHEST516 " + s); }
function chestsIn(level, cx, cy, cz) {
  var BP = T("net.minecraft.core.BlockPos"), CB = T("net.minecraft.world.level.block.ChestBlock");
  var out = [];
  for (var dx = -3; dx <= 3; dx++) for (var dz = -3; dz <= 3; dz++) for (var dy = -2; dy <= 12; dy++) {
    var p = new BP(cx + dx, cy + dy, cz + dz), st = level.getBlockState(p);
    if (st.getBlock() instanceof CB) {
      var c = CB.getContainer(st.getBlock(), st, level, p, true);
      var lw = lworld(level);
      out.push(p.getX() + "," + p.getY() + "," + p.getZ() + " type=" + st.getValue(CB.TYPE) + " facing=" + st.getValue(CB.FACING) + " slots=" + (c == null ? "null" : c.getContainerSize())
        + " meta=" + lw.getBlockMetadata(p.getX(), p.getY(), p.getZ()));
    }
  }
  return out;
}
if (tick == 5 && !G.done) {
  G.done = true;
  var level = server.overworld();
  var GD = T("danger.orespawn.GenericDungeon");
  [[40, 0], [15, 0], [7, 0]].forEach(function (xz, i) {
    cl(P("pond " + xz, function () {
      var x = xz[0] + i * 64, z = 40 + i * 64;
      for (var cx = (x >> 4) - 2; cx <= (x >> 4) + 2; cx++) for (var cz = (z >> 4) - 2; cz <= (z >> 4) + 2; cz++) level.getChunk(cx, cz);
      var y = 100;
      new GD().makeRubberDuckyPond(lworld(level), x, y, z);
      var found = chestsIn(level, x, y + 5, z);
      return "x=" + x + " (chunk border at x&15=15: " + ((x & 15) == 15) + ") chests: " + found.join(" | ");
    }));
  });
}
