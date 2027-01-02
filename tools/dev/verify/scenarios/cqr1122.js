// Steps of the scenario cqr1122-dungeon: generates a dungeon of Chocolate Quest Repoured by its name and counts what stands there. Needs real1122.js (R).
var C = (function () {
    var BP = Java.type("net.minecraft.core.BlockPos"), Doors = Java.type("net.minecraft.world.level.block.DoorBlock");
    function generate(name, x, y, z) {
        return R.onServer(function (p) {
            var registry = R.type("team.cqr.cqrepoured.world.structure.generation.DungeonRegistry").getInstance();
            var dungeon = registry.getDungeon(name);
            if (!dungeon) return "NO DUNGEON " + name;
            var world = R.type("org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122").wrap(p.serverLevel());
            var how = R.type("team.cqr.cqrepoured.world.structure.generation.DungeonDataManager$DungeonSpawnType").DUNGEON_PLACER_ITEM;
            var Random = Java.type("java.util.Random");
            dungeon.generate(world, x | 0, y | 0, z | 0, new Random(938), how);
            return "STARTED";
        });
    }
    /** Blocks from the ground up in the square of 160 around the place, and door halves that do not agree. */
    function count(x0, y0, z0) {
        return R.onServer(function (p) {
            var l = p.serverLevel(), at = new BP.MutableBlockPos(), blocks = 0, bad = 0;
            for (var x = x0 - 80; x < x0 + 80; x++) for (var z = z0 - 80; z < z0 + 80; z++) for (var y = y0; y < y0 + 60; y++) {
                var s = l.getBlockState(at.set(x, y, z));
                if (s.isAir()) continue;
                blocks++;
                if (s.getBlock() instanceof Doors) {
                    var lower = String(s.getValue(Doors.HALF)) === "lower";
                    var o = l.getBlockState(at.set(x, y + (lower ? 1 : -1), z));
                    if (o.getBlock() !== s.getBlock() || String(o.getValue(Doors.HALF)) === String(s.getValue(Doors.HALF))
                            || o.getValue(Doors.FACING) !== s.getValue(Doors.FACING) || o.getValue(Doors.HINGE) !== s.getValue(Doors.HINGE)) bad++;
                }
            }
            return "BLOCKS " + blocks + " BADDOORS " + bad + " ";
        });
    }
    /** Whether the two counts are of the same building: within 2 in 100 (what grows, falls or flows differs). */
    function same(near, far) {
        var a = Number(String(near).split(" ")[1]), b = Number(String(far).split(" ")[1]);
        return String(a > 1000 && Math.abs(a - b) <= a / 50) + " NEAR " + a + " FAR " + b;
    }
    return { generate: generate, count: count, same: same };
})();
