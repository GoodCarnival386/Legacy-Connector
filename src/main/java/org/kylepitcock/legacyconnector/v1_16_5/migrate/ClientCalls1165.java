package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.io.File;
import java.util.Locale;
import java.util.Map;
import net.minecraft.CrashReport;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.LeashKnotModel;
import net.minecraft.client.model.MinecartModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/**
 * 1.16 client calls whose shape 1.17 to 1.21 changed (rendering and client, session mc1165-render, round 3): {@code Minecraft} members, the inventory
 * click of the game mode, and the vanilla models 1.16 built in code (1.17 bakes them from layer definitions: the root comes from the same definition the
 * game registers, so the part names and boxes are vanilla's).
 */
public final class ClientCalls1165 {
    private ClientCalls1165() {}

    // ---- Minecraft

    /** {@code Minecraft.getResourcePackDirectory()}: a {@code File} in 1.16, a {@code Path} since 1.18. */
    public static File resourcePackDirectory(Minecraft mc) {
        return mc.getResourcePackDirectory().toFile();
    }

    /** {@code Minecraft.loadLevel(id)}: 1.19 moved opening a saved world to {@code WorldOpenFlows}; a failure goes back to the title screen. */
    public static void loadLevel(Minecraft mc, String levelId) {
        mc.createWorldOpenFlows().openWorld(levelId, () -> mc.setScreen(new TitleScreen()));
    }

    /** {@code Minecraft.setLevel(level)}: 1.20.5 added why the level changes. */
    public static void setLevel(Minecraft mc, ClientLevel level) {
        mc.setLevel(level, ReceivingLevelScreen.Reason.OTHER);
    }

    /** {@code Minecraft.crash(report)}: static since 1.20.2, with the game and its folder. */
    public static void crash(CrashReport report) {
        Minecraft mc = Minecraft.getInstance();
        Minecraft.crash(mc, mc.gameDirectory, report);
    }

    // ---- sounds, the main menu

    /** {@code =args} token of 1.16's {@code AbstractSoundInstance(sound, source)}: 1.19 takes the random source; an unseeded one, as vanilla's sounds use. */
    public static RandomSource soundRandom() {
        return SoundInstance.createUnseededRandom();
    }

    /** {@code =args} token of 1.16's {@code EntityBoundSoundInstance} constructors: 1.19 takes the seed of the sound's variant pick. */
    public static long soundSeed() {
        return SoundInstance.createUnseededRandom().nextLong();
    }

    /** {@code SimpleSoundInstance.forRecord(sound, x, y, z)}: 1.21 named it {@code forJukeboxSong} and takes a position vector. */
    public static SimpleSoundInstance forRecord(SoundEvent sound, double x, double y, double z) {
        return SimpleSoundInstance.forJukeboxSong(sound, new Vec3(x, y, z));
    }

    /**
     * {@code =args} token of Forge 36's {@code renderMainMenu(screen, poseStack, font, width, height)}: NeoForge adds the title screen's fade as the alpha
     * of the text colour (shifted into the top byte); 1.16 drew the lines opaque.
     */
    public static int opaqueText() {
        return 0xFF000000;
    }

    /** {@code =args} token of 1.16's {@code ItemPropertyFunction.call(stack, level, entity)}: 1.17 added the seed; 0 is what vanilla passes for none. */
    public static int noSeed() {
        return 0;
    }

    /** {@code =args} token: a 1.16 {@code double} parameter that 1.17 made a {@code float} (the ash particle's gravity). */
    public static float narrow(double value) {
        return (float) value;
    }

    // ---- ClientLevel, LanguageInfo

    /** {@code ClientLevel.onChunkLoaded(x, z)}: 1.17 takes a {@code ChunkPos}. */
    public static void onChunkLoaded(ClientLevel level, int x, int z) {
        level.onChunkLoaded(new ChunkPos(x, z));
    }

