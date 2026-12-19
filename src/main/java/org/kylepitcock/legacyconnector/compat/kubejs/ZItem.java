package org.kylepitcock.legacyconnector.compat.kubejs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * An item stack of a translated script ({@code <mod:name:meta>}, MineTweaker/CraftTweaker {@code IItemStack}): the name as the script's
 * version spells it, metadata (-1 for {@code *}), amount, data tag and the ingredient modifiers ({@code anyDamage}, {@code marked},
 * {@code reuse}, ...). Immutable: every modifier returns a copy. Recipes read name, metadata and amount, as the data path does
 * ({@code core/scripts/ScriptRecipeJson}); modifiers and tags are kept for {@code mods.*} handlers and counted where a recipe drops them.
 */
final class ZItem implements ZenObject {
    final String version;
    final String name;
    final int meta;
    final int amount;
    /** The data tag (a map), or null. */
    final Object tag;
    final String mark;
    /** Ingredient modifiers and transformers by name. */
    final Set<String> flags;

    ZItem(String version, String name, int meta, int amount, Object tag, String mark, Set<String> flags) {
        this.version = version;
        this.name = name;
        this.meta = meta;
        this.amount = amount;
        this.tag = tag;
        this.mark = mark;
        this.flags = flags;
    }

    static ZItem of(String version, String name, int meta) {
        return new ZItem(version, name, meta, 1, null, null, Set.of());
    }

    ZItem withAmount(int n) {
        return new ZItem(version, name, meta, n, tag, mark, flags);
    }

    ZItem withMeta(int m) {
        return new ZItem(version, name, m, amount, tag, mark, flags);
    }

    ZItem withTag(Object t) {
        return new ZItem(version, name, meta, amount, t, mark, flags);
    }

    ZItem withMark(String m) {
        return new ZItem(version, name, meta, amount, tag, m, flags);
    }

    ZItem withFlag(String flag) {
        Set<String> f = new TreeSet<>(flags);
        f.add(flag);
        return new ZItem(version, name, meta, amount, tag, mark, Set.copyOf(f));
    }

    /** The modern item id, or null when nothing has this name. */
    String modernId(Z z) {
        return z.host().modernItemId(version, name, meta);
    }

    /** True when {@code other} is this item (any metadata matches {@code *}). */
    boolean matches(Object other) {
        if (other instanceof ZItem o) {
            return name.equalsIgnoreCase(o.name) && (meta < 0 || o.meta < 0 || meta == o.meta);
        }
        return false;
    }

    @Override
    public String typeName() {
        return "IItemStack";
    }

    @Override
    public Object zget(Z z, String member) {
        switch (member) {
            case "amount", "count", "stackSize" -> {
                return amount;
            }
            case "damage", "metadata", "meta", "itemDamage" -> {
                return meta < 0 ? 32767 : meta; // anyDamage(): the wildcard damage, as the legacy stack held it
            }
            case "tag", "nbt" -> {
                return ZData.of(tag == null ? new LinkedHashMap<>() : tag);
            }
            case "hasTag" -> {
                return tag != null;
            }
            case "id", "registryName", "commandString" -> {
                if (member.equals("commandString")) return toString();
                return name;
            }
            case "definition" -> {
                return new Definition(this);
            }
            case "items", "itemArray" -> {
                return new ArrayList<>(List.of(this));
            }
            case "liquids", "enchantments", "enchantmentsMap" -> {
                return new ArrayList<>();
            }
            case "isEnchanted", "isBlock" -> {
                return false;
            }
            case "mark" -> {
                return mark;
            }
            case "ores" -> {
                Object ores = z.host().itemProperty(version, name, meta, "ores");
                List<Object> out = new ArrayList<>();
                if (ores instanceof List<?> l) for (Object o : l) out.add(new ZOre(String.valueOf(o), 1));
                return out;
            }
            case "displayName", "name", "maxStackSize", "maxDamage", "damageable", "isDamageable" -> {
                String prop = member.equals("isDamageable") ? "damageable" : member;
                Object v = z.host().itemProperty(version, name, meta, prop);
                if (v == null) {
                    return switch (prop) {
                        case "displayName", "name" -> name;
                        case "maxStackSize" -> 64;
                        case "maxDamage" -> 0;
                        default -> false;
                    };
                }
                return v;
            }
            case "anyDamage", "anyAmount", "noReturn", "reuse", "onlyDamaged", "giveBack", "transformDamage", "anyMeta", "withEmptyTag",
                 "noNBT", "onlyWithTag" -> {
                return zcall(z, member, List.of());
            }
            default -> {
                return Z.NONE;
            }
        }
    }

