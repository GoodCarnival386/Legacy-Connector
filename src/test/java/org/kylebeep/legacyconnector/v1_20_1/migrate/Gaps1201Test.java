package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Members 1.20.1 had that had no answer: what the layer's helpers say. */
class Gaps1201Test {
    private static ResourceLocation at(String path) {
        return ResourceLocation.fromNamespaceAndPath("test", path);
    }

    private static final PlayerSkin GAME = new PlayerSkin(at("skin"), "url", at("cape"), at("elytra"), PlayerSkin.Model.WIDE, true);

    @Test
    void aPlayerWithNoGetterOfItsOwnKeepsTheGamesRecord() {
        assertSame(GAME, LegacyPlayerSkin1201.apply(new Object(), GAME));
    }

    @Test
    void whatAModsGettersAnswerGoesIntoTheRecord() {
        class Own implements LegacySkinTexture1201, LegacyModelName1201, LegacyCloakTexture1201, LegacyListedPlayer1201 {
            boolean listed = true;

            @Override
            public boolean legacyconnector$listed() {
                return listed;
            }

            @Override
            public ResourceLocation getSkinTextureLocation() {
                // super.getSkinTextureLocation() comes back here through getSkin(): the game's record answers
                assertSame(GAME, LegacyPlayerSkin1201.apply(this, GAME));
                return at("own");
            }

            @Override
            public String getModelName() {
                return "slim";
            }

            @Override
            public ResourceLocation getCloakTextureLocation() {
                return at("own_cape");
            }
        }
        Own own = new Own();
        PlayerSkin skin = LegacyPlayerSkin1201.apply(own, GAME);
        assertEquals(new PlayerSkin(at("own"), "url", at("own_cape"), at("elytra"), PlayerSkin.Model.SLIM, true), skin);
        assertEquals(skin, LegacyPlayerSkin1201.apply(own, GAME), "asked again");
        // 1.20.1 drew no cape for a player without a list entry, whatever the location
        own.listed = false;
        assertNull(LegacyPlayerSkin1201.apply(own, GAME).capeTexture());
    }

    @Test
    void aModsCapeLoadedAnswerDecidesTheCape() {
        LegacyCapeLoaded1201 no = () -> false;
        assertNull(LegacyPlayerSkin1201.apply(no, GAME).capeTexture());
        LegacyCapeLoaded1201 yes = () -> true;
        assertEquals(at("cape"), LegacyPlayerSkin1201.apply(yes, GAME).capeTexture());
    }

    @Test
    void eachBuiltInEnchantmentCategoryIsAClassOfItsOwnInTheOldOrder() {
        List<String> names = List.of("ARMOR", "ARMOR_FEET", "ARMOR_LEGS", "ARMOR_CHEST", "ARMOR_HEAD", "WEAPON", "DIGGER", "FISHING_ROD", "TRIDENT",
                "BREAKABLE", "BOW", "WEARABLE", "CROSSBOW", "VANISHABLE");
        for (int i = 0; i < names.size(); i++) {
            LegacyEnchantmentCategory c = LegacyEnchantmentCategory.values()[i];
            assertEquals(names.get(i), c.name());
            assertEquals(LegacyEnchantmentCategory.class.getName() + "$" + (i + 1), c.getClass().getName());
        }
        assertSame(LegacyEnchantmentCategory.class, LegacyEnchantmentCategory.MACE.getClass());
    }

    @Test
    void vanishableAsksBreakableAsIn1201() {
        // 1.20.1's own class of VANISHABLE ends in BREAKABLE.canEnchant(item): a hook of BREAKABLE counts there too
        GameForTests.boot();
        assertTrue(LegacyEnchantmentCategory.VANISHABLE.canEnchant(Items.IRON_PICKAXE));
        assertTrue(LegacyEnchantmentCategory.VANISHABLE.canEnchant(Items.CARVED_PUMPKIN));
        assertFalse(LegacyEnchantmentCategory.VANISHABLE.canEnchant(Items.STICK));
    }

    @Test
    void whatAHookMakesAWeaponGetsTheSwordTags() {
        GameForTests.boot();
        var out = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
        LegacyEnchantments.hookedCategoryTags(LegacyEnchantmentCategory.WEAPON::canEnchant, out);
        assertEquals(java.util.Set.of(), out.keySet(), "no hook, no file");
        LegacyEnchantments.hookedCategoryTags(i -> i == Items.STICK || i == Items.IRON_SWORD, out);
        String own = "{\"replace\":false,\"values\":[\"minecraft:stick\"]}", at = "data/minecraft/tags/item/enchantable/";
        assertEquals(java.util.Set.of(at + "sword.json", at + "sharp_weapon.json"), out.keySet());
        for (var file : out.values()) assertEquals(own, new String(file.get(), java.nio.charset.StandardCharsets.UTF_8));
    }

