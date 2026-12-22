// Builds every structure that is not vanilla's once, for -PserverDevScript (copy this file into an empty directory first: the script is renamed
// when it has run). Each structure gets up to 12 places; the first valid start is written into the world, chunk by chunk, as /place does.
// Logs "STRUCTURES: <id>: built, N pieces, M of K chunks" / "no start" / "EMPTY" / "FAILED: <error>" and a total per namespace. Stops after 60 s.
var Registries = Java.type("net.minecraft.core.registries.Registries");
var ChunkPos = Java.type("net.minecraft.world.level.ChunkPos");
var BoundingBox = Java.type("net.minecraft.world.level.levelgen.structure.BoundingBox");
var level = server.overworld(), source = level.getChunkSource(), gen = source.getGenerator();
var any = new (Java.type("java.util.function.Predicate"))({ test: function (b) { return true; } });
var it = server.registryAccess().registryOrThrow(Registries.STRUCTURE).entrySet().iterator();
var began = Date.now(), per = {}, n = 0, left = 0;
while (it.hasNext()) {
  var e = it.next(), loc = e.getKey().location(), ns = "" + loc.getNamespace();
  if (ns == "minecraft") continue;
  if (Date.now() - began > 60000) { left++; continue; }
  if (!per[ns]) per[ns] = { built: 0, "no start": 0, EMPTY: 0, FAILED: 0 };
  var result = "no start", detail = "";
  try {
    for (var t = 0; t < 12 && result == "no start"; t++) {
      var pos = new ChunkPos(200 + 40 * n, 200 + 40 * t);
      var start = e.getValue().generate(server.registryAccess(), gen, gen.getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed() + t, pos, 0, level, any);
      if (!start.isValid()) continue;
      var pieces = start.getPieces().size(), box = start.getBoundingBox(), chunks = 0, all = 0;
      if (pieces == 0) { result = "EMPTY"; break; }
      for (var cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (var cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
        all++;
        if (chunks >= 16) continue; // enough of a big one
        level.getChunk(cx, cz);
        var c = new ChunkPos(cx, cz);
        start.placeInChunk(level, level.structureManager(), gen, level.getRandom(),
            new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c);
        chunks++;
      }
      result = "built";
      detail = ", " + pieces + " pieces, " + chunks + " of " + all + " chunks";
    }
  } catch (x) {
    result = "FAILED";
    detail = ": " + x;
    if (x.printStackTrace) x.printStackTrace();
  }
  per[ns][result]++;
  n++;
  log.info("STRUCTURES: " + loc + ": " + result + detail);
}
for (var k in per) log.info("STRUCTURES TOTAL: " + k + ": " + JSON.stringify(per[k]));
log.info("STRUCTURES DONE: " + n + " asked, " + left + " left out (time limit), " + (Date.now() - began) + " ms");
"done";