    /**
     * {@code LanguageInfo.getJavaLocale()}: 1.19.3 made the language a record without its code; the code is the key the language manager lists it under,
     * and the locale is built from it as 1.16 did ({@code en_us} -> language {@code en}, country {@code us}). The game's current locale when the language
     * is not listed.
     */
    @SuppressWarnings("deprecation")
    public static Locale javaLocale(LanguageInfo info) {
        LanguageManager languages = Minecraft.getInstance().getLanguageManager();
        for (Map.Entry<String, LanguageInfo> e : languages.getLanguages().entrySet()) {
            if (e.getValue().equals(info)) {
                String[] parts = e.getKey().split("_", 2);
                return parts.length == 1 ? new Locale(e.getKey()) : new Locale(parts[0], parts[1]);
            }
        }
        return languages.getJavaLocale();
    }

    // ---- MultiPlayerGameMode

    /**
     * {@code handleInventoryMouseClick(...)} returned the menu's click result in 1.16 (1.17 made it void): the stack the clicked slot held before the click,
     * as 1.16's {@code Container.clicked} reported it for a plain click; empty for a click outside the slots.
     */
    public static ItemStack handleInventoryMouseClick(MultiPlayerGameMode gameMode, int containerId, int slot, int button, ClickType type, Player player) {
        AbstractContainerMenu menu = player != null ? player.containerMenu : null;
        ItemStack before = menu != null && slot >= 0 && slot < menu.slots.size() ? menu.getSlot(slot).getItem().copy() : ItemStack.EMPTY;
        gameMode.handleInventoryMouseClick(containerId, slot, button, type, player);
        return before;
    }

    // ---- vanilla models built in code (=args tokens of their constructors)

    /** {@code new ElytraModel()}: the root of vanilla's elytra layer. */
    public static ModelPart elytraRoot() {
        return ElytraModel.createLayer().bakeRoot();
    }

    /** {@code new BoatModel()}: the root of vanilla's boat layer. */
    public static ModelPart boatRoot() {
        return BoatModel.createBodyModel().bakeRoot();
    }

    /** {@code new SpiderModel()}. */
    public static ModelPart spiderRoot() {
        return SpiderModel.createSpiderBodyLayer().bakeRoot();
    }

    /** {@code new PigModel()} (1.16's {@code PigModel(0.0F)}). */
    public static ModelPart pigRoot() {
        return PigModel.createBodyLayer(CubeDeformation.NONE).bakeRoot();
    }

    /** {@code new CowModel()}. */
    public static ModelPart cowRoot() {
        return CowModel.createBodyLayer().bakeRoot();
    }

    /** {@code new MinecartModel()}. */
    public static ModelPart minecartRoot() {
        return MinecartModel.createBodyLayer().bakeRoot();
    }

    /** {@code new LeashKnotModel()}. */
    public static ModelPart leashKnotRoot() {
        return LeashKnotModel.createBodyLayer().bakeRoot();
    }

