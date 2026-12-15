package org.kylepitcock.legacyconnector.loader.transform;

import org.kylepitcock.legacyconnector.loader.LoaderFlags;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Data generation code of a Forge 1.20.1 mod is dead code in a running pack: {@code runData} never runs there, and the data it would write is already in the jar.
 * 1.21.1 changed the datagen API completely (RecipeOutput instead of FinishedRecipe, Criterion instead of CriterionTriggerInstance, registry lookups in the
 * providers), so keeping the code only produces unresolved references. This pass takes it out of the translated classes:
 * <ul>
 *   <li>a class that is a data provider (extends or implements a {@code net.minecraft.data}, model-generator or NeoForge data class, or a jar class that already is
 *       one, or is nested in one) becomes an empty shell: no fields, no interfaces but the jar's own shells, constructors that do nothing (a registration may build one, as Registrate's
 *       {@code blockstate(new Gen()::generate)} does, and only data generation calls it; a shell under another class of the jar throws, it has no plain super
 *       constructor to call);</li>
 *   <li>a method reference to an instance method of a shell (gone with the shell's methods) points to a generated method of the referring class that does nothing;</li>
 *   <li>a method of any other class that takes a {@code GatherDataEvent}, or whose body uses only-datagen classes (recipe/advancement builders, providers), keeps its
 *       signature and returns the default value.</li>
 * </ul>
 * Nothing in a running game calls these; the jar's own resources (data pack JSON) are untouched.
 */
final class Datagen1201 {
    private Datagen1201() {}

    /** Result counters. */
    static final class Stats {
        int classes;
        int methods;

        @Override
        public String toString() {
            return classes + " datagen class(es) emptied, " + methods + " datagen method(s) emptied";
        }
    }

    private static final String[] DATAGEN_PREFIXES = {
            "net/minecraft/data/recipes/", "net/minecraft/data/loot/", "net/minecraft/data/advancements/", "net/minecraft/data/models/",
            "net/minecraft/data/tags/", "net/minecraft/data/info/", "net/minecraft/data/structures/", "net/minecraft/data/registries/",
            "net/neoforged/neoforge/client/model/generators/", "net/neoforged/neoforge/common/data/", "net/neoforged/neoforge/data/",
    };
    private static final String DATAGEN_LOADER = "net/neoforged/neoforge/data/loading/DatagenModLoader";
    private static final Set<String> DATAGEN_CLASSES = Set.of(
            "net/minecraft/data/DataProvider", "net/minecraft/data/DataGenerator", "net/minecraft/data/CachedOutput", "net/minecraft/data/HashCache",
            "net/minecraft/data/PackOutput", "net/minecraft/data/PackOutput$Target", "net/minecraft/data/BlockFamilies", "net/minecraft/data/BlockFamily",
            "net/minecraft/data/BlockFamily$Variant", "net/minecraft/advancements/Advancement$Builder", "net/minecraft/advancements/AdvancementHolder$Builder", "net/minecraft/data/worldgen/BootstapContext",
            "net/minecraft/data/worldgen/BootstrapContext", "net/minecraft/world/level/storage/loot/LootDataId");

    /** Other mods' data generation classes by name (library providers, a package called datagen, record builders). */
    private static final java.util.regex.Pattern DATAGEN_NAME = java.util.regex.Pattern.compile(
            "(?i).*/datagens?/.*|.*(RecipeProvider|LootTableProvider|LootSubProvider|BlockLootTables|TagsProvider|LanguageProvider|ItemModelProvider|BlockStateProvider|RecipeBuilder|AdvancementProvider|SoundDefinitionsProvider|ParticleDescriptionProvider)([$].*)?$");

    /** The verdict by name is a pure function of the name and is asked for every instruction owner of every method (a regex each): answered once per name. */
    private static final java.util.concurrent.ConcurrentHashMap<String, Boolean> NAME_VERDICTS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<String, Boolean> ROLE_VERDICTS = new java.util.concurrent.ConcurrentHashMap<>();

    /** A class of a vanilla or NeoForge data generation package ({@link #DATAGEN_PREFIXES}). */
    static boolean datagenPrefix(String owner) {
        for (String p : DATAGEN_PREFIXES) if (owner.startsWith(p)) return true;
        return false;
    }

    private static boolean datagenName(String owner) {
        if (owner == null) return false;
        Boolean known = NAME_VERDICTS.get(owner);
        if (known == null) {
            known = datagenNameUncached(owner);
            NAME_VERDICTS.put(owner, known);
        }
        return known;
    }

    private static boolean datagenRole(String owner) {
        Boolean known = ROLE_VERDICTS.get(owner);
        if (known == null) {
            known = DATAGEN_ROLE.matcher(owner.substring(owner.lastIndexOf('/') + 1)).matches();
            ROLE_VERDICTS.put(owner, known);
        }
        return known;
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, Boolean> PATTERN_VERDICTS = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean nameMatches(String name) {
        Boolean known = PATTERN_VERDICTS.get(name);
        if (known == null) {
            known = DATAGEN_NAME.matcher(name).matches();
            PATTERN_VERDICTS.put(name, known);
        }
        return known;
    }

    private static boolean datagenNameUncached(String owner) {
        // the world generation "BlockStateProvider" (stateproviders) shares its name with the model data provider
        if (owner.startsWith("net/minecraft/world/level/levelgen/")) return false;
        if (DATAGEN_CLASSES.contains(owner)) return true;
        if (runtimeClassOfBuilder(owner)) return false;
        if (nameMatches(owner)) return true;
        for (String p : DATAGEN_PREFIXES) if (owner.startsWith(p)) return true;
        return false;
    }

    /** Applies the pass to all classes of a jar. */
    static Stats apply(List<ClassNode> nodes) {
        return apply(nodes, name -> false);
    }

    /**
     * Applies the pass to all classes of a jar; {@code levelgenOutside} answers whether a class outside the jar (another jar of the set, the game)
     * is or extends a world generation class ({@code net/minecraft/world/level/levelgen/}), for a class of the jar whose super class lives there.
     */
    static Stats apply(List<ClassNode> nodes, java.util.function.Predicate<String> levelgenOutside) {
        Stats stats = new Stats();
        if (LoaderFlags.KEEP_DATAGEN.on()) return stats; // diagnostics: measure the unresolved references with the datagen code in place
        Map<String, ClassNode> byName = new java.util.HashMap<>();
        for (ClassNode n : nodes) byName.put(n.name, n);
        Set<String> datagen = new HashSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (ClassNode n : nodes) {
                if (datagen.contains(n.name) || (n.access & Opcodes.ACC_ENUM) != 0) continue;
                if (isDatagenClass(n, datagen, byName, levelgenOutside)) {
                    datagen.add(n.name);
                    changed = true;
                }
            }
        }
        VIEW.set(new JarView(byName.keySet(), datagen));
        try {
        for (ClassNode n : nodes) {
            if (datagen.contains(n.name)) {
                shell(n, byName.keySet(), datagen);
                stats.classes++;
            }
            Set<String> self = selfTypes(n, byName);
            for (MethodNode m : n.methods) if (emptyIfDatagen(m, byName.keySet(), datagen, self)) stats.methods++;
            if (!datagen.contains(n.name)) stats.methods += retargetShellReferences(n, datagen);
            if (!datagen.contains(n.name)) {
                // abstract methods that only datagen implementations override
                int before = n.methods.size();
                n.methods.removeIf(m -> (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0 && !m.name.equals("<init>") && descriptorUsesDatagen(m.desc));
                stats.methods += before - n.methods.size();
            }
        }
        } finally {
            VIEW.remove();
        }
        return stats;
    }

    private static boolean isDatagenClass(ClassNode n, Set<String> known, Map<String, ClassNode> byName, java.util.function.Predicate<String> levelgenOutside) {
        // by name alone only a class that has a super class to be a provider of (a plain builder or record is used at run time too: AE2's EntropyRecipeBuilder)
        if ((n.access & Opcodes.ACC_INTERFACE) == 0 && nameMatches(n.name)
                && !"java/lang/Object".equals(n.superName) && !"java/lang/Record".equals(n.superName)
                && !extendsLevelgen(n, byName, levelgenOutside) && !runtimeGameSuper(n.superName)) return true;
        if (datagenSuper(n.superName, known, byName) && !extendsLevelgen(n, byName, levelgenOutside)) return true;
        // a class that extends a runtime game class (a block entity, an entity...) is not a data generator because it implements an interface whose NAME looks like one
        // (Immersive Engineering's IEBlockInterfaces.BlockstateProvider, a block state interface of its block entities)
        boolean runtimeSuper = n.superName != null && (n.superName.startsWith("net/minecraft/") || n.superName.startsWith("net/minecraftforge/"))
                && !n.superName.startsWith("net/minecraft/data/") && !n.superName.contains("/data/") && !n.superName.contains("/datagen/");
        if (!runtimeSuper && n.interfaces != null) for (String i : n.interfaces) if (datagenInterface(i, known, byName)) return true;
        int dollar = n.name.lastIndexOf('$');
        // a class nested in a provider is datagen too, unless it extends a run-time game or loader class: a loot modifier kept next to the provider that
        // generates its JSON is registered and run in the game
        if (dollar > 0 && known.contains(n.name.substring(0, dollar))) return !runtimeGameSuper(n.superName);
        return false;
    }

    /**
     * A super class of the game or the loader that the running game uses (a loot modifier, a block, an entity), not one of the data generation packages: a
     * class in a package called datagen that extends one is run time code (a global loot modifier kept next to the providers that write its JSON); its
     * shell returned no codec and the data packs failed to load.
     */
    static boolean runtimeGameSuper(String sup) {
        if (sup == null) return false;
        boolean game = sup.startsWith("net/minecraft/") || sup.startsWith("net/minecraftforge/") || sup.startsWith("net/neoforged/") || sup.startsWith("legacyconnector/");
        return game && !sup.contains("/data/") && !sup.contains("/datagen/") && !datagenName(sup);
    }

    /** A class whose super chain (through the jar's own classes) reaches a world generation class: a state provider of the mod's trees is not model data generation. */
    /**
     * The class extends a world generation class: its name may end in "BlockStateProvider" (a feature's block state provider, not the model data
     * provider). A super class in another jar of the set is asked through {@code levelgenOutside}: an addon's provider that extends its parent
     * mod's abstract provider ({@code AbstractSupplierBlockStateProvider} over the game's {@code BlockStateProvider}) was taken for a data
     * generator, and every configured feature built with it returned null.
     */
    private static boolean extendsLevelgen(ClassNode n, Map<String, ClassNode> byName, java.util.function.Predicate<String> levelgenOutside) {
        String sup = n.superName;
        for (int depth = 0; sup != null && depth < 16; depth++) {
            if (sup.startsWith("net/minecraft/world/level/levelgen/")) return true;
            ClassNode next = byName.get(sup);
            if (next == null) return levelgenOutside.test(sup);
            sup = next.superName;
        }
        return false;
    }

    private static boolean datagenSuper(String name, Set<String> known, Map<String, ClassNode> byName) {
        // a super class of the jar is decided by its own (earlier) verdict; only classes of other jars and of the game are judged by name
        if (name != null && byName.containsKey(name)) return known.contains(name);
        return name != null && (known.contains(name) || datagenName(name));
    }

    private static final java.util.regex.Pattern BUILDER_RESULT = java.util.regex.Pattern.compile("(?i).*(Result|Finished).*");

    /**
     * A class of another jar nested in its recipe builder that is no finished-recipe result: a processing recipe's parameter object
     * ({@code ProcessingRecipeBuilder$ProcessingRecipeParams}) that the recipe's constructor takes at run time. A subclass of it in another mod was
     * emptied as a data generator (no super class, no methods) and every recipe built with it failed with a VerifyError.
     */
    static boolean runtimeClassOfBuilder(String name) {
        int dollar = name.indexOf('$');
        if (dollar <= 0 || name.startsWith("net/minecraft/") || name.startsWith("net/neoforged/") || name.startsWith("legacyconnector/")) return false;
        String outer = name.substring(0, dollar);
        if (!outer.endsWith("RecipeBuilder") || outer.contains("/datagen/") || outer.contains("/datagens/")) return false;
        String nested = name.substring(name.lastIndexOf('$') + 1);
        return !BUILDER_RESULT.matcher(nested).matches() && !nameMatches(nested);
    }

    /**
     * An interface that makes its implementors data generators: the jar's own by its verdict, the game's and the loader's data interfaces
     * ({@code DataProvider}, the data packages), or one in a package called datagen. Another jar's interface is NOT judged by its name: a library's
     * mixin interface for game objects can be called like a provider (Titanium's {@code IRecipeProvider}, implemented by Industrial Foregoing's
     * blocks and conveyor upgrades, which exist at run time), and its own jar does not count it as data generation either.
     */
    private static boolean datagenInterface(String name, Set<String> known, Map<String, ClassNode> byName) {
        if (name == null) return false;
        if (byName.containsKey(name) || known.contains(name)) return known.contains(name);
        if (DATAGEN_CLASSES.contains(name)) return true;
        for (String p : DATAGEN_PREFIXES) if (name.startsWith(p)) return true;
        return name.contains("/datagen/") || name.contains("/datagens/");
    }

    /** A provider class turns into a shell: nothing to link, nothing to run. */
    private static void shell(ClassNode n, Set<String> jar, Set<String> datagen) {
        n.signature = null;
        // the jar's own interfaces stay (shells too, or plain mod interfaces): a lambda typed with one and returning the shell is linked when its class
        // initialises, even if only data generation calls it (Registrate's ProviderType: RegistrateItemModelProvider as a RegistrateProvider, or
        // LambdaConversionException in Create and every Registrate mod); interfaces of the game and of other jars go
        n.interfaces = n.interfaces == null ? new ArrayList<>() : new ArrayList<>(n.interfaces.stream().filter(jar::contains).toList());
        // static fields stay: a tag provider class doubles as the holder of the mod's TagKey constants
        List<org.objectweb.asm.tree.FieldNode> fields = new ArrayList<>();
        for (org.objectweb.asm.tree.FieldNode f : n.fields) if ((f.access & Opcodes.ACC_STATIC) != 0) fields.add(f);
        n.fields = fields;
        n.visibleAnnotations = null;
        n.invisibleAnnotations = null;
        n.visibleTypeAnnotations = null;
        n.invisibleTypeAnnotations = null;
        n.recordComponents = null;
        n.permittedSubclasses = null;
        // nested classes stay nest members of this host: a shell nest member keeps its static helpers, and its private ones are reached from the host (Mantle's MantleTags.Blocks.init)
        if (n.nestMembers != null) n.nestMembers = new ArrayList<>(n.nestMembers.stream().filter(jar::contains).toList());
        // the super class becomes Object unless it is another class of the jar (which is a shell too, or kept as it was)
        if (n.superName != null && !jar.contains(n.superName) && !n.superName.equals("java/lang/Record")) n.superName = "java/lang/Object";
        List<MethodNode> kept = new ArrayList<>();
        for (MethodNode m : n.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0) {
                m.signature = null; // generic signatures name the datagen types too
                kept.add(m);
                continue;
            }
            if (!m.name.equals("<init>") || descriptorUsesDatagen(m.desc)) continue;
            m.signature = null;
            m.visibleAnnotations = null;
            m.invisibleAnnotations = null;
            m.visibleParameterAnnotations = null;
            m.invisibleParameterAnnotations = null;
            m.exceptions = new ArrayList<>();
            m.tryCatchBlocks = new ArrayList<>();
            m.localVariables = null;
            m.instructions.clear();
            if ("java/lang/Object".equals(n.superName)) {
                m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
                m.instructions.add(new InsnNode(Opcodes.RETURN));
                m.maxStack = 1;
            } else {
                throwing(m);
            }
            kept.add(m);
        }
        n.methods = kept;
    }

    /**
     * Lambda method references whose implementation is an instance method of a shell ({@code new Gen()::generate}, handed to a builder that calls it only in
     * data generation): the shell has no instance methods left, so linking the reference would fail. It points to a new method of this class instead, taking
     * the captured values and the interface's parameters and returning the default value.
     */
    private static int retargetShellReferences(ClassNode n, Set<String> datagen) {
        int count = 0;
        List<MethodNode> added = new ArrayList<>();
        for (MethodNode m : n.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn : m.instructions) {
                if (!(insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode d) || !d.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                        || d.bsmArgs.length < 3 || !(d.bsmArgs[1] instanceof org.objectweb.asm.Handle impl) || !(d.bsmArgs[2] instanceof Type instantiated)) continue;
                int tag = impl.getTag();
                if (tag == Opcodes.H_INVOKESTATIC) continue;
                // a constructor reference to a shell constructor the shell dropped (its parameters are data generation types: Rechiseled's
                // addProvider(RechiseledTextureProvider::new), linked when the mod's constructor runs) gets the stub too; a kept constructor still links
                if (tag == Opcodes.H_NEWINVOKESPECIAL && !(datagen.contains(impl.getOwner()) && descriptorUsesDatagen(impl.getDesc()))) continue;
                // the method may be the shell's own or one it inherited from a library class (Registrate's SpecialBlockStateGen.generate): the bound receiver
                // (the first captured value) is a shell either way, and no longer a subtype of the library class
                Type[] captured = Type.getArgumentTypes(d.desc);
                boolean shellReceiver = captured.length > 0 && captured[0].getSort() == Type.OBJECT && datagen.contains(captured[0].getInternalName());
                // an unbound reference (RegistrateBlockLootTables::dropSelf, the receiver is the interface's first parameter) to a shell, or a reference whose
                // method a vanilla data generation class declares (1.19.2's BlockLoot, gone in 1.19.3): only data generation calls either
                Type[] params = instantiated.getArgumentTypes();
                boolean unboundShell = captured.length == 0 && params.length > 0 && params[0].getSort() == Type.OBJECT && datagen.contains(params[0].getInternalName());
                boolean vanillaDatagen = datagenPrefix(impl.getOwner());
                if (!datagen.contains(impl.getOwner()) && !shellReceiver && !unboundShell && !vanillaDatagen) continue;
                StringBuilder desc = new StringBuilder("(");
                for (Type t : Type.getArgumentTypes(d.desc)) desc.append(t.getDescriptor());
                for (Type t : instantiated.getArgumentTypes()) desc.append(t.getDescriptor());
                Type ret = instantiated.getReturnType();
                desc.append(')').append(ret.getDescriptor());
                // a constructor reference's implementation is named <init>, which no other method may be called (ClassFormatError)
                String implName = tag == Opcodes.H_NEWINVOKESPECIAL ? "new" : impl.getName();
                MethodNode stub = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "mcc$datagen$" + (added.size()) + "$" + implName,
                        desc.toString(), null, null);
                switch (ret.getSort()) {
                    case Type.VOID -> stub.instructions.add(new InsnNode(Opcodes.RETURN));
                    case Type.LONG -> { stub.instructions.add(new InsnNode(Opcodes.LCONST_0)); stub.instructions.add(new InsnNode(Opcodes.LRETURN)); }
                    case Type.FLOAT -> { stub.instructions.add(new InsnNode(Opcodes.FCONST_0)); stub.instructions.add(new InsnNode(Opcodes.FRETURN)); }
                    case Type.DOUBLE -> { stub.instructions.add(new InsnNode(Opcodes.DCONST_0)); stub.instructions.add(new InsnNode(Opcodes.DRETURN)); }
                    case Type.OBJECT, Type.ARRAY -> { stub.instructions.add(new InsnNode(Opcodes.ACONST_NULL)); stub.instructions.add(new InsnNode(Opcodes.ARETURN)); }
                    default -> { stub.instructions.add(new InsnNode(Opcodes.ICONST_0)); stub.instructions.add(new InsnNode(Opcodes.IRETURN)); }
                }
                stub.maxStack = 2;
                stub.maxLocals = Type.getArgumentsAndReturnSizes(stub.desc) >> 2;
                added.add(stub);
                d.bsmArgs[1] = new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, n.name, stub.name, stub.desc, (n.access & Opcodes.ACC_INTERFACE) != 0);
                count++;
            }
        }
        n.methods.addAll(added);
        return count;
    }

    private static void throwing(MethodNode m) {
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, "java/lang/UnsupportedOperationException"));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new LdcInsnNode("data generation is not available in a running game"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "(Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(Opcodes.ATHROW));
        m.maxStack = 3;
    }

    /** The class and every super class and interface of it the jar shows (the types an instance of it has). */
    private static Set<String> selfTypes(ClassNode n, Map<String, ClassNode> byName) {
        Set<String> out = new HashSet<>();
        java.util.ArrayDeque<String> todo = new java.util.ArrayDeque<>(List.of(n.name));
        while (!todo.isEmpty()) {
            String c = todo.pop();
            if (c == null || !out.add(c)) continue;
            ClassNode cn = byName.get(c);
            if (cn == null) continue;
            todo.push(cn.superName);
            if (cn.interfaces != null) for (String i : cn.interfaces) todo.push(i);
        }
        out.add("java/lang/Object");
        return out;
    }

    /**
     * A method of a normal class that is only reachable from data generation returns the default value. An instance method that returns a type its own
     * object has returns {@code this}: a fluent builder step that only records a datagen callback (Registrate's {@code lang(...)} and {@code setData}, which
     * {@code defaultLang()} chains into {@code .defaultSource()}) must keep the chain going; null broke every Registrate fluid in a running game.
     */
    private static boolean emptyIfDatagen(MethodNode m, Set<String> jar, Set<String> datagenClasses, Set<String> selfTypes) {
        if (m.instructions == null || m.instructions.size() == 0 || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) return false;
        if (m.name.equals("<init>") || m.name.equals("<clinit>")) return false;
        boolean datagen = descriptorUsesDatagen(m.desc);
        for (Type t : Type.getArgumentTypes(m.desc)) {
            if (t.getSort() == Type.OBJECT && t.getInternalName().equals("net/neoforged/neoforge/data/event/GatherDataEvent")) datagen = true;
        }
        if (!datagen) datagen = usesDatagenOnly(m, jar, datagenClasses);
        if (!datagen) return false;
        m.signature = null;
        m.instructions.clear();
        m.tryCatchBlocks = new ArrayList<>();
        m.localVariables = null;
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        Type ret = Type.getReturnType(m.desc);
        switch (ret.getSort()) {
            case Type.VOID -> m.instructions.add(new InsnNode(Opcodes.RETURN));
            case Type.LONG -> {
                m.instructions.add(new InsnNode(Opcodes.LCONST_0));
                m.instructions.add(new InsnNode(Opcodes.LRETURN));
            }
            case Type.FLOAT -> {
                m.instructions.add(new InsnNode(Opcodes.FCONST_0));
                m.instructions.add(new InsnNode(Opcodes.FRETURN));
            }
            case Type.DOUBLE -> {
                m.instructions.add(new InsnNode(Opcodes.DCONST_0));
                m.instructions.add(new InsnNode(Opcodes.DRETURN));
            }
            case Type.OBJECT, Type.ARRAY -> {
                boolean fluent = ret.getSort() == Type.OBJECT && (m.access & Opcodes.ACC_STATIC) == 0 && selfTypes.contains(ret.getInternalName());
                m.instructions.add(fluent ? new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0) : new InsnNode(Opcodes.ACONST_NULL));
                m.instructions.add(new InsnNode(Opcodes.ARETURN));
            }
            default -> {
                m.instructions.add(new InsnNode(Opcodes.ICONST_0));
                m.instructions.add(new InsnNode(Opcodes.IRETURN));
            }
        }
        m.maxStack = 2;
        return true;
    }

    private static boolean descriptorUsesDatagen(String desc) {
        for (Type t : Type.getArgumentTypes(desc)) if (datagenType(t)) return true;
        return datagenType(Type.getReturnType(desc));
    }

    /** The jar being processed and the classes judged datagen in it: a jar class in a descriptor counts by that verdict, not by its name (AE2's EntropyRecipeBuilder returns itself). */
    private record JarView(Set<String> jar, Set<String> datagen) {}

    private static final ThreadLocal<JarView> VIEW = new ThreadLocal<>();

    private static boolean datagenType(Type t) {
        if (t.getSort() == Type.ARRAY) t = t.getElementType();
        if (t.getSort() != Type.OBJECT) return false;
        JarView v = VIEW.get();
        if (v != null && v.jar.contains(t.getInternalName())) return v.datagen.contains(t.getInternalName());
        return datagenName(t.getInternalName());
    }

    private static final java.util.regex.Pattern DATAGEN_ROLE = java.util.regex.Pattern.compile("(?i).*(Provider|Builder|Generator|Datagen|Recipe|Loot|Advancement|Language|Model|State|Output).*");

    private static boolean usesDatagenOnly(MethodNode m, Set<String> jar, Set<String> datagenClasses) {
        for (AbstractInsnNode in : m.instructions) {
            // Runtime initialization may query this mode before doing optional datagen bookkeeping.
            if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                    && DATAGEN_LOADER.equals(call.owner) && "isRunningDataGen".equals(call.name) && "()Z".equals(call.desc)) continue;
            String owner = null;
            if (in instanceof MethodInsnNode mi) owner = mi.owner;
            else if (in instanceof FieldInsnNode fi) owner = fi.owner;
            else if (in instanceof TypeInsnNode ti) owner = ti.desc;
            else if (in instanceof MultiANewArrayInsnNode) continue;
            // a static member of the jar's own class in a package called datagen is a plain utility the shell keeps (a mod's tag-key factory used at run time)
            // a static constant of a provider class of the jar (Ars Nouveau BlockTagProvider.FLOURISHING_LOGS): the shell keeps its static fields
            if (in instanceof FieldInsnNode sf && sf.getOpcode() == Opcodes.GETSTATIC && jar.contains(sf.owner) && !datagenType(Type.getType(sf.desc))) continue;
            if (owner != null && jar.contains(owner) && !datagenRole(owner) && (in.getOpcode() == Opcodes.INVOKESTATIC || in.getOpcode() == Opcodes.GETSTATIC)) continue;
            // a class of the jar is judged by the verdict on the class (not by its name): AE2's EntropyRecipeBuilder is also what its recipe serializer reads JSON with
            if (owner != null && jar.contains(owner)) {
                if (datagenClasses.contains(owner)) return true;
                continue;
            }
            if (owner != null && datagenName(owner)) return true;
        }
        return false;
    }
}
