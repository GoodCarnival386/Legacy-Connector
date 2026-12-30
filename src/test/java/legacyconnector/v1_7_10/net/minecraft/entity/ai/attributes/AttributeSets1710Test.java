package legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The modifiers of an attribute are handed out as a {@link Set}, as 1.7.10 does: mods cast them. */
class AttributeSets1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theModifiersAreASet() {
        var instance = new ModifiableAttributeInstance(new ServersideAttributeMap(), new RangedAttribute("test.attribute", 1.0D, 0.0D, 10.0D));
        var modifier = new AttributeModifier(new UUID(1L, 2L), "test", 2.0D, 0);
        instance.applyModifier(modifier);
        assertEquals(Set.of(modifier), assertInstanceOf(Set.class, instance.func_111122_c()));
        assertEquals(Set.of(modifier), assertInstanceOf(Set.class, instance.func_111130_a(0)));
        assertEquals(Set.of(), assertInstanceOf(Set.class, instance.func_111130_a(1)));
    }
}
