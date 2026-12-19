package org.kylepitcock.legacyconnector.compat.kubejs;

import java.util.ArrayList;
import java.util.List;

/** A liquid stack ({@code <liquid:water> * 1000}, {@code ILiquidStack}). Only {@code mods.*} handlers take liquids. */
record ZLiquid(String name, int amount) implements ZenObject {
    @Override
    public String typeName() {
        return "ILiquidStack";
    }

    @Override
    public Object zget(Z z, String member) {
        return switch (member) {
            case "name", "displayName", "commandString" -> member.equals("commandString") ? toString() : name;
            case "amount" -> amount;
            case "definition" -> new ZLiquid(name, 1);
            case "temperature" -> 300;
            case "density", "viscosity" -> 1000;
            case "luminosity" -> 0;
            case "gaseous", "isGaseous" -> false;
            case "items" -> new ArrayList<>();
            case "liquids" -> new ArrayList<>(List.of(this));
            default -> Z.NONE;
        };
    }

    @Override
    public Object zcall(Z z, String member, List<Object> args) {
        return switch (member) {
            case "withAmount", "amount" -> new ZLiquid(name, args.isEmpty() ? 1 : Z.toInt(args.get(0)));
            case "matches", "contains" -> !args.isEmpty() && args.get(0) instanceof ZLiquid l && l.name.equalsIgnoreCase(name);
            case "or" -> ZOr.of(this, args.isEmpty() ? null : args.get(0));
            case "marked", "reuse", "noReturn" -> this;
            default -> Z.NONE;
        };
    }

    @Override
    public Object zop(Z z, String op, Object other) {
        return switch (op) {
            case "*" -> Z.isNumber(other) ? new ZLiquid(name, Z.toInt(other)) : Z.NONE;
            case "|" -> ZOr.of(this, other);
            case "in", "has" -> other instanceof ZLiquid l && l.name.equalsIgnoreCase(name);
            default -> Z.NONE;
        };
    }

    @Override
    public String toString() {
        return "<liquid:" + name + ">" + (amount != 1 ? " * " + amount : "");
    }
}
