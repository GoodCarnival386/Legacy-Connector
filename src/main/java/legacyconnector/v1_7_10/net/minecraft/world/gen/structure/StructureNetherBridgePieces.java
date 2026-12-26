package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.LegacyFeatures;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ChestLootBridge1710;

/**
 * 1.7.10's nether fortress, laid out and built as its bytecode did, for the dimensions whose terrain a mod's chunk provider makes and for a mod's own
 * generator. The chests have the modern game's loot table for fortresses.
 */
public class StructureNetherBridgePieces {
    private static final PieceWeight[] primaryComponents = {
        new PieceWeight(Straight.class, 30, 0, true), new PieceWeight(Crossing3.class, 10, 4), new PieceWeight(Crossing.class, 10, 4),
        new PieceWeight(Stairs.class, 10, 3), new PieceWeight(Throne.class, 5, 2), new PieceWeight(Entrance.class, 5, 1)};
    private static final PieceWeight[] secondaryComponents = {
        new PieceWeight(Corridor5.class, 25, 0, true), new PieceWeight(Crossing2.class, 15, 5), new PieceWeight(Corridor2.class, 5, 10),
        new PieceWeight(Corridor.class, 5, 10), new PieceWeight(Corridor3.class, 10, 3, true), new PieceWeight(Corridor4.class, 7, 2),
        new PieceWeight(NetherStalkRoom.class, 5, 2)};

    public static void registerNetherFortressPieces() {
        MapGenStructureIO.registerStructureComponent(Crossing3.class, "NeBCr");
        MapGenStructureIO.registerStructureComponent(End.class, "NeBEF");
        MapGenStructureIO.registerStructureComponent(Straight.class, "NeBS");
        MapGenStructureIO.registerStructureComponent(Corridor3.class, "NeCCS");
        MapGenStructureIO.registerStructureComponent(Corridor4.class, "NeCTB");
        MapGenStructureIO.registerStructureComponent(Entrance.class, "NeCE");
        MapGenStructureIO.registerStructureComponent(Crossing2.class, "NeSCSC");
        MapGenStructureIO.registerStructureComponent(Corridor.class, "NeSCLT");
        MapGenStructureIO.registerStructureComponent(Corridor5.class, "NeSC");
        MapGenStructureIO.registerStructureComponent(Corridor2.class, "NeSCRT");
        MapGenStructureIO.registerStructureComponent(NetherStalkRoom.class, "NeCSR");
        MapGenStructureIO.registerStructureComponent(Throne.class, "NeMT");
        MapGenStructureIO.registerStructureComponent(Crossing.class, "NeRC");
        MapGenStructureIO.registerStructureComponent(Stairs.class, "NeSR");
        MapGenStructureIO.registerStructureComponent(Start.class, "NeStart");
    }

