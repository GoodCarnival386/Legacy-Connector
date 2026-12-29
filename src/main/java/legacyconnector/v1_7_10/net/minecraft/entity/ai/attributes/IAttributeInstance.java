package legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes;

import java.util.Collection;
import java.util.UUID;

public interface IAttributeInstance {
    IAttribute getAttribute();

    double getBaseValue();

    void setBaseValue(double value);

    /** Not in 1.7.10's interface, only in its {@code ModifiableAttributeInstance}: a mod's own instance has none and is read through its list. */
    default Collection<AttributeModifier> getModifiersByOperation(int operation) {
        Collection<AttributeModifier> out = new java.util.LinkedHashSet<>();
        for (AttributeModifier modifier : func_111122_c()) if (modifier.getOperation() == operation) out.add(modifier);
        return out;
    }

    /** {@code getModifiersByOperation} by its id. */
    default Collection<AttributeModifier> func_111130_a(int operation) {
        return getModifiersByOperation(operation);
    }

    Collection<AttributeModifier> func_111122_c();

    AttributeModifier getModifier(UUID id);

    void applyModifier(AttributeModifier modifier);

    void removeModifier(AttributeModifier modifier);

    void removeAllModifiers();

    double getAttributeValue();
}
