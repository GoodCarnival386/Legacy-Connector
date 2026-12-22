// Builds every structure the game itself does not have once, for -PserverDevScript (copy this file into an empty directory first: the script is
// renamed when it has run). Structures a mod put in the minecraft namespace are asked too. A structure is asked in the first level that has one of its
// biomes, at up to 12 random places inside those biomes (a mod's own chunk check often refuses any other biome); the first valid start is written into
// the world, chunk by chunk, as /place does.
// Logs "STRUCTURES: <id>: built, N pieces, M of K chunks in <level>" / "no start (N places in its biomes refused)" / "no biome (...)" / "EMPTY" /
// "FAILED: <error>" and a total per namespace. Stops after 90 s.
var Registries = Java.type("net.minecraft.core.registries.Registries");
var ChunkPos = Java.type("net.minecraft.world.level.ChunkPos");
var BoundingBox = Java.type("net.minecraft.world.level.levelgen.structure.BoundingBox");
var Builtin = Java.type("net.minecraft.world.level.levelgen.structure.BuiltinStructures");
var Random = Java.type("net.minecraft.util.RandomSource");
var Predicate = Java.type("java.util.function.Predicate");
var vanilla = {}, fields = Builtin.class.getFields();
for (var f = 0; f < fields.length; f++) {
  var known = fields[f].get(null);
  if (known instanceof Java.type("net.minecraft.resources.ResourceKey")) vanilla["" + known.location()] = true;
}
var levels = [], all = server.getAllLevels().iterator();
while (all.hasNext()) levels.push(all.next());
var any = new Predicate({ test: function (b) { return true; } });
var it = server.registryAccess().registryOrThrow(Registries.STRUCTURE).entrySet().iterator();
var began = Date.now(), per = {}, n = 0, left = 0;
while (it.hasNext()) {
  var e = it.next(), loc = e.getKey().location(), ns = "" + loc.getNamespace();
  if (vanilla["" + loc]) continue;
  if (Date.now() - began > 90000) { left++; continue; }
  if (!per[ns]) per[ns] = { built: 0, "no start": 0, "no biome": 0, EMPTY: 0, FAILED: 0 };
  var result = "no start", detail = "";
  try {
    var biomes = e.getValue().biomes(), level = null;
    var allowed = (function (set) { return new Predicate({ test: function (b) { return set.contains(b); } }); })(biomes);
    for (var l = 0; l < levels.length && level == null; l++) {
      if (levels[l].getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream().anyMatch(allowed)) level = levels[l];
    }
    if (level == null) {
      result = "no biome";
      detail = " (its list of " + biomes.size() + " biomes has none a level generates)";
    }
    var asked = 0;
    for (var t = 0; t < 12 && result == "no start"; t++) {
      var source = level.getChunkSource(), gen = source.getGenerator();
      // a random place of its biomes at sea level near a spot of its own (wider after a miss)
      var found = gen.getBiomeSource().findBiomeHorizontal(16 * (200 + 40 * n), gen.getSeaLevel(), 16 * (200 + 40 * t), t < 4 ? 1200 : 4800, t < 4 ? 8 : 32,
          allowed, Random.create(31 * n + t), false, source.randomState().sampler());
      if (found == null) {
        if (t >= 5 && asked == 0) break;
        continue;
      }
      asked++;
      var pos = new ChunkPos(found.getFirst());
      var start = e.getValue().generate(server.registryAccess(), gen, gen.getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed() + t, pos, 0, level, any);
      if (!start.isValid()) continue;
      var pieces = start.getPieces().size(), box = start.getBoundingBox(), chunks = 0, total = 0;
      if (pieces == 0) { result = "EMPTY"; break; }
      for (var cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (var cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
        total++;
        if (chunks >= 16) continue; // enough of a big one
        level.getChunk(cx, cz);
        var c = new ChunkPos(cx, cz);
        start.placeInChunk(level, level.structureManager(), gen, level.getRandom(),
            new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c);
        chunks++;
      }
      result = "built";
      detail = ", " + pieces + " pieces, " + chunks + " of " + total + " chunks in " + level.dimension().location();
    }
    if (result == "no start") detail = " (" + asked + " places in its biomes in " + level.dimension().location() + " refused)";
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
