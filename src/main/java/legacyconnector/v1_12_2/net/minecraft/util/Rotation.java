package legacyconnector.v1_12_2.net.minecraft.util;

public enum Rotation {
    NONE, CLOCKWISE_90, CLOCKWISE_180, COUNTERCLOCKWISE_90;

    public Rotation add(Rotation rotation) {
        return values()[(ordinal() + rotation.ordinal()) % 4];
    }

    public EnumFacing rotate(EnumFacing facing) {
        if (facing.getAxis() == EnumFacing.Axis.Y) return facing;
        EnumFacing f = facing;
        for (int i = 0; i < ordinal(); i++) f = f.rotateY();
        return f;
    }

    public int rotate(int value, int count) {
        return switch (this) {
            case NONE -> value;
            case CLOCKWISE_90 -> (value + count / 4) % count;
            case CLOCKWISE_180 -> (value + count / 2) % count;
            case COUNTERCLOCKWISE_90 -> (value + count * 3 / 4) % count;
        };
    }
}
