package org.kylepitcock.legacyconnector.core;

/**
 * NeoForge's dedicated server runs {@code Commands.validate()} in {@code Main}, before {@code ServerModLoader.load()} has constructed any mod and fired the
 * registry events, so an argument type that a mod registers through a {@code DeferredRegister<ArgumentTypeInfo>} (Forge 1.20.1's way) is unknown at that
 * point. Commands that a mod adds to {@code Commands} directly (a mixin on its constructor, which Forge 1.20.1 let run after mod loading) then fail the whole
 * server start with "Unregistered argument types". During that one check, argument types of classes outside Minecraft and NeoForge count as registered;
 * every later use goes through the normal registry, so a type that is really never registered still fails when its command is used.
 */
public final class CommandArgumentValidation {
    private CommandArgumentValidation() {}

    /** Set only while {@code Commands.validate()} runs (single-threaded bootstrap). */
    public static volatile boolean inValidate;

    public static boolean deferredToModLoading(Class<?> argumentClass) {
        String n = argumentClass.getName();
        return !(n.startsWith("net.minecraft.") || n.startsWith("com.mojang.") || n.startsWith("net.neoforged.") || n.startsWith("net.minecraftforge."));
    }
}
