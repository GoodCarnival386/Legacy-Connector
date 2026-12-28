package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions.IConditionSerializer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.junit.jupiter.api.Test;

/** A mod's own recipe condition (Moonlight's {@code flag}) is written with its type and members; it became an empty object, which no recipe loads with. */
class OwnConditionWritten1201Test {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lctest", "flag");

    public record Flag(String name) implements ICondition {
        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public boolean test(IContext context) {
            return true;
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CraftingHelper.conditionCodecOf(ID);
        }
    }

    private static void register() {
        CraftingHelper.register(new IConditionSerializer<Flag>() {
            @Override
            public void write(JsonObject json, Flag value) {
                json.addProperty("flag", value.name());
            }

            @Override
            public Flag read(JsonObject json) {
                return new Flag(json.get("flag").getAsString());
            }

            @Override
            public ResourceLocation getID() {
                return ID;
            }
        });
    }

    @Test
    void itIsWrittenByTheModsOwnSerializer() {
        register();
        JsonObject json = CraftingHelper.serialize(new Flag("sign_post"));
        assertEquals("lctest:flag", json.get("type").getAsString());
        assertEquals("sign_post", json.get("flag").getAsString());
        assertEquals(json, CraftingHelper.serialize(new ICondition[] {new Flag("sign_post")}).get(0));
    }

    /** The registry finds the name of a codec by the object itself. */
    @Test
    void itsCodecIsAlwaysTheSameObject() {
        register();
        assertSame(CraftingHelper.conditionCodecOf(ID), CraftingHelper.conditionCodecOf(ID));
    }
}