    /**
     * {@code new EndermanModel(inflate)}: vanilla's enderman layer with the inflation on every box but the head's (1.16 built the enderman on a humanoid
     * body made with inflation 0 and replaced every part but the head with boxes of its own, inflated).
     */
    public static ModelPart endermanRoot(float inflate) {
        MeshDefinition mesh = EndermanModel.createBodyLayer().mesh;
        mesh.getRoot().children.forEach((name, part) -> {
            if (!name.equals("head")) inflate(part, inflate);
        });
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    /**
     * {@code new SlimeModel(texOffsetY)}: 1.16 built the body cube at texture offset (0, texOffsetY): the inner body with its eyes and mouth for an
     * offset above 0 (vanilla: 16), the outer cube otherwise (vanilla: 0); vanilla's layer with the cube moved to that offset.
     */
    public static ModelPart slimeRoot(int texOffsetY) {
        MeshDefinition mesh = (texOffsetY > 0 ? SlimeModel.createInnerBodyLayer() : SlimeModel.createOuterBodyLayer()).mesh;
        texOffs(mesh.getRoot().getChild("cube"), 0, texOffsetY);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    /** {@code new SkeletonModel()}: 1.16's {@code SkeletonModel(0.0F, false)}. */
    public static ModelPart skeletonRoot() {
        return skeletonRoot(0.0F, false);
    }

    /**
     * {@code new SkeletonModel(inflate, armor)}: the armor variant is a plain humanoid body with the inflation on a 64 x 32 texture (1.16 skipped the thin
     * limbs for it); otherwise vanilla's skeleton layer with the inflation on every box.
     */
    public static ModelPart skeletonRoot(float inflate, boolean armor) {
        if (armor) return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(inflate), 0.0F), 64, 32).bakeRoot();
        // 1.16's skeleton: a humanoid body with the inflation, its thin arms and legs inflated too
        MeshDefinition mesh = SkeletonModel.createBodyLayer().mesh;
        inflate(mesh.getRoot(), inflate);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    /** {@code new HorseModel(inflate)}: vanilla's horse mesh with the inflation (64 x 64). */
    public static ModelPart horseRoot(float inflate) {
        return LayerDefinition.create(HorseModel.createBodyMesh(new CubeDeformation(inflate)), 64, 64).bakeRoot();
    }

    /** {@code new SkullModel()}: 1.16's default head (the wither skull's: texture offset 0, 35 on a 64 x 64 texture). */
    public static ModelPart skullRoot() {
        return skullRoot(0, 35, 64, 64);
    }

    /** {@code new SkullModel(u, v, texWidth, texHeight)}: 1.16's head part, an 8 x 8 x 8 box at the texture offset, as vanilla's head mesh places it. */
    public static ModelPart skullRoot(int u, int v, int texWidth, int texHeight) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(u, v).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, texWidth, texHeight).bakeRoot();
    }

    /** {@code new VillagerModel(inflate)}: 1.16's {@code this(inflate, 64, 64)}. */
    public static ModelPart villagerRoot(float inflate) {
        return villagerRoot(inflate, 64, 64);
    }

    /** {@code VillagerModel(inflate, texWidth, texHeight)}: vanilla's villager mesh with the inflation on every box (1.16 inflated them all). */
    public static ModelPart villagerRoot(float inflate, int texWidth, int texHeight) {
        MeshDefinition mesh = VillagerModel.createBodyModel();
        inflate(mesh.getRoot(), inflate);
        return LayerDefinition.create(mesh, texWidth, texHeight).bakeRoot();
    }

    /**
     * {@code IllagerModel(inflate, yOffset, texWidth, texHeight)} (a subclass's super call; vanilla used 0, 0, 64, 64): vanilla's illager mesh with the
     * inflation on every box, and the parts 1.16 placed at {@code yOffset} moved down by it: the parts of the root, and the nose, which 1.16 placed at
     * {@code yOffset - 2} below the head that already carried the offset.
     */
    public static ModelPart illagerRoot(float inflate, float yOffset, int texWidth, int texHeight) {
        MeshDefinition mesh = net.minecraft.client.model.IllagerModel.createBodyLayer().mesh;
        inflate(mesh.getRoot(), inflate);
        ModelPart root = LayerDefinition.create(mesh, texWidth, texHeight).bakeRoot();
        if (yOffset != 0.0F) {
            for (ModelPart part : root.children.values()) moveDown(part, yOffset);
            moveDown(root.getChild("head").getChild("nose"), yOffset);
        }
        return root;
    }

    // ---- layer meshes with 1.16's constructor arguments (1.17's layer definitions have none; the access transformer opens their builder state)

    /** Adds {@code grow} to the deformation of every cube of the part and its children (1.16's inflation argument, added to each box's own). */
    static void inflate(net.minecraft.client.model.geom.builders.PartDefinition part, float grow) {
        if (grow == 0.0F) return;
        java.util.List<net.minecraft.client.model.geom.builders.CubeDefinition> cubes = new java.util.ArrayList<>(part.cubes.size());
        for (net.minecraft.client.model.geom.builders.CubeDefinition c : part.cubes) {
            cubes.add(new net.minecraft.client.model.geom.builders.CubeDefinition(c.comment, c.texCoord.u(), c.texCoord.v(), c.origin.x(), c.origin.y(),
                    c.origin.z(), c.dimensions.x(), c.dimensions.y(), c.dimensions.z(), c.grow.extend(grow), c.mirror, c.texScale.u(), c.texScale.v(),
                    c.visibleFaces));
        }
        part.cubes = java.util.List.copyOf(cubes);
        for (net.minecraft.client.model.geom.builders.PartDefinition child : part.children.values()) inflate(child, grow);
    }

    /** Moves the texture offset of every cube of the part (not its children) to {@code (u, v)}. */
    static void texOffs(net.minecraft.client.model.geom.builders.PartDefinition part, int u, int v) {
        java.util.List<net.minecraft.client.model.geom.builders.CubeDefinition> cubes = new java.util.ArrayList<>(part.cubes.size());
        for (net.minecraft.client.model.geom.builders.CubeDefinition c : part.cubes) {
            cubes.add(new net.minecraft.client.model.geom.builders.CubeDefinition(c.comment, u, v, c.origin.x(), c.origin.y(), c.origin.z(),
                    c.dimensions.x(), c.dimensions.y(), c.dimensions.z(), c.grow, c.mirror, c.texScale.u(), c.texScale.v(), c.visibleFaces));
        }
        part.cubes = java.util.List.copyOf(cubes);
    }

    /** Moves a baked part's pivot (and the pose it resets to) down by {@code dy}. */
    private static void moveDown(ModelPart part, float dy) {
        part.y += dy;
        part.setInitialPose(part.storePose());
    }

    // ---- 1.16 entity model constructors (session mc1165-render, 2026-12-18): 1.17 bakes them from layer definitions; each root below is vanilla's
    // layer with the 1.16 constructor's inflation and texture size, so a mod's renderer (or its model subclass's super call) gets the same geometry.

    /** {@code new ZombieModel(inflate, armor)}: the humanoid mesh, 64 x 32 for armor, else 64 x 64 (1.16's {@code this(inflate, 0, 64, armor ? 32 : 64)}). */
    public static ModelPart zombieRoot(float inflate, boolean armor) {
        return zombieRoot(inflate, 0.0F, 64, armor ? 32 : 64);
    }

    /** {@code ZombieModel(inflate, yOffset, texWidth, texHeight)} (a subclass's super call). */
    public static ModelPart zombieRoot(float inflate, float yOffset, int texWidth, int texHeight) {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(inflate), yOffset), texWidth, texHeight).bakeRoot();
    }

    /**
     * {@code QuadrupedModel(legHeight, inflate, ...)}: vanilla's four-legged body mesh with that leg height and inflation on 1.16's default 64 x 32
     * texture; the baby-head arguments pass on to 1.21.1's constructor unchanged.
     */
    public static ModelPart quadrupedRoot(int legHeight, float inflate) {
        return LayerDefinition.create(net.minecraft.client.model.QuadrupedModel.createBodyMesh(legHeight, new CubeDeformation(inflate)), 64, 32).bakeRoot();
    }

    /** {@code new SheepModel()}. */
    public static ModelPart sheepRoot() {
        return net.minecraft.client.model.SheepModel.createBodyLayer().bakeRoot();
    }

    /** {@code new SheepWoolModel()} (Mojang: {@code SheepFurModel}). */
    public static ModelPart sheepFurRoot() {
        return net.minecraft.client.model.SheepFurModel.createFurLayer().bakeRoot();
    }

    /** {@code new SilverfishModel()}. */
    public static ModelPart silverfishRoot() {
        return net.minecraft.client.model.SilverfishModel.createBodyLayer().bakeRoot();
    }

    /** {@code new WitherModel(inflate)} (Mojang: {@code WitherBossModel}; 0.5 is the armor overlay). */
    public static ModelPart witherRoot(float inflate) {
        return net.minecraft.client.model.WitherBossModel.createBodyLayer(new CubeDeformation(inflate)).bakeRoot();
    }

    /** {@code new ArmorStandArmorModel(inflate)}. */
    public static ModelPart armorStandArmorRoot(float inflate) {
        return net.minecraft.client.model.ArmorStandArmorModel.createBodyLayer(new CubeDeformation(inflate)).bakeRoot();
    }

    /** {@code ArmorStandArmorModel(inflate, texWidth, texHeight)} (a subclass's super call): vanilla's armour-stand armour mesh on that texture size. */
    public static ModelPart armorStandArmorRoot(float inflate, int texWidth, int texHeight) {
        MeshDefinition mesh = net.minecraft.client.model.ArmorStandArmorModel.createBodyLayer(new CubeDeformation(inflate)).mesh;
        return LayerDefinition.create(mesh, texWidth, texHeight).bakeRoot();
    }

    /** {@code new ArmorStandModel()} and {@code new ArmorStandModel(inflate)}: vanilla's armour-stand mesh with the inflation on every box (1.16 inflated all). */
    public static ModelPart armorStandRoot(float inflate) {
        MeshDefinition mesh = net.minecraft.client.model.ArmorStandModel.createBodyLayer().mesh;
        inflate(mesh.getRoot(), inflate);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    /** {@code new ArmorStandModel()} (1.16's {@code this(0.0F)}). */
    public static ModelPart armorStandRoot() {
        return armorStandRoot(0.0F);
    }

    /** {@code new ChickenModel()}. */
    public static ModelPart chickenRoot() {
        return net.minecraft.client.model.ChickenModel.createBodyLayer().bakeRoot();
    }

    /** {@code new DrownedModel(inflate, armor)}: 1.16's {@code this(inflate, 0, 64, armor ? 32 : 64)}. */
    public static ModelPart drownedRoot(float inflate, boolean armor) {
        return drownedRoot(inflate, 0.0F, 64, armor ? 32 : 64);
    }

    /**
     * {@code DrownedModel(inflate, yOffset, texWidth, texHeight)} (a subclass's super call): vanilla's drowned mesh with the inflation on that texture
     * size, every part of the root moved down by {@code yOffset} (1.16 put it on the biped's parts and on the drowned's own left arm and leg).
     */
    public static ModelPart drownedRoot(float inflate, float yOffset, int texWidth, int texHeight) {
        MeshDefinition mesh = net.minecraft.client.model.DrownedModel.createBodyLayer(new CubeDeformation(inflate)).mesh;
        ModelPart root = LayerDefinition.create(mesh, texWidth, texHeight).bakeRoot();
        if (yOffset != 0.0F) for (ModelPart part : root.children.values()) moveDown(part, yOffset);
        return root;
    }

    /** {@code new CatModel(inflate)}: the ocelot mesh with the inflation (64 x 32; 0.01 is the collar). */
    public static ModelPart catRoot(float inflate) {
        return LayerDefinition.create(net.minecraft.client.model.OcelotModel.createBodyMesh(new CubeDeformation(inflate)), 64, 32).bakeRoot();
    }

    /** {@code new MagmaCubeModel()} (Mojang: {@code LavaSlimeModel}). */
    public static ModelPart lavaSlimeRoot() {
        return net.minecraft.client.model.LavaSlimeModel.createBodyLayer().bakeRoot();
    }

    /** {@code new ShieldModel()}. */
    public static ModelPart shieldRoot() {
        return net.minecraft.client.model.ShieldModel.createLayer().bakeRoot();
    }

    /** {@code new ShulkerModel()}. */
    public static ModelPart shulkerRoot() {
        return net.minecraft.client.model.ShulkerModel.createBodyLayer().bakeRoot();
    }

    /** {@code new TropicalFishBModel(inflate)} (Mojang: {@code TropicalFishModelB}; 0.008 is the pattern layer). */
    public static ModelPart tropicalFishBRoot(float inflate) {
        return net.minecraft.client.model.TropicalFishModelB.createBodyLayer(new CubeDeformation(inflate)).bakeRoot();
    }

    /**
     * The block entity item renderer 1.17 added to {@code BlockRenderDispatcher(shaper, colors)}: the game's own (the item renderer's), so a 1.16
     * dispatcher a mod builds or subclasses draws block entity items as the game's does.
     */
    public static net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer blockEntityItemRenderer() {
        return Minecraft.getInstance().getItemRenderer().getBlockEntityRenderer();
    }

    /** 1.16's {@code WeightedBakedModel.WeightedModel.model}: 1.17's weighted wrapper holds the model as its data. */
    public static net.minecraft.client.resources.model.BakedModel weightedEntryModel(net.minecraft.util.random.WeightedEntry.Wrapper<?> entry) {
        return entry.data() instanceof net.minecraft.client.resources.model.BakedModel model ? model : null;
    }

    /**
     * Forge 36's {@code RenderTypeLookup.setRenderLayer(block, predicate)}: the chunk layers the predicate accepts become the block's render type set, as
     * NeoForge's own setter does, but at any time (Forge 36 had no loading-phase check; mods reset layers in resource reload listeners).
     */
    public static void setBlockRenderLayer(net.minecraft.world.level.block.Block block, java.util.function.Predicate<net.minecraft.client.renderer.RenderType> predicate) {
        net.minecraft.client.renderer.RenderType[] types = net.minecraft.client.renderer.RenderType.chunkBufferLayers().stream().filter(predicate)
                .toArray(net.minecraft.client.renderer.RenderType[]::new);
        net.neoforged.neoforge.client.ChunkRenderTypeSet set = net.neoforged.neoforge.client.ChunkRenderTypeSet.of(types);
        synchronized (net.minecraft.client.renderer.ItemBlockRenderTypes.class) {
            net.minecraft.client.renderer.ItemBlockRenderTypes.BLOCK_RENDER_TYPES.put(block, set);
        }
    }

    /** Forge 36's {@code RenderTypeLookup.setRenderLayer(block, type)}, at any time. */
    public static void setBlockRenderLayer(net.minecraft.world.level.block.Block block, net.minecraft.client.renderer.RenderType type) {
        setBlockRenderLayer(block, type::equals);
    }

    /**
     * Forge 36's {@code IForgeBakedModel.getBakedModel()} (Forge 37 made it private): the model itself, Forge 36's default, unless the model's class
     * declares the method (a wrapper answering the model it wraps).
     */
    public static net.minecraft.client.resources.model.BakedModel getBakedModel(net.minecraft.client.resources.model.BakedModel model) {
        java.lang.invoke.MethodHandle own = OWN_BAKED_MODEL.get(model.getClass());
        if (own == null) return model;
        try {
            return (net.minecraft.client.resources.model.BakedModel) own.invoke(model);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    /** {@code super.getBakedModel()} of a model class: Forge 36's default, the model itself. */
    public static net.minecraft.client.resources.model.BakedModel baseGetBakedModel(net.minecraft.client.resources.model.BakedModel model) {
        return model;
    }

    private static final ClassValue<java.lang.invoke.MethodHandle> OWN_BAKED_MODEL = new ClassValue<>() {
        @Override
        protected java.lang.invoke.MethodHandle computeValue(Class<?> c) {
            for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                try {
                    java.lang.reflect.Method m = k.getDeclaredMethod("getBakedModel");
                    if (java.lang.reflect.Modifier.isStatic(m.getModifiers())
                            || !net.minecraft.client.resources.model.BakedModel.class.isAssignableFrom(m.getReturnType())) continue;
                    m.setAccessible(true);
                    return java.lang.invoke.MethodHandles.lookup().unreflect(m);
                } catch (NoSuchMethodException ignored) {
                    // not on this class
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            }
            return null;
        }
    };
}
