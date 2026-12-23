package org.kylepitcock.legacyconnector;

import sun.misc.Unsafe;

/** Objects made without their constructors (entities need a level), with the fields a test needs set by name. */
public final class Allocated {
    private Allocated() {}

    @SuppressWarnings("unchecked")
    public static <T> T of(Class<T> type) throws ReflectiveOperationException {
        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        try {
            return (T) ((Unsafe) f.get(null)).allocateInstance(type);
        } catch (InstantiationException e) {
            throw new AssertionError(e);
        }
    }

    public static void set(Object object, Class<?> owner, String field, Object value) throws ReflectiveOperationException {
        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        unsafe.putObject(object, unsafe.objectFieldOffset(owner.getDeclaredField(field)), value);
    }

    /** A modern entity standing at the block whose legacy view is {@code legacy}, whichever version that is. */
    public static net.minecraft.world.entity.Entity standingFor(Object legacy, net.minecraft.core.BlockPos at) throws ReflectiveOperationException {
        var part = of(org.kylepitcock.legacyconnector.core.host.LegacyPartEntity.class);
        var face = (org.kylepitcock.legacyconnector.core.host.LegacyPartEntity.Face) java.lang.reflect.Proxy.newProxyInstance(Allocated.class.getClassLoader(),
                new Class<?>[] {org.kylepitcock.legacyconnector.core.host.LegacyPartEntity.Face.class}, (p, m, a) -> m.getName().equals("legacy") ? legacy : null);
        set(part, org.kylepitcock.legacyconnector.core.host.LegacyPartEntity.class, "face", face);
        set(part, net.minecraft.world.entity.Entity.class, "blockPosition", at);
        return part;
    }
}
