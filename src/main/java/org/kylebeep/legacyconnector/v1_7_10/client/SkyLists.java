package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

/**
 * The three display lists 1.7.10's {@code RenderGlobal} made for its sky: 1500 stars, the plane above the viewer and the one below. A mod's sky
 * renderer calls them for a sky of its own. Made when first asked for, with the ids in a row as the original's.
 */
public final class SkyLists {
    private static int first;

    private SkyLists() {}

    /** The id of the star list; the upper plane is the next one, the lower plane the one after. */
    public static synchronized int first() {
        if (first == 0) {
            int id = DisplayLists.generate(3);
            DisplayLists.compile(id, SkyLists::stars);
            DisplayLists.compile(id + 1, SkyLists::above);
            DisplayLists.compile(id + 2, SkyLists::below);
            first = id;
        }
        return first;
    }

    private static void above() {
        Tessellator t = Tessellator.mcc$get$instance();
        for (int x = -384; x <= 384; x += 64) {
            for (int z = -384; z <= 384; z += 64) {
                t.startDrawingQuads();
                t.addVertex(x, 16, z);
                t.addVertex(x + 64, 16, z);
                t.addVertex(x + 64, 16, z + 64);
                t.addVertex(x, 16, z + 64);
                t.draw();
            }
        }
    }

    private static void below() {
        Tessellator t = Tessellator.mcc$get$instance();
        t.startDrawingQuads();
        for (int x = -384; x <= 384; x += 64) {
            for (int z = -384; z <= 384; z += 64) {
                t.addVertex(x + 64, -16, z);
                t.addVertex(x, -16, z);
                t.addVertex(x, -16, z + 64);
                t.addVertex(x + 64, -16, z + 64);
            }
        }
        t.draw();
    }

    private static void stars() {
        Tessellator t = Tessellator.mcc$get$instance();
        t.startDrawingQuads();
        stars(new Random(10842L), t::addVertex);
        t.draw();
    }

    interface Vertex {
        void at(double x, double y, double z);
    }

    /** Each star a square of 0.3 to 0.5 blocks, 100 blocks away, turned by a random angle. */
    static void stars(Random random, Vertex out) {
        for (int i = 0; i < 1500; i++) {
            double x = random.nextFloat() * 2.0F - 1.0F;
            double y = random.nextFloat() * 2.0F - 1.0F;
            double z = random.nextFloat() * 2.0F - 1.0F;
            double size = 0.15F + random.nextFloat() * 0.1F;
            double length = x * x + y * y + z * z;
            if (!(length < 1.0) || !(length > 0.01)) continue;
            length = 1.0 / Math.sqrt(length);
            x *= length;
            y *= length;
            z *= length;
            double yaw = Math.atan2(x, z), sinYaw = Math.sin(yaw), cosYaw = Math.cos(yaw);
            double pitch = Math.atan2(Math.sqrt(x * x + z * z), y), sinPitch = Math.sin(pitch), cosPitch = Math.cos(pitch);
            double turn = random.nextDouble() * Math.PI * 2.0, sinTurn = Math.sin(turn), cosTurn = Math.cos(turn);
            for (int corner = 0; corner < 4; corner++) {
                double a = ((corner & 2) - 1) * size, b = ((corner + 1 & 2) - 1) * size;
                double along = a * cosTurn - b * sinTurn, across = b * cosTurn + a * sinTurn;
                double up = along * sinPitch, out1 = -along * cosPitch;
                out.at(x * 100.0 + out1 * sinYaw - across * cosYaw, y * 100.0 + up, z * 100.0 + across * sinYaw + out1 * cosYaw);
            }
        }
    }
}
