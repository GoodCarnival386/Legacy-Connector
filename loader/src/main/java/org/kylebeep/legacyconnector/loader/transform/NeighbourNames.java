package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.NeighbourMappings;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.kylebeep.legacyconnector.loader.synth.LegacyFields;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Jars built for a Minecraft release next to a supported one (1.4 to 1.4.6 are read as 1.4.7, 1.5 and 1.5.1 as 1.5.2, 1.6.1 to 1.6.3 as 1.6.4): the API is nearly the same, the
 * obfuscation is not, so letters mean other members. Such a jar is renamed from its own obfuscation to the supported release's ({@link NeighbourMappings}) and is an
 * ordinary jar of that release from there on. Which release it is: the folder {@code mods/<release>/} says it ({@link #ofFolder}), else a declared version that names one release
 * and fits the letters, else the letters alone ({@link #pick}); the supported release when nothing decides.
 * <p>Limits: the hierarchy is the jar's own (a class that extends a game class through a class of another jar keeps its own letters), and coremods see the jar's bytes unrenamed.
 */
public final class NeighbourNames {
    /** Supported release to its neighbours, nearest first. */
    private static final Map<String, List<String>> NEIGHBOURS = Map.of("1.4.7", List.of("1.4.6", "1.4.5", "1.4.4", "1.4.3", "1.4.2", "1.4.1", "1.4"), "1.5.2", List.of("1.5.1", "1.5"),
            "1.6.4", List.of("1.6.3", "1.6.2", "1.6.1"));
    /** Every neighbour: the folders under {@code mods/} for them. */
    public static final List<String> FOLDERS = NEIGHBOURS.values().stream().flatMap(List::stream).sorted().toList();
    /** Read while the jars are inspected and translated, not needed afterwards. */
    private static final Map<String, java.lang.ref.SoftReference<NeighbourNames>> TABLES = new HashMap<>();

    private final String id;
    private final NotchNames base;
    private final LegacyVersion version;
    private final Map<String, String> classes = new HashMap<>(), back = new HashMap<>(), members = new HashMap<>();

    private NeighbourNames(String id, String baseId) {
        this.id = id;
        this.base = NotchNames.get(baseId);
        this.version = java.util.Arrays.stream(LegacyVersion.values()).filter(v -> v.id().equals(baseId)).findFirst().orElseThrow();
    }

    /** The table of a neighbour, or null when this build carries none. */
    static synchronized NeighbourNames get(String neighbour, String baseId) {
        var held = TABLES.get(neighbour);
        NeighbourNames known = held == null ? null : held.get();
        if (known != null) return known;
        try (InputStream in = NeighbourNames.class.getClassLoader().getResourceAsStream(NeighbourMappings.resource(neighbour))) {
            if (in == null) return null;
            NeighbourNames n = parse(neighbour, baseId, new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            TABLES.put(neighbour, new java.lang.ref.SoftReference<>(n));
            return n;
        } catch (IOException e) {
            throw new IllegalStateException("Corrupt " + NeighbourMappings.resource(neighbour), e);
        }
    }

    /** Whether this build has the names of {@code release}. */
    public static boolean available(String release) {
        String base = baseOf(release);
        return base != null && get(release, base) != null;
    }

    static NeighbourNames parse(String neighbour, String baseId, BufferedReader in) throws IOException {
        NeighbourNames n = new NeighbourNames(neighbour, baseId);
        for (String line = in.readLine(); line != null; line = in.readLine()) {
            String[] p = line.split("\t");
            switch (p[0]) {
                case "C" -> {
                    n.classes.put(p[1], p[2]);
                    n.back.put(p[2], p[1]);
                }
                case "F" -> n.members.put(p[1] + "." + p[2], p[3]);
                case "M" -> n.members.put(p[1] + "." + p[2] + p[3], p[4]);
                default -> { }
            }
        }
        return n;
    }

    /** The supported release a neighbour is read as, or null when {@code release} is none. */
    public static String baseOf(String release) {
        for (var e : NEIGHBOURS.entrySet()) if (e.getValue().contains(release)) return e.getKey();
        return null;
    }

    /**
     * The neighbour {@code mods/<folder>/} stands for, or null when it is no such folder or the jar's letters are plainly another release's (nearly all of them resolve there and
     * clearly fewer in the folder's). A jar without obfuscated names, or a build without the table, goes by the folder.
     */
    public static String ofFolder(ZipFile zip, String folder) {
        String base = baseOf(folder);
        if (base == null) return null;
        NeighbourNames own = get(folder, base);
        if (own == null) return folder;
        Map<String, String[]> supers = new HashMap<>();
        Set<String[]> refs = references(zip, supers);
        double here = own.share(refs, supers);
        if (here < 0) return folder;
        for (String line : NEIGHBOURS.keySet()) if (plainlyElsewhere(here, lineShare(line, refs, supers))) return null;
        return folder;
    }

    /**
     * The line ({@code 1.4.7}, {@code 1.5.2}, {@code 1.6.4}) a version folder stands for, its supported release's or a neighbour's, or null when it is none or the jar's letters are plainly
     * another line's. Which release of the line the jar is, is then a matter of {@link #ofFolder} and {@link #pick}.
     */
    public static String lineOfFolder(ZipFile zip, String folder) {
        String line = NEIGHBOURS.containsKey(folder) ? folder : baseOf(folder);
        if (line == null) return null;
        Map<String, String[]> supers = new HashMap<>();
        Set<String[]> refs = references(zip, supers);
        double here = lineShare(line, refs, supers);
        if (here < 0) return line;
        for (String other : NEIGHBOURS.keySet()) if (!other.equals(line) && plainlyElsewhere(here, lineShare(other, refs, supers))) return null;
        return line;
    }

    /** The highest share of the references a release of the line resolves, or -1 when they are too few. */
    private static double lineShare(String line, Set<String[]> refs, Map<String, String[]> supers) {
        double best = baseShare(NotchNames.get(line), refs, supers);
        if (best < 0 || best >= FULL_SHARE) return best;
        for (String neighbour : NEIGHBOURS.get(line)) {
            NeighbourNames n = get(neighbour, line);
            if (n != null) best = Math.max(best, n.share(refs, supers));
        }
        return best;
    }

    /** Whether a share says that the jar is not in its folder's names but in others: these explain (nearly) all of it, and the folder's clearly less. */
    public static boolean plainlyElsewhere(double here, double there) {
        return there >= FULL_SHARE && there > here + CLEAR_LEAD;
    }

    /** The highest share of the jar's references a neighbour of {@code baseId} resolves, or -1 (too few references, or no tables in this build). */
    public static double bestShare(ZipFile zip, String baseId) {
        Map<String, String[]> supers = new HashMap<>();
        Set<String[]> refs = references(zip, supers);
        double best = -1;
        for (String neighbour : NEIGHBOURS.getOrDefault(baseId, List.of())) {
            NeighbourNames n = get(neighbour, baseId);
            if (n != null) best = Math.max(best, n.share(refs, supers));
        }
        return best;
    }

    /** A version of one of the three lines in a declaration; "1.4" alone usually means the whole line and is left out. */
    private static final java.util.regex.Pattern RELEASE = java.util.regex.Pattern.compile("(?<![0-9.])1\\.[456]\\.[0-9](?![0-9])");

    /** The one release the declarations name ({@code "[1.6.2]"}), or null when they name none or several. */
    static String declared(java.util.Collection<String> declarations) {
        Set<String> named = new HashSet<>();
        for (String d : declarations) {
            var m = RELEASE.matcher(d);
            while (m.find()) named.add(m.group());
        }
        return named.size() == 1 ? named.iterator().next() : null;
    }

    /**
     * The neighbour whose names the jar is written in, or null for the supported release (also when the build has no table).
     * @param declarations what the jar says about its Minecraft version: decides between releases that explain the letters equally well, and for jars with few references
     */
    public static String pick(ZipFile zip, String baseId, java.util.Collection<String> declarations) {
        List<String> neighbours = NEIGHBOURS.getOrDefault(baseId, List.of());
        if (neighbours.isEmpty()) return null;
        Map<String, String[]> supers = new HashMap<>();
        Set<String[]> refs = references(zip, supers);
        return pick(neighbours.stream().map(n -> get(n, baseId)).filter(java.util.Objects::nonNull).iterator(), refs, supers, declared(declarations));
    }

    static String pick(java.util.Iterator<NeighbourNames> tables, Set<String[]> refs, Map<String, String[]> supers, String declared) {
        String best = null;
        int most = 0;
        while (tables.hasNext()) {
            NeighbourNames n = tables.next();
            Score s = n.score(refs, supers);
            // a declaration needs only that the letters fit no worse; it says nothing when they are the same in both
            if (n.id.equals(declared) && s.gained() > 0 && s.gained() >= s.lost() && s.share() >= MIN_SHARE) return n.id;
            if (s.better() && s.resolved() > most && !n.contradicts(supers)) {
                best = n.id;
                most = s.resolved();
            }
        }
        return best;
    }

    private static final double FULL_SHARE = 0.9;

    /**
     * Whether the jar cannot be of the line of {@code baseId}: under the names of each of its releases a class of the jar implements a game class that is none, or extends an
     * interface (a 1.5.1 vehicle's {@code implements} names 1.4.7's {@code Entity$EnumEntitySize}). Says something about jars with too few references to count, too.
     */
    public static boolean ruledOut(ZipFile zip, String baseId) {
        Map<String, String[]> supers = new HashMap<>();
        references(zip, supers);
        NotchNames base = NotchNames.get(baseId);
        if (!contradicts(supers, base, java.util.function.UnaryOperator.identity())) return false;
        for (String neighbour : NEIGHBOURS.getOrDefault(baseId, List.of())) {
            NeighbourNames n = get(neighbour, baseId);
            if (n != null && !n.contradicts(supers)) return false;
        }
        return true;
    }

    private boolean contradicts(Map<String, String[]> supers) {
        return contradicts(supers, base, classes::get);
    }

    private static boolean contradicts(Map<String, String[]> supers, NotchNames base, java.util.function.UnaryOperator<String> toBase) {
        for (String[] up : supers.values()) {
            for (int i = 0; i < up.length; i++) { // the superclass, then the interfaces
                if (up[i].indexOf('/') >= 0 || supers.containsKey(up[i])) continue;
                String cls = toBase.apply(up[i]);
                Boolean isInterface = cls == null ? null : base.isInterface(cls);
                if (isInterface != null && isInterface != i > 0) return true;
            }
        }
        return false;
    }

    /** Share of the references to obfuscated classes the jar does not hold that resolve here; -1 when there are too few to say. */
    double share(Set<String[]> refs, Map<String, String[]> supers) {
        int all = 0, hits = 0;
        for (String[] r : refs) {
            if (!foreign(r, supers)) continue;
            all++;
            String to = find(r[0], r[1], r[2].startsWith("(") ? r[2] : "", supers);
            // a member the supported release no longer has still is this release's
            if (to != null) hits++;
        }
        return all < MIN_REFS ? -1 : (double) hits / all;
    }

    private static double baseShare(NotchNames base, Set<String[]> refs, Map<String, String[]> supers) {
        int all = 0, hits = 0;
        for (String[] r : refs) {
            if (!foreign(r, supers)) continue;
            all++;
            if ((r[2].startsWith("(") ? base.method(r[0], r[1], r[2], supers) : base.field(r[0], r[1], supers)) != null) hits++;
        }
        return all < MIN_REFS ? -1 : (double) hits / all;
    }

    private static boolean foreign(String[] ref, Map<String, String[]> supers) {
        return ref[0].indexOf('/') < 0 && !supers.containsKey(ref[0]) && !ref[1].startsWith("<");
    }

    /** Share of the references to the game's classes that must resolve in the neighbour: a jar of a third release matches a few by chance. */
    private static final double MIN_SHARE = 0.6;
    /** Fewer references to game classes say nothing (as in Mc125Jars): 10 of a 1.2.5 recipe mod fit 1.4.5 by chance. */
    private static final int MIN_REFS = 15;
    private static final double CLEAR_LEAD = 0.15;

    /**
     * How a jar's references resolve: {@code gained} only in the neighbour, {@code lost} only in the supported release; {@code resolved} of the {@code game} references to game
     * classes resolve in the neighbour, {@code before} of them in the supported release. {@code otherKind} lists the fields the supported release has under that letter with a type the reference can never link to.
     */
    record Score(int gained, int lost, int game, int resolved, int before, List<String> otherKind) {
        double share() {
            return game == 0 ? 0 : (double) resolved / game;
        }

        boolean better() {
            if (gained == 0 || game < MIN_REFS || resolved < MIN_SHARE * game) return false;
            // a release further away has members the supported one dropped, whose letters mean something else there: they count as lost, and do not matter beside a clear lead
            return lost == 0 || resolved - before >= CLEAR_LEAD * game;
        }
    }

    /** {@link Score#better}. */
    boolean better(Set<String[]> refs, Map<String, String[]> supers) {
        return score(refs, supers).better();
    }

    Score score(Set<String[]> refs, Map<String, String[]> supers) {
        int gained = 0, lost = 0, game = 0, resolved = 0, before = 0;
        List<String> otherKind = new ArrayList<>();
        for (String[] r : refs) {
            boolean method = r[2].startsWith("(");
            String here = method ? base.method(r[0], r[1], r[2], supers) : base.field(r[0], r[1], supers);
            String to = find(r[0], r[1], method ? r[2] : "", supers);
            boolean there = to != null && !unjoined(to);
            if (here != null && !there) {
                String kind = method ? null : otherKind(here, r[2], supers);
                if (kind == null) lost++;
                else otherKind.add(r[0] + "." + r[1] + ": " + kind);
            }
            if (there && here == null) gained++;
            if (supers.containsKey(r[0]) || r[0].indexOf('/') >= 0 && !classes.containsKey(r[0])) continue; // the mod's own and the API's classes
            game++;
            if (there) resolved++;
            if (here != null) before++;
        }
        otherKind.sort(null);
        return new Score(gained, lost, game, resolved, before, otherKind);
    }

    /**
     * Both types, when the field the supported release has under a reference's letter can never be the one it means: a primitive against an object or array, or two unrelated game
     * classes (a 1.4.5 jar reads the dropped item's ItemStack {@code a}; in 1.4.7 that letter is its age, an int). Null when they are the same or related, or a type is not known.
     */
    private String otherKind(String srg, String desc, Map<String, String[]> supers) {
        LegacyFields.Field f = LegacyFields.bySrg(version, srg);
        if (f == null) return null;
        boolean primitive = desc.length() == 1;
        if (primitive != (f.desc().length() == 1)) return "the jar wants " + readable(desc, supers) + ", " + version.id() + " has " + f.desc() + " " + f.name();
        if (primitive || !desc.startsWith("L") || !f.desc().startsWith("L")) return null;
        String have = base.notchClass(type(f.desc()));
        // the letters of the reference's type, read in the supported release (where it would have to link) and in the neighbour (what the jar means)
        String asRead = type(desc), meant = classes.get(asRead);
        if (have == null || meant == null || base.supertypes(have) == null || supers.containsKey(asRead)) return null;
        if (base.supertypes(asRead) != null && related(asRead, have)) return null;
        if (base.supertypes(meant) == null || related(meant, have)) return null;
        return "the jar wants " + readable(desc, supers) + ", " + version.id() + " has " + f.desc() + " " + f.name();
    }

    private static String type(String desc) {
        return desc.substring(1, desc.length() - 1);
    }

    private String readable(String desc, Map<String, String[]> supers) {
        if (!desc.endsWith(";")) return desc;
        int l = desc.indexOf('L');
        String cls = desc.substring(l + 1, desc.length() - 1), in = supers.containsKey(cls) ? null : classes.get(cls), mcp = in == null ? null : base.mcpClass(in);
        return mcp == null ? desc : desc.substring(0, l + 1) + mcp + ";";
    }

    private boolean related(String a, String b) {
        return isA(a, b, 0) || isA(b, a, 0);
    }

    /** Whether game class {@code a} is {@code b} or below it; yes too when a supertype outside the table (not the JDK's) leaves it open. */
    private boolean isA(String a, String b, int depth) {
        if (a.equals(b)) return true;
        String[] up = base.supertypes(a);
        if (up == null) return !a.startsWith("java/"); // not known: cannot be ruled out
        if (depth > 24) return true;
        for (String s : up) if (s != null && isA(s, b, depth + 1)) return true;
        return false;
    }

    /** {owner, name, descriptor} of the jar's references to members with an obfuscated name; {@code supers} gets the jar's hierarchy. */
    static Set<String[]> references(ZipFile zip, Map<String, String[]> supers) {
        Map<String, String[]> refs = new HashMap<>();
        for (var en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class")) continue;
            try (InputStream in = zip.getInputStream(e)) {
                read(new ClassReader(in), supers, refs);
            } catch (IOException | RuntimeException ex) {
                // reported when the jar is translated
            }
        }
        return new HashSet<>(refs.values());
    }

    private static void read(ClassReader r, Map<String, String[]> supers, Map<String, String[]> refs) {
        supers.put(r.getClassName(), supersOf(r));
        r.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
                        add(owner, n, d);
                    }

                    @Override
                    public void visitFieldInsn(int op, String owner, String n, String d) {
                        add(owner, n, d);
                    }

                    private void add(String owner, String n, String d) {
                        if (n.length() <= 3 && !owner.startsWith("[")) refs.put(owner + "." + n + d, new String[] {owner, n, d});
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    }

    private static String[] supersOf(ClassReader r) {
        List<String> all = new ArrayList<>();
        if (r.getSuperName() != null) all.add(r.getSuperName());
        all.addAll(List.of(r.getInterfaces()));
        return all.toArray(String[]::new);
    }

    private static boolean unjoined(String name) {
        return name.startsWith("func_") || name.startsWith("field_");
    }

    /** The supported release's name of a member ({@code desc} empty for a field) seen from {@code owner}, over the jar's classes and then the game's hierarchy; null when it is no game member. */
    private String find(String owner, String name, String desc, Map<String, String[]> supers) {
        List<String> queue = new ArrayList<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < queue.size() && i < 64; i++) {
            String cls = queue.get(i); // a name of the neighbour, or "=" and a name of the supported release for a class only that one has
            if (!seen.add(cls)) continue;
            String[] mine = supers.get(cls);
            if (mine != null) {
                // a game class the jar replaces (a base class edit): what it declares are the game's members
                if (replaces(cls, mine)) {
                    String hit = members.get(cls + "." + name + desc);
                    if (hit != null) return hit;
                }
                queue.addAll(List.of(mine));
                continue;
            }
            boolean onlyBase = cls.startsWith("=");
            if (!onlyBase) {
                String hit = members.get(cls + "." + name + desc);
                if (hit != null) return hit;
            }
            String inBase = onlyBase ? cls.substring(1) : classes.get(cls);
            String[] up = inBase != null ? base.supertypes(inBase) : base.apiSupertypes(cls);
            if (up == null) continue;
            for (String s : up) if (s != null) queue.add(back.containsKey(s) ? back.get(s) : "=" + s);
        }
        return null;
    }

    /** The class of the jar, {@code owner} or one it extends, that declares the field itself; null when the field can only be the game's. */
    private static String declarer(String owner, String field, Map<String, String[]> supers, Map<String, Set<String>> ownFields) {
        for (int i = 0; owner != null && supers.containsKey(owner) && i < 64; i++) {
            if (ownFields.getOrDefault(owner, Set.of()).contains(field)) return owner;
            String[] up = supers.get(owner);
            owner = up.length == 0 ? null : up[0];
        }
        return null;
    }

    /** Whether a class of the jar with these supertypes stands in for the game class of the same letters: it extends what that one does. */
    private boolean replaces(String cls, String[] mine) {
        String inBase = classes.get(cls);
        String[] up = inBase == null ? null : base.supertypes(inBase);
        return up != null && up.length > 0 && up[0] != null && mine.length > 0 && mine[0].equals(back.getOrDefault(up[0], up[0]));
    }

    /** Renames the classes of a jar in place; returns the report note. */
    public static String apply(String neighbour, String baseId, Map<String, byte[]> jar) {
        NeighbourNames n = get(neighbour, baseId);
        if (n == null) throw new IllegalStateException("this build has no Minecraft " + neighbour + " name table");
        return n.rename(jar, baseId);
    }

    String rename(Map<String, byte[]> jar, String baseId) {
        Map<String, String[]> supers = new HashMap<>(), refs = new HashMap<>();
        for (byte[] b : jar.values()) read(new ClassReader(b), supers, refs);
        // a field a class of the jar declares hides the game's of the same letters: it keeps its name, and so do the reads of it
        Map<String, Set<String>> ownFields = new HashMap<>();
        for (byte[] b : jar.values()) {
            ClassReader r = new ClassReader(b);
            String[] mine = supers.get(r.getClassName());
            if (replaces(r.getClassName(), mine)) continue;
            Set<String> fields = new HashSet<>();
            r.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public org.objectweb.asm.FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                    fields.add(name);
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            ownFields.put(r.getClassName(), fields);
        }
        List<String> otherKind = score(new HashSet<>(refs.values()), supers).otherKind();
        Remapper names = new Remapper() {
            @Override
            public String map(String cls) {
                return supers.containsKey(cls) ? cls : classes.getOrDefault(cls, cls);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String to = name.startsWith("<") ? null : find(owner, name, desc, supers);
                return to == null ? name : to;
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String to = declarer(owner, name, supers, ownFields) != null ? null : find(owner, name, "", supers);
                return to == null ? name : to;
            }
        };
        jar.replaceAll((name, bytes) -> {
            ClassWriter cw = new ClassWriter(0);
            new ClassReader(bytes).accept(new ClassRemapper(cw, names) {
                @Override
                protected MethodVisitor createMethodRemapper(MethodVisitor mv) {
                    return new org.objectweb.asm.commons.MethodRemapper(mv, remapper) {
                        @Override
                        public void visitFieldInsn(int op, String owner, String field, String desc) {
                            // the new letters of a game field may be those of a field the class declares itself: then it is read from the game's class
                            String to = remapper.mapFieldName(owner, field, desc), hiding = to.equals(field) ? null : declarer(owner, to, supers, ownFields);
                            if (hiding == null) super.visitFieldInsn(op, owner, field, desc);
                            else mv.visitFieldInsn(op, remapper.mapType(supers.get(hiding)[0]), to, remapper.mapDesc(desc));
                        }
                    };
                }
            }, 0);
            return cw.toByteArray();
        });
        return "Minecraft " + id + " names rewritten to " + baseId + "'s in " + jar.size() + " class(es)"
                + (otherKind.isEmpty() ? "" : "; under the letter of a field it reads, " + baseId + " has one it could never link to: " + String.join(", ", otherKind));
    }
}
