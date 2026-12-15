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
        if (nameMatches(owner)) return !runtimeTypeOfABuilder(owner);
        for (String p : DATAGEN_PREFIXES) if (owner.startsWith(p)) return true;
        return false;
    }

    /** The simple name of a class nested in a data generation class that is itself data generation code (a builder's result, an anonymous class). */
    private static final java.util.regex.Pattern NESTED_DATAGEN = java.util.regex.Pattern.compile("(?i)\\d+|.*(Result|Finished|Provider|Builder|Generator|Datagen|Output|Json).*");

    /**
     * A class of another jar nested in a class that is data generation by its name, whose own name says it is not (Create's
     * {@code ProcessingRecipeBuilder$ProcessingRecipeFactory} and {@code $ProcessingRecipeParams}: the factory and parameters Create's recipe serializers take at
     * run time, so an add-on's serializer constructor taking the factory is run-time code and must stay). A class in a datagen package is not one.
     */
    private static boolean runtimeTypeOfABuilder(String owner) {
        int d = owner.lastIndexOf('$');
        if (d < 0 || owner.toLowerCase(java.util.Locale.ROOT).matches(".*/datagens?/.*")) return false;
        return !NESTED_DATAGEN.matcher(owner.substring(d + 1)).matches();
    }

    /** Applies the pass to all classes of a jar. */
    static Stats apply(List<ClassNode> nodes) {
        return apply(nodes, s -> false);
    }

    /**
     * {@code peerSuper}: super classes of another mod jar a shell keeps (that jar's own pass made a shell of a provider base too, and it keeps its type, as
     * Registrate's {@code RegistrateBlockstateProvider implements RegistrateProvider}): a lambda that builds the provider still type-checks (GTCEu's
     * {@code GregTechDatagen}, run at run time, failed with LambdaConversionException when its {@code GTBlockstateProvider} shell extended Object).
     */
    static Stats apply(List<ClassNode> nodes, java.util.function.Predicate<String> peerSuper) {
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
                if (isDatagenClass(n, datagen, byName)) {
                    datagen.add(n.name);
                    changed = true;
                }
            }
        }
        VIEW.set(new JarView(byName.keySet(), datagen));
        try {
        for (ClassNode n : nodes) {
            if (datagen.contains(n.name)) {
                shell(n, byName.keySet(), datagen, peerSuper);
                stats.classes++;
            }
            for (MethodNode m : n.methods) if (emptyIfDatagen(n, m, byName, datagen)) stats.methods++;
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

    private static boolean isDatagenClass(ClassNode n, Set<String> known, Map<String, ClassNode> byName) {
        // by name alone only a class that has a super class to be a provider of (a plain builder or record is used at run time too: AE2's EntropyRecipeBuilder)
        if ((n.access & Opcodes.ACC_INTERFACE) == 0 && nameMatches(n.name)
                && !"java/lang/Object".equals(n.superName) && !"java/lang/Record".equals(n.superName)
                && !extendsLevelgen(n, byName) && !runtimeGameSuper(n.superName)) return true;
        if (datagenSuper(n.superName, known, byName)) return true;
        // a class that extends a runtime game class (a block entity, an entity...) is not a data generator because it implements an interface whose NAME looks like one
        // (Immersive Engineering's IEBlockInterfaces.BlockstateProvider, a block state interface of its block entities)
        boolean runtimeSuper = n.superName != null && (n.superName.startsWith("net/minecraft/") || n.superName.startsWith("net/minecraftforge/"))
                && !n.superName.startsWith("net/minecraft/data/") && !n.superName.contains("/data/") && !n.superName.contains("/datagen/");
        if (!runtimeSuper && n.interfaces != null) {
            for (String i : n.interfaces) {
                if (!datagenSuper(i, known, byName)) continue;
                // another jar's interface that is datagen only by its name (Titanium's IRecipeProvider, which run-time factories and blocks implement to
                // contribute their recipes) does not make a class with run-time methods of its own a data generator
                if (!byName.containsKey(i) && !known.contains(i) && !DATAGEN_CLASSES.contains(i) && !i.startsWith("net/minecraft/") && runtimeMethods(n) >= 2) continue;
                return true;
            }
        }
        int dollar = n.name.lastIndexOf('$');
        // a class nested in a provider is datagen too, unless it extends a run-time game or loader class: a loot modifier kept next to the provider that
        // generates its JSON is registered and run in the game
        if (dollar > 0 && known.contains(n.name.substring(0, dollar))) return !runtimeGameSuper(n.superName);
        return false;
    }

    /** Instance methods of the class whose descriptors name no data generation type, other than a provider's own {@code getName}/{@code run} and Object's. */
    private static int runtimeMethods(ClassNode n) {
        int count = 0;
        for (MethodNode m : n.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || m.name.startsWith("<")) continue;
            if (Set.of("getName", "run", "toString", "hashCode", "equals").contains(m.name) || descriptorUsesDatagen(m.desc)) continue;
            count++;
        }
        return count;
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
    private static boolean extendsLevelgen(ClassNode n, Map<String, ClassNode> byName) {
        String sup = n.superName;
        for (int depth = 0; sup != null && depth < 16; depth++) {
            if (sup.startsWith("net/minecraft/world/level/levelgen/")) return true;
            ClassNode next = byName.get(sup);
            if (next == null) return false;
            sup = next.superName;
        }
        return false;
    }

    private static boolean datagenSuper(String name, Set<String> known, Map<String, ClassNode> byName) {
        // a super class of the jar is decided by its own (earlier) verdict; only classes of other jars and of the game are judged by name
        if (name != null && byName.containsKey(name)) return known.contains(name);
        return name != null && (known.contains(name) || datagenName(name));
    }

    /** A provider class turns into a shell: nothing to link, nothing to run. */
    private static void shell(ClassNode n, Set<String> jar, Set<String> datagen, java.util.function.Predicate<String> peerSuper) {
        n.signature = null;
        // the jar's own shell interfaces stay (they have no instance methods left to implement): a type check against one still passes, as the
        // return-type check of a lambda that builds the provider (Registrate's ProviderType: RegistrateItemModelProvider is a RegistrateProvider)
        n.interfaces = n.interfaces == null ? new ArrayList<>() : new ArrayList<>(n.interfaces.stream().filter(datagen::contains).toList());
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
        if (n.superName != null && !jar.contains(n.superName) && !n.superName.equals("java/lang/Record") && !peerSuper.test(n.superName)) n.superName = "java/lang/Object";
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
     * the captured values and the interface's parameters and returning the default value. So does a constructor reference to a shell constructor that was
     * dropped.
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
                if (tag == Opcodes.H_NEWINVOKESPECIAL) {
                    // a constructor reference to a shell whose constructor took data generation types (Provider::new handed to a generator registry as a
                    // BiFunction of the data generator and the file helper): that constructor is gone, so the reference would fail to link where it is made
                    if (!datagen.contains(impl.getOwner()) || !descriptorUsesDatagen(impl.getDesc())) continue;
                } else {
                    // the method may be the shell's own or one it inherited from a library class (Registrate's SpecialBlockStateGen.generate): the bound receiver
                    // (the first captured value) is a shell either way, and no longer a subtype of the library class
                    Type[] captured = Type.getArgumentTypes(d.desc);
                    boolean shellReceiver = captured.length > 0 && captured[0].getSort() == Type.OBJECT && datagen.contains(captured[0].getInternalName());
                    if (!datagen.contains(impl.getOwner()) && !shellReceiver) continue;
                }
                StringBuilder desc = new StringBuilder("(");
                for (Type t : Type.getArgumentTypes(d.desc)) desc.append(t.getDescriptor());
                for (Type t : instantiated.getArgumentTypes()) desc.append(t.getDescriptor());
                Type ret = instantiated.getReturnType();
                desc.append(')').append(ret.getDescriptor());
                MethodNode stub = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "mcc$datagen$" + (added.size()) + "$" + impl.getName().replace("<init>", "new"),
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

    /**
     * A method of a normal class that is only reachable from data generation returns the default value, or the receiver when it is a builder step that
     * returns its own builder: Registrate's {@code FluidBuilder.defaultLang()} only queues a language entry for data generation (it names
     * {@code RegistrateLangProvider}), and {@code FluidBuilder.create} chains {@code .defaultLang().defaultSource()...} at run time; a null there failed every
     * fluid of Ender IO, Create Enchantment Industry and Create Crafts & Additions.
     */
    private static boolean emptyIfDatagen(ClassNode owner, MethodNode m, Map<String, ClassNode> byName, Set<String> datagenClasses) {
        Set<String> jar = byName.keySet();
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
                boolean self = (m.access & Opcodes.ACC_STATIC) == 0 && ret.getSort() == Type.OBJECT && isSelfOrSuper(owner, ret.getInternalName(), byName);
                m.instructions.add(self ? new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0) : new InsnNode(Opcodes.ACONST_NULL));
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

    /** Whether the class or one of its superclasses inside the jar is {@code type} (a builder step returning {@code this}). */
    private static boolean isSelfOrSuper(ClassNode owner, String type, Map<String, ClassNode> byName) {
        for (ClassNode c = owner; c != null; c = c.superName == null ? null : byName.get(c.superName)) {
            if (c.name.equals(type) || type.equals(c.superName)) return true;
        }
        return false;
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
