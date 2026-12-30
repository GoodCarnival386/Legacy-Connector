package org.kylebeep.legacyconnector.compat.jade;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.mcp.mobius.waila.api.IWailaBlockDecorator;
import legacyconnector.v1_12_2.mcp.mobius.waila.api.impl.ModuleRegistrar;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStone;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderWorldLastEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.client.renderoracle.RenderTrace;
import snownee.jade.api.BlockAccessor;

/** A decorator a mod registers with Waila draws over the looked-at block, in Waila's state. */
class WailaDecorator1122Test {
    @BeforeAll
    static void boot(@TempDir java.nio.file.Path gameDir) {
        GameForTests.boot();
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    private static Object trace(String method) throws Exception {
        Method m = RenderTrace.class.getDeclaredMethod(method);
        m.setAccessible(true);
        return m.invoke(null);
    }

    private static BlockAccessor accessor(BlockState state, BlockHitResult hit) {
        return (BlockAccessor) java.lang.reflect.Proxy.newProxyInstance(WailaDecorator1122Test.class.getClassLoader(), new Class<?>[] {BlockAccessor.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> state;
                    case "getPosition" -> hit.getBlockPos();
                    case "getHitResult" -> hit;
                    case "getPickedResult" -> new ItemStack(state.getBlock());
                    default -> null;
                });
    }

    @Test
    void theDecoratorOfTheLookedAtBlockDrawsInItsOwnState() throws Exception {
        List<String> drawn = new ArrayList<>();
        IWailaBlockDecorator decorator = (stack, accessor, config) -> {
            var at = accessor.getPosition();
            var from = accessor.getRenderingPosition();
            drawn.add(at.getX() + " " + at.getY() + " " + at.getZ() + " seen " + from.x + " " + from.y + " " + from.z + " " + !stack.isEmpty());
            RenderTrace.event("decorated");
        };
        IWailaBlockDecorator broken = (stack, accessor, config) -> {
            throw new IllegalStateException("broken");
        };
        ModuleRegistrar.instance().registerDecorator(broken, BlockStone.class);
        ModuleRegistrar.instance().registerDecorator(decorator, BlockStone.class);

        Entity viewer = new Entity();
        Camera camera = Allocated.of(Camera.class);
        Allocated.set(camera, Camera.class, "entity", viewer.entity);
        Allocated.set(camera, Camera.class, "position", new Vec3(0.0D, 65.62D, 0.0D));
        GameRenderer renderer = Allocated.of(GameRenderer.class);
        Allocated.set(renderer, GameRenderer.class, "mainCamera", camera);
        Minecraft mc = Allocated.of(Minecraft.class);
        Allocated.set(mc, Minecraft.class, "gameRenderer", renderer);
        Allocated.set(mc, Minecraft.class, "timer", Allocated.of(DeltaTracker.Timer.class));
        Allocated.set(mc, Minecraft.class, "level", Allocated.of(ClientLevel.class));
        Allocated.set(mc, Minecraft.class, "player", Allocated.of(LocalPlayer.class));

        var field = Minecraft.class.getDeclaredField("instance");
        field.setAccessible(true);
        Object before = field.get(null);
        BlockState[] there = {Blocks.DIRT.defaultBlockState()};
        var decorators = new LegacyDecorators1122(hit -> accessor(there[0], hit));
        MinecraftForge.EVENT_BUS.register(decorators);
        List<String> calls = new ArrayList<>();
        try {
            field.set(null, mc);
            Allocated.set(mc, Minecraft.class, "hitResult", new BlockHitResult(new Vec3(3.5D, 64.0D, 2.5D), Direction.UP, new BlockPos(3, 64, 2), false));
            MinecraftForge.EVENT_BUS.post(new RenderWorldLastEvent(null, 0.0F));
            assertEquals(List.of(), drawn, "dirt has no decorator");

            there[0] = Blocks.STONE.defaultBlockState();
            trace("start");
            try {
                MinecraftForge.EVENT_BUS.post(new RenderWorldLastEvent(null, 0.0F));
            } finally {
                for (Object op : (List<?>) trace("stop")) {
                    var call = (RenderTrace.Op) op;
                    calls.add(call.name().replace("GL11.gl", "") + java.util.Arrays.toString(call.args()));
                }
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(decorators);
            field.set(null, before);
        }
        // from the viewer's feet (0, 64, 0), not the camera at its eyes
        assertEquals(List.of("3 64 2 seen 3.0 0.0 2.0 true"), drawn, "the decorator of the stone looked at");
        calls.removeIf(call -> !call.matches("(PushAttrib|PopAttrib|PushMatrix|PopMatrix|Enable|Disable|DepthMask|BlendFunc|decorated).*"));
        assertEquals(List.of("PushAttrib[8256]", "Disable[3553]", "Enable[3042]", "BlendFunc[770, 771]", "DepthMask[false]", "PushMatrix[]", "PopMatrix[]",
                "PushMatrix[]", "decorated[]", "PopMatrix[]", "Enable[3553]", "PopAttrib[]", "DepthMask[true]"), calls);
    }

    /** The viewer standing on the ground at the origin. */
    private static final class Entity {
        final net.minecraft.world.entity.item.ItemEntity entity;

        Entity() throws ReflectiveOperationException {
            entity = Allocated.of(net.minecraft.world.entity.item.ItemEntity.class);
            entity.xOld = 0.0D;
            entity.yOld = 64.0D;
            entity.zOld = 0.0D;
            Allocated.set(entity, net.minecraft.world.entity.Entity.class, "position", new Vec3(0.0D, 64.0D, 0.0D));
        }
    }
}
