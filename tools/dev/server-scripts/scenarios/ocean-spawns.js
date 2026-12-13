// Ocean census (Aquatic Abyss #520, OreSpawn #516): a real player stands over the nearest ocean with the area around forceloaded;
// logs the legacy in-water plants (seaweed: block state, fluid state, survival of a hand-placed one), then every 300 ticks counts the
// entities of the mods by namespace, split into those standing in water. Use with LIBS="lib".
if (typeof G === "undefined") G = {};
var RLc = T("net.minecraft.resources.ResourceLocation");
function censusOcean(lvl) {
  var counts = {}, inWater = {};
  var it = lvl.getAllEntities().iterator();
  while (it.hasNext()) {
    var e = it.next();
    var key = T("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE.getKey(e.getType());
    var ns = key.getNamespace();
    if (ns == "minecraft") continue;
    var k = key.toString();
    counts[k] = (counts[k] || 0) + 1;
    if (lvl.getFluidState(e.blockPosition()).is(T("net.minecraft.tags.FluidTags").WATER)) inWater[k] = (inWater[k] || 0) + 1;
  }
  return JSON.stringify(counts) + " inWater " + JSON.stringify(inWater);
}
if (tick == 1) {
  log.info("SERVERSCRIPT: " + P("start", function () {
    var lvl = server.overworld();
    var BT = T("net.minecraft.tags.BiomeTags");
    var found = lvl.findClosestBiome3d(function (h) { return h.is(BT.IS_OCEAN); }, bp(0, 63, 0), 6400, 32, 64);
    if (found == null) return "no ocean found";
    var pos = found.getFirst();
    G.cx = pos.getX(); G.cz = pos.getZ();
    for (var dx = -4; dx <= 4; dx++) for (var dz = -4; dz <= 4; dz++) lvl.setChunkForced((G.cx >> 4) + dx, (G.cz >> 4) + dz, true);
    G.sp = realPlayer("oceanwalker");
    G.sp.getAbilities().invulnerable = true;
    G.sp.teleportTo(lvl, G.cx + 0.5, 70, G.cz + 0.5, 0, 0);
    return "ocean at " + G.cx + "," + G.cz + " biome " + lvl.getBiome(pos).unwrapKey().get().location();
  }));
}
if (tick == 250) {
  log.info("SERVERSCRIPT: " + P("seaweed", function () {
    var lvl = server.overworld();
    var reg = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
    var weed = reg.get(RLc.parse("aquaticabyss:seaweed"));
    var found = 0, water = 0, sample = "", placed = "none";
    var Heightmap = T("net.minecraft.world.level.levelgen.Heightmap");
    for (var x = G.cx - 48; x <= G.cx + 48; x++) for (var z = G.cz - 48; z <= G.cz + 48; z++) {
      if (!lvl.hasChunkAt(bp(x, 64, z))) continue;
      for (var y = 40; y < 64; y++) {
        var st = lvl.getBlockState(bp(x, y, z));
        if (st.is(weed)) {
          found++;
          if (st.getFluidState().is(T("net.minecraft.tags.FluidTags").WATER)) water++;
          if (found == 1) sample = x + "," + y + "," + z + " " + st;
        }
      }
    }
    // hand-placed: the first sea-floor cell with water above it, nothing else around; the legacy place check wants water there
    for (var x = G.cx - 8; x <= G.cx + 8 && placed == "none"; x++) for (var z = G.cz - 8; z <= G.cz + 8 && placed == "none"; z++) {
      var top = lvl.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
      var p = bp(x, top, z);
      if (lvl.getBlockState(p).isAir() || lvl.getFluidState(p).is(T("net.minecraft.tags.FluidTags").WATER)) {
        if (lvl.getFluidState(p.above()).is(T("net.minecraft.tags.FluidTags").WATER)) {
          lvl.setBlock(p, weed.defaultBlockState(), 3);
          G.placed = p; placed = p.toString() + " " + lvl.getBlockState(p);
        }
      }
    }
    return "seaweed blocks in 97x97: " + found + " (in water fluid: " + water + ") first " + sample + "; hand placed " + placed;
  }));
}
if (tick == 700 || tick == 1500) {
  log.info("SERVERSCRIPT: " + P("placed t" + tick, function () {
    if (!G.placed) return "no placed";
    var lvl = server.overworld();
    var drops = 0, it = lvl.getAllEntities().iterator();
    while (it.hasNext()) if (it.next() instanceof T("net.minecraft.world.entity.item.ItemEntity")) drops++;
    return G.placed + " now " + lvl.getBlockState(G.placed) + " fluid " + lvl.getFluidState(G.placed) + " item entities " + drops;
  }));
}
if (tick > 300 && tick % 300 == 0) {
  log.info("SERVERSCRIPT: " + P("census t" + tick, function () { return censusOcean(server.overworld()); }));
}