    @Test
    void theTwoOldEntityTypePredicatesAnswerAsTheyDid() {
        GameForTests.boot();
        var type = EntityTypeView1201.asType(EntityTypePredicate.of(EntityType.PIG));
        assertSame(EntityType.PIG, type.type);
        assertTrue(type.matches(EntityType.PIG));
        assertFalse(type.matches(EntityType.COW));
        assertEquals("\"minecraft:pig\"", type.serializeToJson().toString());
        var tag = EntityTypeView1201.asTag(EntityTypePredicate.of(EntityTypeTags.SKELETONS));
        assertEquals("\"#minecraft:skeletons\"", tag.serializeToJson().toString());
        assertEquals(EntityType.PIG.is(EntityTypeTags.SKELETONS), tag.matches(EntityType.PIG));
        assertFalse(EntityTypeView1201.isTag(EntityTypePredicate.of(EntityType.PIG)));
        assertFalse(EntityTypeView1201.isType(EntityTypePredicate.of(EntityTypeTags.SKELETONS)));
    }

    /** A player class of a mod; made without its constructor. */
    static class Listed extends net.minecraft.client.player.RemotePlayer implements LegacyListedPlayer1201 {
        boolean listed;

        Listed() {
            super(null, null);
        }

        @Override
        public boolean legacyconnector$listed() {
            return listed;
        }
    }

    static class WithItsOwnCape extends Listed implements LegacyCapeLoaded1201 {
        @Override
        public boolean isCapeLoaded() {
            return !listed;
        }
    }

    @Test
    void capeLoadedMeansListedAndAModsOwnAnswerComesFirst() throws ReflectiveOperationException {
        GameForTests.entities();
        Listed player = Allocated.of(Listed.class);
        for (boolean listed : new boolean[] {true, false}) {
            player.listed = listed;
            assertEquals(listed, MiddleClientCompat.isCapeLoaded(player));
            assertEquals(listed, MiddleClientCompat.isElytraLoaded(player));
        }
        assertTrue(MiddleClientCompat.isCapeLoaded(Allocated.of(WithItsOwnCape.class)));
    }

    static class OwnSword extends net.minecraft.world.item.SwordItem {
        OwnSword() {
            super(null, null);
        }

        public float getDamage() {
            return MiscCompat.swordDamage(this) + 3.5F; // the translated super.getDamage()
        }
    }

    static class OwnAxe extends net.minecraft.world.item.AxeItem {
        OwnAxe() {
            super(null, null);
        }

        public float getAttackDamage() {
            return 9.0F;
        }
    }

    @Test
    void aModItemsOwnNumbersComeBeforeWhatItWasMadeWith() throws ReflectiveOperationException {
        GameForTests.boot();
        OwnSword sword = Allocated.of(OwnSword.class);
        Allocated.set(sword, net.minecraft.world.item.Item.class, "components", Items.IRON_SWORD.components());
        assertEquals(MiscCompat.swordDamage((net.minecraft.world.item.SwordItem) Items.IRON_SWORD) + 3.5F, MiscCompat.askSwordDamage(sword));
        assertEquals(9.0F, MiscCompat.askDiggerDamage(Allocated.of(OwnAxe.class)));
        var plain = (net.minecraft.world.item.DiggerItem) Items.IRON_AXE;
        assertTrue(MiscCompat.askDiggerDamage(plain) > 0);
        assertEquals(MiscCompat.diggerDamage(plain), MiscCompat.askDiggerDamage(plain));
        assertSame(LegacyArmorMaterials.IRON, ArmorCompat.askMaterial((net.minecraft.world.item.ArmorItem) Items.IRON_HELMET));
    }

