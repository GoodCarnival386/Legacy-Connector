package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.reflect.Field;
import net.minecraft.server.MinecraftServer;

/**
 * Fields that 1.16 mods read by reflection and whose type changed since: the loader turns their SRG id into a name of this class
 * ({@code Mcp1165Names.REFLECTED_STAND_INS}), the lookup on the game class fails and answers this class's field, and {@code Field.get} in mod code (routed
 * through {@code Early1201}) gives the value in the 1.16 type.
 * <p>
 * Also fields Forge added that NeoForge 1.21.1 has no counterpart for, looked up by their Forge name ({@code ObfuscationReflectionHelper.findField}): Forge
 * 1.17 to 1.20.1's {@code ItemStack.capNBT} (the stack's capability data; Sophisticated Core hashes and compares stacks with it) reads as null, no
 * capability data, as for a stack without capabilities.
 */
public final class ReflectedFields1165 {
    /** {@code MinecraftServer.resources} of 1.16 ({@code ServerResources}); never holds a value. */
    public static Object legacy$serverResources;
    /** Forge's {@code ItemStack.capNBT}; never holds a value. */
    public static Object capNBT;
    // --- ATM8 client gaps
    /** Forge 1.17-1.19.2's {@code Screen.tooltipFont} (the font of the tooltip being drawn); reads as the game's font. Never holds a value. */
    public static Object tooltipFont;
    // --- END ATM8 client gaps
    /**
     * Forge 1.16's {@code RenderTypeLookup.blockRenderChecks} (block delegate -> the render layers it draws in), which a connected textures library
     * reads to keep a block's own layers when it adds its models' ones. NeoForge keeps a block's layers as a render type set
     * ({@code ItemBlockRenderTypes.getRenderLayers}); the stand-in reads as a map answering that set as the predicate. Never holds a value.
     */
    public static Object blockRenderChecks;

    private ReflectedFields1165() {}

    /** The stand-in for {@code owner.name}, or null when it is not one. */
    public static Field standIn(Class<?> owner, String name) {
        if (owner == null) return null;
        boolean server = "legacy$serverResources".equals(name) && MinecraftServer.class.isAssignableFrom(owner);
        boolean capNbt = "capNBT".equals(name) && net.minecraft.world.item.ItemStack.class.isAssignableFrom(owner);
        boolean tooltip = "tooltipFont".equals(name) && extendsClass(owner, "net.minecraft.client.gui.screens.Screen");
        boolean renderChecks = "blockRenderChecks".equals(name) && owner.getName().equals("net.minecraft.client.renderer.ItemBlockRenderTypes");
        if (!server && !capNbt && !tooltip && !renderChecks) return null;
        try {
            return ReflectedFields1165.class.getField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    /** Whether {@code type} is or extends the class named, without loading that class (client classes on a server). */
    static boolean extendsClass(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) if (c.getName().equals(name)) return true;
        return false;
    }

    public static Object get(Field field, Object target) {
        if (field.getName().equals("capNBT")) return null;
        if (field.getName().equals("tooltipFont")) return ClientFont.font();
        if (field.getName().equals("blockRenderChecks")) return ClientRenderChecks.MAP;
        return target instanceof MinecraftServer server ? Misc1165.serverResourcesOf(server) : null;
    }

    /** The client's font; its own class so a server never loads client classes. */
    private static final class ClientFont {
        static Object font() {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            return mc != null ? mc.font : null;
        }
    }

    /**
     * The read-only view behind {@link #blockRenderChecks}: a key is a block or its delegate (a supplier of the block); the value tests a render type
     * against the block's current layers, so a layer set later is seen. Iterating it yields nothing (NeoForge keeps no per-block predicates).
     */
    private static final class ClientRenderChecks extends java.util.AbstractMap<Object, java.util.function.Predicate<net.minecraft.client.renderer.RenderType>> {
        static final ClientRenderChecks MAP = new ClientRenderChecks();

        @Override
        public java.util.function.Predicate<net.minecraft.client.renderer.RenderType> get(Object key) {
            Object entry = key instanceof java.util.function.Supplier<?> supplier ? supplier.get() : key;
            if (!(entry instanceof net.minecraft.world.level.block.Block block)) return null;
            return type -> net.minecraft.client.renderer.ItemBlockRenderTypes.getRenderLayers(block.defaultBlockState()).contains(type);
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        @Override
        public java.util.Set<Entry<Object, java.util.function.Predicate<net.minecraft.client.renderer.RenderType>>> entrySet() {
            return java.util.Set.of();
        }
    }

    /** 1.16 mods only read these; a write has nothing to change. */
    public static void set(Field field, Object target, Object value) {
    }
}
