// #339: terrain under the ApocalypseCraft city biome (height range of the natural surface in the biome's columns) and door states in its buildings.
if (typeof G === "undefined") G = {};
if (tick == 3) {
  try {
    var lvl = server.overworld();
    var RK = Java.type("net.minecraft.resources.ResourceKey"), RL = Java.type("net.minecraft.resources.ResourceLocation"), Reg = Java.type("net.minecraft.core.registries.Registries"), BP = Java.type("net.minecraft.core.BlockPos");
    var key = RK.create(Reg.BIOME, RL.parse("apocalypse_craft:city"));
    var pred = new java.util.function.Predicate({ test: function (h) { return h.is(key); } });
    var found = lvl.findClosestBiome3d(pred, new BP(0, 64, 0), 6400, 32, 64);
    log.info("APOC found=" + (found != null) + (found != null ? " at=" + found.getFirst().toShortString() : ""));
    if (found != null) {
      G.c = found.getFirst();
      for (var cx = -4; cx <= 4; cx++) for (var cz = -4; cz <= 4; cz++) lvl.setChunkForced((G.c.getX() >> 4) + cx, (G.c.getZ() >> 4) + cz, true);
    }
  } catch (e) { log.info("APOC find failed " + e); }
}
if (G.c && tick == 400) {
  try {
    var lvl = server.overworld(), BP = Java.type("net.minecraft.core.BlockPos"), HM = Java.type("net.minecraft.world.level.levelgen.Heightmap"), R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
    var RK = Java.type("net.minecraft.resources.ResourceKey"), RL = Java.type("net.minecraft.resources.ResourceLocation"), Reg = Java.type("net.minecraft.core.registries.Registries");
    var key = RK.create(Reg.BIOME, RL.parse("apocalypse_craft:city"));
    var cols = 0, city = 0, lo = 999, hi = -999, hist = {}, apocAbove = 0, apocBuried = 0;
    for (var x = G.c.getX() - 64; x < G.c.getX() + 64; x += 2) for (var z = G.c.getZ() - 64; z < G.c.getZ() + 64; z += 2) {
      if (!lvl.hasChunkAt(new BP(x, 0, z))) continue;
      cols++;
      var h = lvl.getHeight(HM.Types.OCEAN_FLOOR, x, z);
      var inCity = lvl.getBiome(new BP(x, h, z)).is(key);
      if (!inCity) continue;
      city++; lo = Math.min(lo, h); hi = Math.max(hi, h); var b = "" + (h >> 2) * 4; hist[b] = (hist[b] || 0) + 1;
    }
    log.info("APOC terrain cols=" + cols + " cityCols=" + city + " surfaceY " + lo + ".." + hi + " hist=" + JSON.stringify(hist));
  } catch (e) { log.info("APOC terrain failed " + e); }
}
if (G.c && tick == 420) {
  try {
    var lvl = server.overworld(), BP = Java.type("net.minecraft.core.BlockPos"), R = Java.type("net.minecraft.core.registries.BuiltInRegistries"), n = 0, out = [];
    for (var x = G.c.getX() - 64; x < G.c.getX() + 64 && n < 24; x++) for (var z = G.c.getZ() - 64; z < G.c.getZ() + 64 && n < 24; z++) for (var y = 40; y < 110 && n < 24; y++) {
      var p = new BP(x, y, z), st = lvl.getBlockState(p), k = "" + R.BLOCK.getKey(st.getBlock());
      if (k.indexOf("door") < 0 || k.indexOf("trap") >= 0) continue;
      out.push(p.toShortString() + " " + st); n++;
    }
    log.info("APOC doors " + out.length + "\n" + out.join("\n"));
  } catch (e) { log.info("APOC doors failed " + e); }
}