    @Test
    void aPlainRegistryAccessIsAnsweredAsAFrozenOne() {
        RegistryAccess plain = new RegistryAccess.ImmutableRegistryAccess(List.of());
        RegistryAccess.Frozen frozen = MiddleClientCompat.frozen(plain);
        assertEquals(plain.registries().count(), frozen.registries().count());
        assertSame(frozen, MiddleClientCompat.frozen(frozen));
        assertNull(MiddleClientCompat.frozen(null));
    }

    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** An object without its constructor: an entity without a world, a screen without a game. */
    @SuppressWarnings("unchecked")
    private static <T> T bare(Class<T> type) throws Exception {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return (T) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type);
    }

    /** A mod's crossbow mob that overrides the four-argument shot and ends it in a super call. */
    public static class Aiming extends Zombie implements CrossbowAttackMob {
        int shots, aims;
        float angle;

        public Aiming() {
            super((net.minecraft.world.level.Level) null);
        }

        public void shootCrossbowProjectile(LivingEntity target, ItemStack crossbow, Projectile projectile, float angle) {
            this.shots++;
            this.angle = angle;
            // what the loader makes of super.shootCrossbowProjectile(...)
            Round13Compat.shootCrossbowProjectile((CrossbowAttackMob) this, target, crossbow, projectile, angle);
        }

        @Override
        public void setChargingCrossbow(boolean charging) {}

        @Override
        public void onCrossbowAttackPerformed() {}

        @Override
        public void performRangedAttack(LivingEntity target, float velocity) {}
    }

    /** One that only overrides the five-argument shot, which the pillager's four-argument one went on to. */
    public static class Arcing extends Aiming {
        @Override
        public void shootCrossbowProjectile(LivingEntity target, ItemStack crossbow, Projectile projectile, float angle) {
            Round13Compat.shootCrossbowProjectile((CrossbowAttackMob) this, target, crossbow, projectile, angle);
        }

        public void shootCrossbowProjectile(LivingEntity user, LivingEntity target, Projectile projectile, float angle, float velocity) {
            this.aims++;
            this.angle = velocity;
        }
    }

    @Test
    void aCrossbowsShotReachesTheMobsOwnMethodOnce() throws Exception {
        Aiming mob = bare(Aiming.class);
        Round13Compat.askCrossbowShot(mob, null, null, null, 7.0F);
        assertEquals(1, mob.shots, "the override runs; its super call gets the default");
        assertEquals(7.0F, mob.angle);
    }

    @Test
    void theDefaultGoesOnToTheMobsFiveArgumentMethodWithVelocity16() throws Exception {
        Arcing mob = bare(Arcing.class);
        Round13Compat.askCrossbowShot(mob, null, null, null, 7.0F);
        assertEquals(1, mob.aims);
        assertEquals(1.6F, mob.angle);
    }

    /** Mods register their triggers under the id they ask the trigger for. */
    @Test
    void anUnregisteredTriggerAnswersItsOwnId() {
        class Own implements CriterionTrigger<net.minecraft.advancements.CriterionTriggerInstance> {
            public ResourceLocation getId() {
                return at("own_trigger");
            }

            @Override
            public void addPlayerListener(net.minecraft.server.PlayerAdvancements a, Listener<net.minecraft.advancements.CriterionTriggerInstance> l) {}

            @Override
            public void removePlayerListener(net.minecraft.server.PlayerAdvancements a, Listener<net.minecraft.advancements.CriterionTriggerInstance> l) {}

            @Override
            public void removePlayerListeners(net.minecraft.server.PlayerAdvancements a) {}

            @Override
            public com.mojang.serialization.Codec<net.minecraft.advancements.CriterionTriggerInstance> codec() {
                return null;
            }
        }
        assertEquals(at("own_trigger"), Round5Compat.triggerId(new Own()));
    }

    /** A condition that implements the interface itself, not through the abstract class. */
    static class DirectCondition implements net.minecraft.advancements.CriterionTriggerInstance {
        public ResourceLocation getCriterion() {
            return at("direct");
        }

        public com.google.gson.JsonObject serializeToJson(LegacySerializationContext context) {
            com.google.gson.JsonObject json = new com.google.gson.JsonObject();
            json.addProperty("count", 3);
            return json;
        }

        @Override
        public void validate(net.minecraft.advancements.critereon.CriterionValidator validator) {}
    }

    @Test
    void aDirectConditionNamesItsTriggerAndWritesItsFields() {
        assertEquals(at("direct"), Round6Compat.criterionId(new DirectCondition()));
        assertEquals("{\"count\":3}", CritCompat.conditionsToJson(new DirectCondition(), LegacySerializationContext.INSTANCE).toString());
    }

    @Test
    void aModsOwnDrawingLoopRunsTheTypesWholeEnd() throws Exception {
        class Type implements ParticleRenderType {
            int ended;

            @Override
            public com.mojang.blaze3d.vertex.BufferBuilder begin(com.mojang.blaze3d.vertex.Tesselator t, net.minecraft.client.renderer.texture.TextureManager m) {
                return null;
            }

            public void end(com.mojang.blaze3d.vertex.Tesselator tesselator) {
                this.ended++;
            }
        }
        Type type = new Type();
        Round10ClientCompat.particleEnd(type, bare(com.mojang.blaze3d.vertex.Tesselator.class));
        assertEquals(1, type.ended);
    }

    /** A confirm screen's subclass with its own background, asking the game for it inside. */
    public static class OwnBackground extends net.minecraft.client.gui.screens.Screen {
        int drawn;

        public OwnBackground() {
            super(net.minecraft.network.chat.Component.empty());
        }

        public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics) {
            this.drawn++;
        }
    }

    /** The same for a 1.19.2 (or 1.16.5, 1.18.2) screen, whose method takes a PoseStack. */
    public static class PoseBackground extends net.minecraft.client.gui.screens.Screen {
        int drawn;

        public PoseBackground() {
            super(net.minecraft.network.chat.Component.empty());
        }

        public void renderBackground(com.mojang.blaze3d.vertex.PoseStack pose, int vOffset) {
            this.drawn++;
        }
    }

    @Test
    void anOlderScreensOwnBackgroundRunsThereToo() throws Exception {
        PoseBackground screen = bare(PoseBackground.class);
        assertTrue(ClientCompat.ownOldBackground(screen, null));
        assertEquals(1, screen.drawn);
    }

    private static final List<String> SEEN = new java.util.ArrayList<>();

    /** Notes what is drawn. */
    public static class Notes extends net.minecraft.client.gui.GuiGraphics {
        public Notes() {
            super(null, null);
        }

        @Override
        public void blit(net.minecraft.resources.ResourceLocation picture, int x, int y, int u, int v, int width, int height) {
            SEEN.add(picture.getPath() + " " + x + " " + y + " " + width + " " + height);
        }

        @Override
        public void fillGradient(int x1, int y1, int x2, int y2, int from, int to) {
            SEEN.add("shade");
        }
    }

    public static class ReadBook extends net.minecraft.client.gui.screens.inventory.BookViewScreen {
        public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics) {
            ClientCompat.background(this, graphics); // the translated super call
            SEEN.add("own");
        }
    }

    public static class WrittenBook extends net.minecraft.client.gui.screens.inventory.BookEditScreen {
        public WrittenBook() {
            super(null, null, null);
        }

        public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics) {
            SEEN.add("own");
        }
    }

    /** 1.20.1's book screens drew their page after the background, over whatever a mod's own background had drawn. */
    @Test
    void aBooksPageLiesOverAModsOwnBackground() throws Exception {
        String page = "textures/gui/book.png 64 2 192 192";
        ReadBook read = bare(ReadBook.class);
        read.width = 320;
        SEEN.clear();
        assertTrue(ClientCompat.ownOldBackground(read, bare(Notes.class)));
        assertEquals(List.of("shade", "own", page), SEEN);
        WrittenBook written = bare(WrittenBook.class);
        written.width = 320;
        SEEN.clear();
        assertTrue(ClientCompat.ownOldBackground(written, bare(Notes.class)));
        assertEquals(List.of("own", page), SEEN);
    }

    public static class OwnPause extends net.minecraft.client.gui.screens.PauseScreen {
        int drawn;

        public OwnPause() {
            super(true);
        }

        public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics) {
            this.drawn++;
        }
    }

    /** 1.20.1's pause screen asked for its background only with the menu; without it (F3+Esc) the world stays clear. */
    @Test
    void thePauseScreenWithoutItsMenuAsksForNoBackground() throws Exception {
        OwnPause screen = bare(OwnPause.class); // no constructor: showPauseMenu is false
        assertTrue(!ClientCompat.ownOldBackground(screen, null));
        assertEquals(0, screen.drawn);
        org.kylebeep.legacyconnector.Allocated.set(screen, net.minecraft.client.gui.screens.PauseScreen.class, "showPauseMenu", true);
        assertTrue(ClientCompat.ownOldBackground(screen, null));
        assertEquals(1, screen.drawn);
    }

    @Test
    void aScreensOwnOldBackgroundRunsWhereTheGameAsked() throws Exception {
        OwnBackground screen = bare(OwnBackground.class);
        assertTrue(ClientCompat.ownOldBackground(screen, null));
        assertEquals(1, screen.drawn);
    }
}
