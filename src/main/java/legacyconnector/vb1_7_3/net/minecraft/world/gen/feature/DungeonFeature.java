package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.ChestBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.MobSpawnerBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenDungeons}: a cobblestone room with a spawner and up to two chests, where a cave opens it one to five times. */
public class DungeonFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        final int height = 3;
        int halfX = random.nextInt(2) + 2;
        int halfZ = random.nextInt(2) + 2;
        int openings = 0;
        for (int px = x - halfX - 1; px <= x + halfX + 1; px++) for (int py = y - 1; py <= y + height + 1; py++) for (int pz = z - halfZ - 1; pz <= z + halfZ + 1; pz++) {
            if ((py == y - 1 || py == y + height + 1) && !world.getMaterial(px, py, pz).isSolid()) return false;
            boolean wall = px == x - halfX - 1 || px == x + halfX + 1 || pz == z - halfZ - 1 || pz == z + halfZ + 1;
            if (wall && py == y && world.isAir(px, py, pz) && world.isAir(px, py + 1, pz)) openings++;
        }
        if (openings < 1 || openings > 5) return false;
        for (int px = x - halfX - 1; px <= x + halfX + 1; px++) for (int py = y + height; py >= y - 1; py--) for (int pz = z - halfZ - 1; pz <= z + halfZ + 1; pz++) {
            boolean inside = px != x - halfX - 1 && py != y - 1 && pz != z - halfZ - 1 && px != x + halfX + 1 && pz != z + halfZ + 1;
            if (inside || py >= 0 && !world.getMaterial(px, py - 1, pz).isSolid()) world.setBlock(px, py, pz, 0);
            else if (world.getMaterial(px, py, pz).isSolid()) world.setBlock(px, py, pz, py == y - 1 && random.nextInt(4) != 0 ? 48 : 4);
        }
        for (int chest = 0; chest < 2; chest++) {
            for (int attempt = 0; attempt < 3; attempt++) {
                int px = x + random.nextInt(halfX * 2 + 1) - halfX;
                int pz = z + random.nextInt(halfZ * 2 + 1) - halfZ;
                if (!world.isAir(px, y, pz)) continue;
                int walls = 0;
                for (int[] side : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) if (world.getMaterial(px + side[0], y, pz + side[1]).isSolid()) walls++;
                if (walls != 1) continue;
                world.setBlock(px, y, pz, 54);
                var inventory = world.getBlockEntity(px, y, pz) instanceof ChestBlockEntity found ? found : null;
                for (int i = 0; i < 8; i++) {
                    ItemStack stack = loot(random);
                    if (stack == null) continue;
                    int slot = random.nextInt(inventory == null ? 27 : inventory.size());
                    if (inventory != null) inventory.setStack(slot, stack);
                }
                break;
            }
        }
        world.setBlock(x, y, z, 52);
        String mob = mob(random);
        if (world.getBlockEntity(x, y, z) instanceof MobSpawnerBlockEntity spawner) spawner.setSpawnedEntityId(mob);
        return true;
    }

    private static ItemStack loot(Random random) {
        return switch (random.nextInt(11)) {
            case 0 -> new ItemStack(329, 1, 0);
            case 1 -> new ItemStack(265, random.nextInt(4) + 1, 0);
            case 2 -> new ItemStack(297, 1, 0);
            case 3 -> new ItemStack(296, random.nextInt(4) + 1, 0);
            case 4 -> new ItemStack(289, random.nextInt(4) + 1, 0);
            case 5 -> new ItemStack(287, random.nextInt(4) + 1, 0);
            case 6 -> new ItemStack(325, 1, 0);
            case 7 -> random.nextInt(100) == 0 ? new ItemStack(322, 1, 0) : null;
            case 8 -> random.nextInt(2) == 0 ? new ItemStack(331, random.nextInt(4) + 1, 0) : null;
            case 9 -> random.nextInt(10) == 0 ? new ItemStack(2256 + random.nextInt(2), 1, 0) : null;
            default -> new ItemStack(351, 1, 3);
        };
    }

    private static String mob(Random random) {
        return switch (random.nextInt(4)) {
            case 0 -> "Skeleton";
            case 3 -> "Spider";
            default -> "Zombie";
        };
    }
}