    private static Piece createNextComponentRandom(PieceWeight weight, List list, Random rand, int x, int y, int z, int mode, int depth) {
        Class kind = weight.weightClass;
        if (kind == Straight.class) return Straight.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Crossing3.class) return Crossing3.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Crossing.class) return Crossing.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Stairs.class) return Stairs.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Throne.class) return Throne.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Entrance.class) return Entrance.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Corridor5.class) return Corridor5.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Corridor2.class) return Corridor2.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Corridor.class) return Corridor.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Corridor3.class) return Corridor3.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Corridor4.class) return Corridor4.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == Crossing2.class) return Crossing2.createValidComponent(list, rand, x, y, z, mode, depth);
        if (kind == NetherStalkRoom.class) return NetherStalkRoom.createValidComponent(list, rand, x, y, z, mode, depth);
        return null;
    }

    /** How often a kind of piece comes, and how many of it one fortress may have (0: any number). */
    public static class PieceWeight {
        public Class weightClass;
        public final int field_78826_b;
        public int field_78827_c;
        public int field_78824_d;
        /** Whether two of the kind may follow each other. */
        public boolean field_78825_e;

        public PieceWeight(Class weightClass, int weight, int limit, boolean repeated) {
            this.weightClass = weightClass;
            this.field_78826_b = weight;
            this.field_78824_d = limit;
            this.field_78825_e = repeated;
        }

        public PieceWeight(Class weightClass, int weight, int limit) {
            this(weightClass, weight, limit, false);
        }

        public boolean func_78822_a(int depth) {
            return this.field_78824_d == 0 || this.field_78827_c < this.field_78824_d;
        }

        public boolean func_78823_a() {
            return this.field_78824_d == 0 || this.field_78827_c < this.field_78824_d;
        }
    }

    public abstract static class Piece extends StructureComponent {
        /**
         * 1.7.10 {@code field_111019_a}: the chests of the fortress pieces. Entries a mod appends here (reassigning the array, or replacing its content through
         * reflection) are loot-table additions: {@code ChestLootBridge1710} reads the live field through {@link StructureChestFields} when the table loads. The
         * array starts empty because the vanilla entries are in the modern loot table already.
         */
        public static WeightedRandomChestContent[] field_111019_a = new WeightedRandomChestContent[0];

        public Piece() {
        }

        protected Piece(int componentType) {
            super(componentType);
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tag) {
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tag) {
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            return false;
        }

        private int getTotalWeight(List weights) {
            boolean left = false;
            int total = 0;
            for (Object o : weights) {
                PieceWeight weight = (PieceWeight) o;
                if (weight.field_78824_d > 0 && weight.field_78827_c < weight.field_78824_d) left = true;
                total += weight.field_78826_b;
            }
            return left ? total : -1;
        }

        private Piece getNextComponent(Start start, List weights, List list, Random rand, int x, int y, int z, int mode, int depth) {
            int total = this.getTotalWeight(weights);
            boolean more = total > 0 && depth <= 30;
            for (int tries = 0; tries < 5 && more; ++tries) {
                int drawn = rand.nextInt(total);
                for (Object o : weights) {
                    PieceWeight weight = (PieceWeight) o;
                    drawn -= weight.field_78826_b;
                    if (drawn >= 0) continue;
                    if (!weight.func_78822_a(depth) || weight == start.theNetherBridgePieceWeight && !weight.field_78825_e) break;
                    Piece piece = createNextComponentRandom(weight, list, rand, x, y, z, mode, depth);
                    if (piece == null) continue;
                    ++weight.field_78827_c;
                    start.theNetherBridgePieceWeight = weight;
                    if (!weight.func_78823_a()) weights.remove(weight);
                    return piece;
                }
            }
            return End.func_74971_a(list, rand, x, y, z, mode, depth);
        }

        private StructureComponent getNextComponent(Start start, List list, Random rand, int x, int y, int z, int mode, int depth, boolean inside) {
            if (Math.abs(x - start.getBoundingBox().minX) > 112 || Math.abs(z - start.getBoundingBox().minZ) > 112) {
                return End.func_74971_a(list, rand, x, y, z, mode, depth);
            }
            Piece piece = this.getNextComponent(start, inside ? start.secondaryWeights : start.primaryWeights, list, rand, x, y, z, mode, depth + 1);
            if (piece != null) {
                list.add(piece);
                start.field_74967_d.add(piece);
            }
            return piece;
        }

        protected StructureComponent getNextComponentNormal(Start start, List list, Random rand, int across, int up, boolean inside) {
            StructureBoundingBox b = this.boundingBox;
            switch (this.coordBaseMode) {
                case 0:
                    return this.getNextComponent(start, list, rand, b.minX + across, b.minY + up, b.maxZ + 1, this.coordBaseMode, this.getComponentType(), inside);
                case 1:
                    return this.getNextComponent(start, list, rand, b.minX - 1, b.minY + up, b.minZ + across, this.coordBaseMode, this.getComponentType(), inside);
                case 2:
                    return this.getNextComponent(start, list, rand, b.minX + across, b.minY + up, b.minZ - 1, this.coordBaseMode, this.getComponentType(), inside);
                case 3:
                    return this.getNextComponent(start, list, rand, b.maxX + 1, b.minY + up, b.minZ + across, this.coordBaseMode, this.getComponentType(), inside);
                default:
                    return null;
            }
        }

        protected StructureComponent getNextComponentX(Start start, List list, Random rand, int up, int along, boolean inside) {
            StructureBoundingBox b = this.boundingBox;
            switch (this.coordBaseMode) {
                case 0:
                case 2:
                    return this.getNextComponent(start, list, rand, b.minX - 1, b.minY + up, b.minZ + along, 1, this.getComponentType(), inside);
                case 1:
                case 3:
                    return this.getNextComponent(start, list, rand, b.minX + along, b.minY + up, b.minZ - 1, 2, this.getComponentType(), inside);
                default:
                    return null;
            }
        }

        protected StructureComponent getNextComponentZ(Start start, List list, Random rand, int up, int along, boolean inside) {
            StructureBoundingBox b = this.boundingBox;
            switch (this.coordBaseMode) {
                case 0:
                case 2:
                    return this.getNextComponent(start, list, rand, b.maxX + 1, b.minY + up, b.minZ + along, 3, this.getComponentType(), inside);
                case 1:
                case 3:
                    return this.getNextComponent(start, list, rand, b.minX + along, b.minY + up, b.maxZ + 1, 0, this.getComponentType(), inside);
                default:
                    return null;
            }
        }

        protected static boolean isAboveGround(StructureBoundingBox box) {
            return box != null && box.minY > 10;
        }

        /** The game's own chests take the modern loot table, which has what mods added to the list too. */
        @Override
        protected boolean generateStructureChestContents(World world, StructureBoundingBox box, Random rand, int x, int y, int z,
                WeightedRandomChestContent[] contents, int rolls) {
            if (!super.generateStructureChestContents(world, box, rand, x, y, z, contents, rolls)) return false;
            var table = ChestLootBridge1710.tableFor(StructureChestFields.NETHER_FORTRESS);
            if (table != null && contents == field_111019_a
                    && world.getTileEntity(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z)) instanceof TileEntityChest chest
                    && chest.mcc$container() instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity container) {
                container.clearContent();
                container.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, table), rand.nextLong());
            }
            return true;
        }

        final void mcc$brick(World world, StructureBoundingBox box, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.fillWithBlocks(world, box, x1, y1, z1, x2, y2, z2, Blocks.nether_brick, Blocks.nether_brick, false);
        }

        final void mcc$fence(World world, StructureBoundingBox box, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.fillWithBlocks(world, box, x1, y1, z1, x2, y2, z2, Blocks.nether_brick_fence, Blocks.nether_brick_fence, false);
        }

        final void mcc$air(World world, StructureBoundingBox box, int x1, int y1, int z1, int x2, int y2, int z2) {
            this.fillWithBlocks(world, box, x1, y1, z1, x2, y2, z2, Blocks.air, Blocks.air, false);
        }

        /** Nether brick from under the piece down to the ground. */
        final void mcc$pillars(World world, StructureBoundingBox box, int x1, int x2, int z1, int z2) {
            for (int x = x1; x <= x2; ++x) {
                for (int z = z1; z <= z2; ++z) this.func_151554_b(world, Blocks.nether_brick, 0, x, -1, z, box);
            }
        }

        /** The walls and the ceiling the entrance and the wart room share. */
        final void mcc$hall(World world, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 3, 0, 12, 4, 12);
            this.mcc$air(world, box, 0, 5, 0, 12, 13, 12);
            this.mcc$brick(world, box, 0, 5, 0, 1, 12, 12);
            this.mcc$brick(world, box, 11, 5, 0, 12, 12, 12);
            this.mcc$brick(world, box, 2, 5, 11, 4, 12, 12);
            this.mcc$brick(world, box, 8, 5, 11, 10, 12, 12);
            this.mcc$brick(world, box, 5, 9, 11, 7, 12, 12);
            this.mcc$brick(world, box, 2, 5, 0, 4, 12, 1);
            this.mcc$brick(world, box, 8, 5, 0, 10, 12, 1);
            this.mcc$brick(world, box, 5, 9, 0, 7, 12, 1);
            this.mcc$brick(world, box, 2, 11, 2, 10, 12, 10);
        }

        /** Their windows and the top of their walls (three of the four corners have a fence, as in the original). */
        final void mcc$battlements(World world, StructureBoundingBox box) {
            for (int i = 1; i <= 11; i += 2) {
                this.mcc$fence(world, box, i, 10, 0, i, 11, 0);
                this.mcc$fence(world, box, i, 10, 12, i, 11, 12);
                this.mcc$fence(world, box, 0, 10, i, 0, 11, i);
                this.mcc$fence(world, box, 12, 10, i, 12, 11, i);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick, 0, i, 13, 0, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick, 0, i, 13, 12, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick, 0, 0, 13, i, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick, 0, 12, 13, i, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, i + 1, 13, 0, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, i + 1, 13, 12, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 0, 13, i + 1, box);
                this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 12, 13, i + 1, box);
            }
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 0, 13, 0, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 0, 13, 12, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 0, 13, 0, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 12, 13, 0, box);
            for (int i = 3; i <= 9; i += 2) {
                this.mcc$fence(world, box, 1, 7, i, 1, 8, i);
                this.mcc$fence(world, box, 11, 7, i, 11, 8, i);
            }
        }

        /** What they stand on. */
        final void mcc$feet(World world, StructureBoundingBox box) {
            this.mcc$brick(world, box, 4, 2, 0, 8, 2, 12);
            this.mcc$brick(world, box, 0, 2, 4, 12, 2, 8);
            this.mcc$brick(world, box, 4, 0, 0, 8, 1, 3);
            this.mcc$brick(world, box, 4, 0, 9, 8, 1, 12);
            this.mcc$brick(world, box, 0, 0, 4, 3, 1, 8);
            this.mcc$brick(world, box, 9, 0, 4, 12, 1, 8);
            this.mcc$pillars(world, box, 4, 8, 0, 2);
            this.mcc$pillars(world, box, 4, 8, 10, 12);
            this.mcc$pillars(world, box, 0, 2, 4, 8);
            this.mcc$pillars(world, box, 10, 12, 4, 8);
        }
    }

    public static class Straight extends Piece {
        public Straight() {
        }

        public Straight(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 1, 3, false);
        }

        public static Straight createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, -3, 0, 5, 10, 19, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Straight(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 3, 0, 4, 4, 18);
            this.mcc$air(world, box, 1, 5, 0, 3, 7, 18);
            this.mcc$brick(world, box, 0, 5, 0, 0, 5, 18);
            this.mcc$brick(world, box, 4, 5, 0, 4, 5, 18);
            this.mcc$brick(world, box, 0, 2, 0, 4, 2, 5);
            this.mcc$brick(world, box, 0, 2, 13, 4, 2, 18);
            this.mcc$brick(world, box, 0, 0, 0, 4, 1, 3);
            this.mcc$brick(world, box, 0, 0, 15, 4, 1, 18);
            this.mcc$pillars(world, box, 0, 4, 0, 2);
            this.mcc$pillars(world, box, 0, 4, 16, 18);
            this.mcc$fence(world, box, 0, 1, 1, 0, 4, 1);
            this.mcc$fence(world, box, 0, 3, 4, 0, 4, 4);
            this.mcc$fence(world, box, 0, 3, 14, 0, 4, 14);
            this.mcc$fence(world, box, 0, 1, 17, 0, 4, 17);
            this.mcc$fence(world, box, 4, 1, 1, 4, 4, 1);
            this.mcc$fence(world, box, 4, 3, 4, 4, 4, 4);
            this.mcc$fence(world, box, 4, 3, 14, 4, 4, 14);
            this.mcc$fence(world, box, 4, 1, 17, 4, 4, 17);
            return true;
        }
    }

    public static class Crossing3 extends Piece {
        public Crossing3() {
        }

        public Crossing3(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        protected Crossing3(Random rand, int x, int z) {
            super(0);
            this.coordBaseMode = rand.nextInt(4);
            this.boundingBox = new StructureBoundingBox(x, 64, z, x + 19 - 1, 73, z + 19 - 1);
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 8, 3, false);
            this.getNextComponentX((Start) start, list, rand, 3, 8, false);
            this.getNextComponentZ((Start) start, list, rand, 3, 8, false);
        }

        public static Crossing3 createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -8, -3, 0, 19, 10, 19, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Crossing3(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 7, 3, 0, 11, 4, 18);
            this.mcc$brick(world, box, 0, 3, 7, 18, 4, 11);
            this.mcc$air(world, box, 8, 5, 0, 10, 7, 18);
            this.mcc$air(world, box, 0, 5, 8, 18, 7, 10);
            this.mcc$brick(world, box, 7, 5, 0, 7, 5, 7);
            this.mcc$brick(world, box, 7, 5, 11, 7, 5, 18);
            this.mcc$brick(world, box, 11, 5, 0, 11, 5, 7);
            this.mcc$brick(world, box, 11, 5, 11, 11, 5, 18);
            this.mcc$brick(world, box, 0, 5, 7, 7, 5, 7);
            this.mcc$brick(world, box, 11, 5, 7, 18, 5, 7);
            this.mcc$brick(world, box, 0, 5, 11, 7, 5, 11);
            this.mcc$brick(world, box, 11, 5, 11, 18, 5, 11);
            this.mcc$brick(world, box, 7, 2, 0, 11, 2, 5);
            this.mcc$brick(world, box, 7, 2, 13, 11, 2, 18);
            this.mcc$brick(world, box, 7, 0, 0, 11, 1, 3);
            this.mcc$brick(world, box, 7, 0, 15, 11, 1, 18);
            this.mcc$pillars(world, box, 7, 11, 0, 2);
            this.mcc$pillars(world, box, 7, 11, 16, 18);
            this.mcc$brick(world, box, 0, 2, 7, 5, 2, 11);
            this.mcc$brick(world, box, 13, 2, 7, 18, 2, 11);
            this.mcc$brick(world, box, 0, 0, 7, 3, 1, 11);
            this.mcc$brick(world, box, 15, 0, 7, 18, 1, 11);
            this.mcc$pillars(world, box, 0, 2, 7, 11);
            this.mcc$pillars(world, box, 16, 18, 7, 11);
            return true;
        }
    }

    public static class Crossing extends Piece {
        public Crossing() {
        }

        public Crossing(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 2, 0, false);
            this.getNextComponentX((Start) start, list, rand, 0, 2, false);
            this.getNextComponentZ((Start) start, list, rand, 0, 2, false);
        }

        public static Crossing createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -2, 0, 0, 7, 9, 7, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Crossing(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 6, 1, 6);
            this.mcc$air(world, box, 0, 2, 0, 6, 7, 6);
            this.mcc$brick(world, box, 0, 2, 0, 1, 6, 0);
            this.mcc$brick(world, box, 0, 2, 6, 1, 6, 6);
            this.mcc$brick(world, box, 5, 2, 0, 6, 6, 0);
            this.mcc$brick(world, box, 5, 2, 6, 6, 6, 6);
            this.mcc$brick(world, box, 0, 2, 0, 0, 6, 1);
            this.mcc$brick(world, box, 0, 2, 5, 0, 6, 6);
            this.mcc$brick(world, box, 6, 2, 0, 6, 6, 1);
            this.mcc$brick(world, box, 6, 2, 5, 6, 6, 6);
            this.mcc$brick(world, box, 2, 6, 0, 4, 6, 0);
            this.mcc$fence(world, box, 2, 5, 0, 4, 5, 0);
            this.mcc$brick(world, box, 2, 6, 6, 4, 6, 6);
            this.mcc$fence(world, box, 2, 5, 6, 4, 5, 6);
            this.mcc$brick(world, box, 0, 6, 2, 0, 6, 4);
            this.mcc$fence(world, box, 0, 5, 2, 0, 5, 4);
            this.mcc$brick(world, box, 6, 6, 2, 6, 6, 4);
            this.mcc$fence(world, box, 6, 5, 2, 6, 5, 4);
            this.mcc$pillars(world, box, 0, 6, 0, 6);
            return true;
        }
    }

    public static class Stairs extends Piece {
        public Stairs() {
        }

        public Stairs(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentZ((Start) start, list, rand, 6, 2, false);
        }

        public static Stairs createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -2, 0, 0, 7, 11, 7, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Stairs(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 6, 1, 6);
            this.mcc$air(world, box, 0, 2, 0, 6, 10, 6);
            this.mcc$brick(world, box, 0, 2, 0, 1, 8, 0);
            this.mcc$brick(world, box, 5, 2, 0, 6, 8, 0);
            this.mcc$brick(world, box, 0, 2, 1, 0, 8, 6);
            this.mcc$brick(world, box, 6, 2, 1, 6, 8, 6);
            this.mcc$brick(world, box, 1, 2, 6, 5, 8, 6);
            this.mcc$fence(world, box, 0, 3, 2, 0, 5, 4);
            this.mcc$fence(world, box, 6, 3, 2, 6, 5, 2);
            this.mcc$fence(world, box, 6, 3, 4, 6, 5, 4);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick, 0, 5, 2, 5, box);
            this.mcc$brick(world, box, 4, 2, 5, 4, 3, 5);
            this.mcc$brick(world, box, 3, 2, 5, 3, 4, 5);
            this.mcc$brick(world, box, 2, 2, 5, 2, 5, 5);
            this.mcc$brick(world, box, 1, 2, 5, 1, 6, 5);
            this.mcc$brick(world, box, 1, 7, 1, 5, 7, 4);
            this.mcc$air(world, box, 6, 8, 2, 6, 8, 4);
            this.mcc$brick(world, box, 2, 6, 0, 4, 8, 0);
            this.mcc$fence(world, box, 2, 5, 0, 4, 5, 0);
            this.mcc$pillars(world, box, 0, 6, 0, 6);
            return true;
        }
    }

    public static class Throne extends Piece {
        private boolean hasSpawner;

        public Throne() {
        }

        public Throne(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tag) {
            this.hasSpawner = tag.getBoolean("Mob");
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tag) {
            tag.setBoolean("Mob", this.hasSpawner);
        }

        public static Throne createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -2, 0, 0, 7, 8, 9, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Throne(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$air(world, box, 0, 2, 0, 6, 7, 7);
            this.mcc$brick(world, box, 1, 0, 0, 5, 1, 7);
            this.mcc$brick(world, box, 1, 2, 1, 5, 2, 7);
            this.mcc$brick(world, box, 1, 3, 2, 5, 3, 7);
            this.mcc$brick(world, box, 1, 4, 3, 5, 4, 7);
            this.mcc$brick(world, box, 1, 2, 0, 1, 4, 2);
            this.mcc$brick(world, box, 5, 2, 0, 5, 4, 2);
            this.mcc$brick(world, box, 1, 5, 2, 1, 5, 3);
            this.mcc$brick(world, box, 5, 5, 2, 5, 5, 3);
            this.mcc$brick(world, box, 0, 5, 3, 0, 5, 8);
            this.mcc$brick(world, box, 6, 5, 3, 6, 5, 8);
            this.mcc$brick(world, box, 1, 5, 8, 5, 5, 8);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 1, 6, 3, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_fence, 0, 5, 6, 3, box);
            this.mcc$fence(world, box, 0, 6, 3, 0, 6, 8);
            this.mcc$fence(world, box, 6, 6, 3, 6, 6, 8);
            this.mcc$fence(world, box, 1, 6, 8, 5, 7, 8);
            this.mcc$fence(world, box, 2, 8, 8, 4, 8, 8);
            if (!this.hasSpawner) {
                int i = this.getXWithOffset(3, 5);
                int j = this.getYWithOffset(5);
                int k = this.getZWithOffset(3, 5);
                if (box.isVecInside(i, j, k)) {
                    this.hasSpawner = true;
                    world.setBlock(i, j, k, Blocks.mob_spawner, 0, 2);
                    if (world.getTileEntity(i, j, k) instanceof TileEntityMobSpawner spawner) spawner.func_145881_a().setEntityName("Blaze");
                }
            }
            this.mcc$pillars(world, box, 0, 6, 0, 6);
            return true;
        }
    }

    public static class Entrance extends Piece {
        public Entrance() {
        }

        public Entrance(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 5, 3, true);
        }

        public static Entrance createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -5, -3, 0, 13, 14, 13, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Entrance(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$hall(world, box);
            this.mcc$fence(world, box, 5, 8, 0, 7, 8, 0);
            this.mcc$battlements(world, box);
            this.mcc$feet(world, box);
            this.mcc$brick(world, box, 5, 5, 5, 7, 5, 7);
            this.mcc$air(world, box, 6, 1, 6, 6, 4, 6);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick, 0, 6, 0, 6, box);
            int i = this.getXWithOffset(6, 6);
            int j = this.getYWithOffset(5);
            int k = this.getZWithOffset(6, 6);
            if (box.isVecInside(i, j, k)) LegacyFeatures.spring(world, Blocks.flowing_lava, i, j, k, rand);
            return true;
        }
    }

    public static class Corridor5 extends Piece {
        public Corridor5() {
        }

        public Corridor5(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 1, 0, true);
        }

        public static Corridor5 createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, 0, 0, 5, 7, 5, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Corridor5(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 4, 1, 4);
            this.mcc$air(world, box, 0, 2, 0, 4, 5, 4);
            this.mcc$brick(world, box, 0, 2, 0, 0, 5, 4);
            this.mcc$brick(world, box, 4, 2, 0, 4, 5, 4);
            this.mcc$fence(world, box, 0, 3, 1, 0, 4, 1);
            this.mcc$fence(world, box, 0, 3, 3, 0, 4, 3);
            this.mcc$fence(world, box, 4, 3, 1, 4, 4, 1);
            this.mcc$fence(world, box, 4, 3, 3, 4, 4, 3);
            this.mcc$brick(world, box, 0, 6, 0, 4, 6, 4);
            this.mcc$pillars(world, box, 0, 4, 0, 4);
            return true;
        }
    }

    public static class Crossing2 extends Piece {
        public Crossing2() {
        }

        public Crossing2(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 1, 0, true);
            this.getNextComponentX((Start) start, list, rand, 0, 1, true);
            this.getNextComponentZ((Start) start, list, rand, 0, 1, true);
        }

        public static Crossing2 createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, 0, 0, 5, 7, 5, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Crossing2(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 4, 1, 4);
            this.mcc$air(world, box, 0, 2, 0, 4, 5, 4);
            this.mcc$brick(world, box, 0, 2, 0, 0, 5, 0);
            this.mcc$brick(world, box, 4, 2, 0, 4, 5, 0);
            this.mcc$brick(world, box, 0, 2, 4, 0, 5, 4);
            this.mcc$brick(world, box, 4, 2, 4, 4, 5, 4);
            this.mcc$brick(world, box, 0, 6, 0, 4, 6, 4);
            this.mcc$pillars(world, box, 0, 4, 0, 4);
            return true;
        }
    }

    public static class Corridor2 extends Piece {
        private boolean field_111020_b;

        public Corridor2() {
        }

        public Corridor2(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
            this.field_111020_b = rand.nextInt(3) == 0;
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tag) {
            this.field_111020_b = tag.getBoolean("Chest");
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tag) {
            tag.setBoolean("Chest", this.field_111020_b);
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentZ((Start) start, list, rand, 0, 1, true);
        }

        public static Corridor2 createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, 0, 0, 5, 7, 5, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Corridor2(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 4, 1, 4);
            this.mcc$air(world, box, 0, 2, 0, 4, 5, 4);
            this.mcc$brick(world, box, 0, 2, 0, 0, 5, 4);
            this.mcc$fence(world, box, 0, 3, 1, 0, 4, 1);
            this.mcc$fence(world, box, 0, 3, 3, 0, 4, 3);
            this.mcc$brick(world, box, 4, 2, 0, 4, 5, 0);
            this.mcc$brick(world, box, 1, 2, 4, 4, 5, 4);
            this.fillWithBlocks(world, box, 1, 3, 4, 1, 4, 4, Blocks.nether_brick_fence, Blocks.nether_brick, false);
            this.fillWithBlocks(world, box, 3, 3, 4, 3, 4, 4, Blocks.nether_brick_fence, Blocks.nether_brick, false);
            if (this.field_111020_b && box.isVecInside(this.getXWithOffset(1, 3), this.getYWithOffset(2), this.getZWithOffset(1, 3))) {
                this.field_111020_b = false;
                this.generateStructureChestContents(world, box, rand, 1, 2, 3, field_111019_a, 2 + rand.nextInt(4));
            }
            this.mcc$brick(world, box, 0, 6, 0, 4, 6, 4);
            this.mcc$pillars(world, box, 0, 4, 0, 4);
            return true;
        }
    }

    public static class Corridor extends Piece {
        private boolean field_111021_b;

        public Corridor() {
        }

        public Corridor(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
            this.field_111021_b = rand.nextInt(3) == 0;
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tag) {
            this.field_111021_b = tag.getBoolean("Chest");
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tag) {
            tag.setBoolean("Chest", this.field_111021_b);
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentX((Start) start, list, rand, 0, 1, true);
        }

        public static Corridor createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, 0, 0, 5, 7, 5, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Corridor(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 4, 1, 4);
            this.mcc$air(world, box, 0, 2, 0, 4, 5, 4);
            this.mcc$brick(world, box, 4, 2, 0, 4, 5, 4);
            this.mcc$fence(world, box, 4, 3, 1, 4, 4, 1);
            this.mcc$fence(world, box, 4, 3, 3, 4, 4, 3);
            this.mcc$brick(world, box, 0, 2, 0, 0, 5, 0);
            this.mcc$brick(world, box, 0, 2, 4, 3, 5, 4);
            this.fillWithBlocks(world, box, 1, 3, 4, 1, 4, 4, Blocks.nether_brick_fence, Blocks.nether_brick, false);
            this.fillWithBlocks(world, box, 3, 3, 4, 3, 4, 4, Blocks.nether_brick_fence, Blocks.nether_brick, false);
            if (this.field_111021_b && box.isVecInside(this.getXWithOffset(3, 3), this.getYWithOffset(2), this.getZWithOffset(3, 3))) {
                this.field_111021_b = false;
                this.generateStructureChestContents(world, box, rand, 3, 2, 3, field_111019_a, 2 + rand.nextInt(4));
            }
            this.mcc$brick(world, box, 0, 6, 0, 4, 6, 4);
            this.mcc$pillars(world, box, 0, 4, 0, 4);
            return true;
        }
    }

    public static class Corridor3 extends Piece {
        public Corridor3() {
        }

        public Corridor3(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 1, 0, true);
        }

        public static Corridor3 createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, -7, 0, 5, 14, 10, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Corridor3(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            int stairs = this.getMetadataWithOffset(Blocks.nether_brick_stairs, 2);
            for (int z = 0; z <= 9; ++z) {
                int floor = Math.max(1, 7 - z);
                int roof = Math.min(Math.max(floor + 5, 14 - z), 13);
                this.mcc$brick(world, box, 0, 0, z, 4, floor, z);
                this.mcc$air(world, box, 1, floor + 1, z, 3, roof - 1, z);
                if (z <= 6) {
                    for (int x = 1; x <= 3; ++x) this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, stairs, x, floor + 1, z, box);
                }
                this.mcc$brick(world, box, 0, roof, z, 4, roof, z);
                this.mcc$brick(world, box, 0, floor + 1, z, 0, roof - 1, z);
                this.mcc$brick(world, box, 4, floor + 1, z, 4, roof - 1, z);
                if ((z & 1) == 0) {
                    this.mcc$fence(world, box, 0, floor + 2, z, 0, floor + 3, z);
                    this.mcc$fence(world, box, 4, floor + 2, z, 4, floor + 3, z);
                }
            }
            this.mcc$pillars(world, box, 0, 4, 0, 9);
            return true;
        }
    }

    public static class Corridor4 extends Piece {
        public Corridor4() {
        }

        public Corridor4(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            int side = this.coordBaseMode == 1 || this.coordBaseMode == 2 ? 5 : 1;
            this.getNextComponentX((Start) start, list, rand, 0, side, rand.nextInt(8) > 0);
            this.getNextComponentZ((Start) start, list, rand, 0, side, rand.nextInt(8) > 0);
        }

        public static Corridor4 createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -3, 0, 0, 9, 7, 9, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new Corridor4(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$brick(world, box, 0, 0, 0, 8, 1, 8);
            this.mcc$air(world, box, 0, 2, 0, 8, 5, 8);
            this.mcc$brick(world, box, 0, 6, 0, 8, 6, 5);
            this.mcc$brick(world, box, 0, 2, 0, 2, 5, 0);
            this.mcc$brick(world, box, 6, 2, 0, 8, 5, 0);
            this.mcc$fence(world, box, 1, 3, 0, 1, 4, 0);
            this.mcc$fence(world, box, 7, 3, 0, 7, 4, 0);
            this.mcc$brick(world, box, 0, 2, 4, 8, 2, 8);
            this.mcc$air(world, box, 1, 1, 4, 2, 2, 4);
            this.mcc$air(world, box, 6, 1, 4, 7, 2, 4);
            this.mcc$fence(world, box, 0, 3, 8, 8, 3, 8);
            this.mcc$fence(world, box, 0, 3, 6, 0, 3, 7);
            this.mcc$fence(world, box, 8, 3, 6, 8, 3, 7);
            this.mcc$brick(world, box, 0, 3, 4, 0, 5, 5);
            this.mcc$brick(world, box, 8, 3, 4, 8, 5, 5);
            this.mcc$brick(world, box, 1, 3, 5, 2, 5, 5);
            this.mcc$brick(world, box, 6, 3, 5, 7, 5, 5);
            this.mcc$fence(world, box, 1, 4, 5, 1, 5, 5);
            this.mcc$fence(world, box, 7, 4, 5, 7, 5, 5);
            this.mcc$pillars(world, box, 0, 8, 0, 5);
            return true;
        }
    }

    public static class NetherStalkRoom extends Piece {
        public NetherStalkRoom() {
        }

        public NetherStalkRoom(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(StructureComponent start, List list, Random rand) {
            this.getNextComponentNormal((Start) start, list, rand, 5, 3, true);
            this.getNextComponentNormal((Start) start, list, rand, 5, 11, true);
        }

        public static NetherStalkRoom createValidComponent(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -5, -3, 0, 13, 14, 13, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new NetherStalkRoom(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            this.mcc$hall(world, box);
            this.mcc$battlements(world, box);
            int stairs = this.getMetadataWithOffset(Blocks.nether_brick_stairs, 3);
            for (int step = 0; step <= 6; ++step) {
                int z = step + 4;
                for (int x = 5; x <= 7; ++x) this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, stairs, x, 5 + step, z, box);
                if (z >= 5 && z <= 8) this.mcc$brick(world, box, 5, 5, z, 7, step + 4, z);
                else if (z >= 9 && z <= 10) this.mcc$brick(world, box, 5, 8, z, 7, step + 4, z);
                if (step >= 1) this.mcc$air(world, box, 5, 6 + step, z, 7, 9 + step, z);
            }
            for (int x = 5; x <= 7; ++x) this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, stairs, x, 12, 11, box);
            this.mcc$fence(world, box, 5, 6, 7, 5, 7, 7);
            this.mcc$fence(world, box, 7, 6, 7, 7, 7, 7);
            this.mcc$air(world, box, 5, 13, 12, 7, 13, 12);
            this.mcc$brick(world, box, 2, 5, 2, 3, 5, 3);
            this.mcc$brick(world, box, 2, 5, 9, 3, 5, 10);
            this.mcc$brick(world, box, 2, 5, 4, 2, 5, 8);
            this.mcc$brick(world, box, 9, 5, 2, 10, 5, 3);
            this.mcc$brick(world, box, 9, 5, 9, 10, 5, 10);
            this.mcc$brick(world, box, 10, 5, 4, 10, 5, 8);
            int east = this.getMetadataWithOffset(Blocks.nether_brick_stairs, 0);
            int west = this.getMetadataWithOffset(Blocks.nether_brick_stairs, 1);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, west, 4, 5, 2, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, west, 4, 5, 3, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, west, 4, 5, 9, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, west, 4, 5, 10, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, east, 8, 5, 2, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, east, 8, 5, 3, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, east, 8, 5, 9, box);
            this.placeBlockAtCurrentPosition(world, Blocks.nether_brick_stairs, east, 8, 5, 10, box);
            this.fillWithBlocks(world, box, 3, 4, 4, 4, 4, 8, Blocks.soul_sand, Blocks.soul_sand, false);
            this.fillWithBlocks(world, box, 8, 4, 4, 9, 4, 8, Blocks.soul_sand, Blocks.soul_sand, false);
            this.fillWithBlocks(world, box, 3, 5, 4, 4, 5, 8, Blocks.nether_wart, Blocks.nether_wart, false);
            this.fillWithBlocks(world, box, 8, 5, 4, 9, 5, 8, Blocks.nether_wart, Blocks.nether_wart, false);
            this.mcc$feet(world, box);
            return true;
        }
    }

    /** Where a bridge breaks off. */
    public static class End extends Piece {
        private int fillSeed;

        public End() {
        }

        public End(int componentType, Random rand, StructureBoundingBox box, int mode) {
            super(componentType);
            this.coordBaseMode = mode;
            this.boundingBox = box;
            this.fillSeed = rand.nextInt();
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tag) {
            this.fillSeed = tag.getInteger("Seed");
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tag) {
            tag.setInteger("Seed", this.fillSeed);
        }

        public static End func_74971_a(List list, Random rand, int x, int y, int z, int mode, int depth) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, -1, -3, 0, 5, 10, 8, mode);
            return isAboveGround(box) && StructureComponent.findIntersecting(list, box) == null ? new End(depth, rand, box, mode) : null;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            Random broken = new Random(this.fillSeed);
            for (int x = 0; x <= 4; ++x) {
                for (int y = 3; y <= 4; ++y) this.mcc$brick(world, box, x, y, 0, x, y, broken.nextInt(8));
            }
            this.mcc$brick(world, box, 0, 5, 0, 0, 5, broken.nextInt(8));
            this.mcc$brick(world, box, 4, 5, 0, 4, 5, broken.nextInt(8));
            for (int x = 0; x <= 4; ++x) this.mcc$brick(world, box, x, 2, 0, x, 2, broken.nextInt(5));
            for (int x = 0; x <= 4; ++x) {
                for (int y = 0; y <= 1; ++y) this.mcc$brick(world, box, x, y, 0, x, y, broken.nextInt(3));
            }
            return true;
        }
    }

    /** The crossing a fortress begins with. It counts its own pieces: 1.7.10 kept one count for the game, which had one thread. */
    public static class Start extends Crossing3 {
        public PieceWeight theNetherBridgePieceWeight;
        public List primaryWeights;
        public List secondaryWeights;
        public ArrayList field_74967_d = new ArrayList();

        public Start() {
        }

        public Start(Random rand, int x, int z) {
            super(rand, x, z);
            this.primaryWeights = mcc$weights(primaryComponents);
            this.secondaryWeights = mcc$weights(secondaryComponents);
        }

        private static List mcc$weights(PieceWeight[] weights) {
            List out = new ArrayList();
            for (PieceWeight w : weights) out.add(new PieceWeight(w.weightClass, w.field_78826_b, w.field_78824_d, w.field_78825_e));
            return out;
        }
    }
}
