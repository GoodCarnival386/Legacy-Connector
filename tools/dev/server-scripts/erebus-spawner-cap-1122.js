// Erebus (1.12.2, #526): a spawner's "max nearby entities" cap must count only entities of the spawned type. Every legacy monster is one host class, so the
// modern BaseSpawner (counts the exact Java class) saw unrelated legacy monsters in range and stayed shut.
//   cat tools/dev/server-scripts/lib.js tools/dev/server-scripts/erebus-spawner-cap-1122.js > run.js  (Erebus in mods/1.12.2)
//   ./gradlew runServerSubTest -PserverTickScript=<abs run.js> -PserverTickScriptFrom=100 -PautostopTicks=700
// Builds a dark stone box with a spawner (cap 3) and 4 immobile monsters of ANOTHER Erebus type with the same host class; prints per 40 ticks how many
// the exact-class count (what vanilla's BaseSpawner asked) and the per-type count see and how many mobs of the spawner's type exist ("EBSPAWN:" lines).
if (typeof eb === "undefined") { eb = { step: 0, crowd: null, mine: null, sp: null, pos: null }; }
function ebOut(s) { log.info("EBSPAWN: " + s); }
var BR = T("net.minecraft.core.registries.BuiltInRegistries"), BP = T("net.minecraft.core.BlockPos");
var level = server.overworld();
if (tick == 20) {
  ebOut(P("setup", function () {
    var byClass = {};
    BR.ENTITY_TYPE.keySet().forEach(function (k) {
      if (("" + k).indexOf("erebus:") != 0) return;
      var type = BR.ENTITY_TYPE.get(k);
      var cat = "" + type.getCategory();
      if (cat != "MONSTER") return;
      var e = null;
      try { e = type.create(level); } catch (x) { return; }
      if (e == null) return;
      var cn = "" + e.getClass().getName();
      (byClass[cn] = byClass[cn] || []).push("" + k);
      e.discard();
    });
    var best = null;
    for (var c in byClass) if (byClass[c].length >= 2 && (best == null || byClass[c].length > byClass[best].length)) best = c;
    ebOut("monster classes: " + JSON.stringify(Object.keys(byClass).map(function (c) { return c + "=" + byClass[c].length; })));
    if (best == null) { ebOut("no two erebus monster types share a host class"); return; }
    var ids = byClass[best].sort();
    eb.crowd = BR.ENTITY_TYPE.get(T("net.minecraft.resources.ResourceLocation").parse(ids[0]));
    eb.mine = BR.ENTITY_TYPE.get(T("net.minecraft.resources.ResourceLocation").parse(ids[1]));
    ebOut("host class " + best + ": crowd " + ids[0] + " (4 of them), spawner mob " + ids[1]);
    var S = T("net.minecraft.world.level.block.Blocks").STONE.defaultBlockState(), A = T("net.minecraft.world.level.block.Blocks").AIR.defaultBlockState();
    level.getChunk(new BP(8, 100, 8));
    for (var x = 3; x <= 13; x++) for (var z = 3; z <= 13; z++) for (var y = 98; y <= 104; y++) {
      var wall = x == 3 || x == 13 || z == 3 || z == 13 || y == 98 || y == 99 || y == 104 || y == 103;
      level.setBlock(new BP(x, y, z), wall ? S : A, 3);
    }
    eb.pos = new BP(8, 100, 8);
    level.setBlock(eb.pos, T("net.minecraft.world.level.block.Blocks").SPAWNER.defaultBlockState(), 3);
    var be = level.getBlockEntity(eb.pos);
    eb.sp = be.getSpawner();
    eb.sp.setEntityId(eb.mine, level, level.getRandom(), eb.pos);
    var BS = T("net.minecraft.world.level.BaseSpawner").class;
    function setf(n, v) { var f = BS.getDeclaredField(n); f.setAccessible(true); f.setInt(eb.sp, v); }
    setf("maxNearbyEntities", 3); setf("spawnDelay", 10); setf("minSpawnDelay", 20); setf("maxSpawnDelay", 40); setf("spawnCount", 2);
    be.setChanged();
    level.getServer().setDifficulty(T("net.minecraft.world.Difficulty").NORMAL, true);
    for (var i = 0; i < 4; i++) {
      var m = eb.crowd.spawn(level, new BP(5 + i, 100, 11), T("net.minecraft.world.entity.MobSpawnType").COMMAND);
      if (m != null && m.setNoAi) { m.setNoAi(true); if (m.setPersistenceRequired) m.setPersistenceRequired(); }
    }
    var p = realPlayer("ebcap");
    p.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE);
    p.teleportTo(level, 8.5, 100, 6.5, 0.0, 0.0);
    eb.step = 1;
  }));
}
if (eb.step == 1 && tick > 20 && tick % 40 == 0) {
  ebOut(P("report", function () {
    var AABB = T("net.minecraft.world.phys.AABB");
    var box = new AABB(eb.pos).inflate(4.0);
    var probe = eb.mine.create(level);
    var exact = level.getEntities(T("net.minecraft.world.level.entity.EntityTypeTest").forExactClass(probe.getClass()), box, T("net.minecraft.world.entity.EntitySelector").NO_SPECTATORS);
    var same = 0;
    for (var i = 0; i < exact.size(); i++) if (exact.get(i).getType() == eb.mine) same++;
    var mine = level.getEntities(eb.mine, box, function (e) { return true; });
    ebOut("tick " + tick + ": exact-class count " + exact.size() + ", same-type count " + same + ", spawner-type mobs " + mine.size() + " (cap 3)");
    probe.discard();
  }));
}