    @Override
    public Object zcall(Z z, String member, List<Object> args) {
        Object a0 = args.isEmpty() ? null : args.get(0);
        switch (member) {
            case "withTag", "withNbt", "updateTag", "onlyWithTag", "withEmptyTag" -> {
                Object data = a0 == null ? new LinkedHashMap<>() : ZData.unwrap(a0);
                if (member.equals("updateTag") && tag instanceof Map<?, ?> old && data instanceof Map<?, ?> add) {
                    Map<Object, Object> merged = new LinkedHashMap<>(old);
                    merged.putAll(add);
                    data = merged;
                }
                ZItem t = withTag(data);
                return member.equals("onlyWithTag") ? t.withFlag("onlyWithTag") : t;
            }
            case "removeTag", "noNBT", "noNbt", "whenNoNbt" -> {
                return withTag(null);
            }
            case "withAmount", "amount" -> {
                return withAmount(Z.toInt(a0));
            }
            case "withDamage" -> {
                return withMeta(Z.toInt(a0));
            }
            case "anyDamage", "anyMeta" -> {
                return withMeta(-1);
            }
            case "anyAmount" -> {
                return withFlag("anyAmount");
            }
            case "marked" -> {
                return withMark(a0 == null ? null : String.valueOf(a0));
            }
            case "reuse", "noReturn", "giveBack", "transformDamage", "transformReplace", "transformNew", "transform", "onlyDamaged",
                 "onlyDamageAtLeast", "onlyDamageAtMost", "only", "onlyStack", "condition", "copy" -> {
                return withFlag(member);
            }
            case "matches", "matchesExact", "contains" -> {
                return matches(a0);
            }
            case "or" -> {
                return ZOr.of(this, a0);
            }
            case "weight", "weighted" -> {
                return new Weighted(this, (float) Z.toDouble(a0));
            }
            case "addTooltip", "addShiftTooltip", "removeTooltip", "clearTooltip", "addAdvancedTooltip", "setDisplayName",
                 "withDisplayName", "withLore", "addLore" -> {
                z.changes().loss("IItemStack." + member + " (tooltips and names are client-side; not translated)");
                return null;
            }
            default -> {
                return Z.NONE;
            }
        }
    }

    @Override
    public Object zop(Z z, String op, Object other) {
        switch (op) {
            case "*" -> {
                return Z.isNumber(other) ? withAmount(Z.toInt(other)) : Z.NONE;
            }
            case "|" -> {
                return ZOr.of(this, other);
            }
            case "%" -> {
                return Z.isNumber(other) ? new Weighted(this, (float) (Z.toDouble(other) / 100.0)) : Z.NONE;
            }
            case "in", "has" -> {
                return matches(other);
            }
            default -> {
                return Z.NONE;
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ZItem i && name.equalsIgnoreCase(i.name) && meta == i.meta && amount == i.amount && Objects.equals(tag, i.tag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase(java.util.Locale.ROOT), meta, amount);
    }

    @Override
    public String toString() {
        return "<" + name + (meta < 0 ? ":*" : meta > 0 ? ":" + meta : "") + ">" + (amount != 1 ? " * " + amount : "");
    }

    /** {@code item.definition}: the item without metadata, amount and tag. */
    record Definition(ZItem item) implements ZenObject {
        @Override
        public String typeName() {
            return "IItemDefinition";
        }

        @Override
        public Object zget(Z z, String member) {
            return switch (member) {
                case "id", "name" -> item.name;
                case "displayName" -> item.withMeta(0).zget(z, "displayName");
                case "ores" -> item.zget(z, "ores");
                case "subItems" -> new ArrayList<>(List.of(item.withMeta(0)));
                default -> Z.NONE;
            };
        }

        @Override
        public Object zcall(Z z, String member, List<Object> args) {
            if (member.equals("makeStack")) return ZItem.of(item.version, item.name, args.isEmpty() ? 0 : Z.toInt(args.get(0)));
            return Z.NONE;
        }

        @Override
        public Object zop(Z z, String op, Object other) {
            if (op.equals("*") && Z.isNumber(other)) return ZItem.of(item.version, item.name, Z.toInt(other));
            return Z.NONE;
        }
    }

    /** {@code item % 50}: an item with a drop chance (0..1). */
    record Weighted(ZItem item, float chance) implements ZenObject {
        @Override
        public String typeName() {
            return "WeightedItemStack";
        }

        @Override
        public Object zget(Z z, String member) {
            return switch (member) {
                case "stack" -> item;
                case "chance" -> chance;
                case "percent" -> chance * 100f;
                default -> Z.NONE;
            };
        }
    }
}
