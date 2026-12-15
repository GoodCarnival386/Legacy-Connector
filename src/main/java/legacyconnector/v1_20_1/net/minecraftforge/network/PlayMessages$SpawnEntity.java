package legacyconnector.v1_20_1.net.minecraftforge.network;

import net.minecraft.world.entity.Entity;

/**
 * Forge 1.20.1's spawn message handed to {@code EntityType.Builder.setCustomClientFactory}. NeoForge 1.21.1 spawns entities with the vanilla packet and the
 * entity type's own factory, so the builder call is ignored ({@code ForgeApi1201}) and this class only has to exist for the mod's lambda to link.
 */
public class PlayMessages$SpawnEntity {
    private final Entity entity;

    public PlayMessages$SpawnEntity(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() {
        return entity;
    }

    public int getTypeId() {
        return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getId(entity.getType());
    }

    public int getEntityId() {
        return entity.getId();
    }

    public java.util.UUID getUuid() {
        return entity.getUUID();
    }

    public double getPosX() {
        return entity.getX();
    }

    public double getPosY() {
        return entity.getY();
    }

    public double getPosZ() {
        return entity.getZ();
    }

    public float getPitch() {
        return entity.getXRot();
    }

    public float getYaw() {
        return entity.getYRot();
    }

    public float getHeadYaw() {
        return entity.getYHeadRot();
    }

    public int getVelX() {
        return (int) (net.minecraft.util.Mth.clamp(entity.getDeltaMovement().x, -3.9, 3.9) * 8000.0);
    }

    public int getVelY() {
        return (int) (net.minecraft.util.Mth.clamp(entity.getDeltaMovement().y, -3.9, 3.9) * 8000.0);
    }

    public int getVelZ() {
        return (int) (net.minecraft.util.Mth.clamp(entity.getDeltaMovement().z, -3.9, 3.9) * 8000.0);
    }

    public net.minecraft.network.FriendlyByteBuf getAdditionalData() {
        return null;
    }

    /**
     * Forge's own codec of the message, which a mod can register on its channel ({@code messageBuilder(SpawnEntity.class, id).encoder(SpawnEntity::encode)}).
     * Entities spawn with the vanilla packet now, so the message carries only the entity id and its handler does nothing.
     */
    public static void encode(PlayMessages$SpawnEntity message, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeVarInt(message.entity == null ? -1 : message.entity.getId());
    }

    public static PlayMessages$SpawnEntity decode(net.minecraft.network.FriendlyByteBuf buf) {
        buf.readVarInt();
        return new PlayMessages$SpawnEntity(null);
    }

    public static void handle(PlayMessages$SpawnEntity message, java.util.function.Supplier<?> context) {
    }
}
