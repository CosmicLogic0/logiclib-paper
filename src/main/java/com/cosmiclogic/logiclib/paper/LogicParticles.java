package com.cosmiclogic.logiclib.paper;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Colored particle shapes shown to ONE player (other players don't see them), on every version
 * from 1.12.2 to 26.x. Used for outlines and highlights (e.g. chests, ranges).
 *
 * <pre>{@code
 * LogicParticles.box(player, minX, minY, minZ, maxX, maxY, maxZ, Color.AQUA);
 * LogicParticles.circle(player, center, 20, Color.YELLOW);
 * // Big shapes: add LogicParticles.FAR so the game draws them more than 32 blocks away (0.2.0+)
 * LogicParticles.box(player, minX, minY, minZ, maxX, maxY, maxZ, Color.AQUA, LogicParticles.FAR);
 * // Other particle types, and dust in any size (0.3.0+). A type this server doesn't have becomes dust in your color.
 * LogicParticles.point(player, "end_rod", x, y, z, Color.WHITE, 1.0, LogicParticles.FAR);
 * LogicParticles.box(player, minX, minY, minZ, maxX, maxY, maxZ, "dust", Color.AQUA, 0.6, 0.25, LogicParticles.FAR);
 * }</pre>
 * Call it again every second or so to keep a shape visible (particles fade quickly).
 * Each call draws at most {@value #MAX_POINTS} particles to protect the server and the player.
 *
 * <p><b>Far particles:</b> a player's game throws away normal particles more than 32 blocks from the camera.
 * With {@link #FAR} they are sent as long-distance particles instead. Servers that can't do that (very old
 * builds) silently fall back to normal particles; {@link #farSupported()} tells you which.
 */
public final class LogicParticles {

    public static final int MAX_POINTS = 2000;

    /** Pass as the last argument to draw a shape as long-distance particles (visible past 32 blocks). */
    public static final boolean FAR = true;
    /** Normal particles (the default). */
    public static final boolean NEAR = false;

    private LogicParticles() {
    }

    /** True if this server can send long-distance particles; otherwise {@link #FAR} falls back to normal ones. */
    public static boolean farSupported() {
        return FarParticles.supported();
    }

    /** A straight line from a to b, one particle every {@code step} blocks. */
    public static void line(Player player, Location a, Location b, double step, Color color) {
        line(player, a, b, step, color, NEAR);
    }

    /** A straight line from a to b; {@code far} = {@link #FAR} to draw it past 32 blocks. */
    public static void line(Player player, Location a, Location b, double step, Color color, boolean far) {
        line(player, a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), step, color, new int[]{0}, far);
    }

    /** The 12 edges of a box (block corners, e.g. a chest from x..x+1). */
    public static void box(Player player, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, Color color) {
        box(player, minX, minY, minZ, maxX, maxY, maxZ, color, NEAR);
    }

    /** The 12 edges of a box; {@code far} = {@link #FAR} to draw it past 32 blocks. */
    public static void box(Player player, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, Color color, boolean far) {
        double step = Math.max(0.25, Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ)) / 40.0);
        int[] budget = {0};
        double[][] bottom = {{minX, minZ}, {maxX, minZ}, {maxX, maxZ}, {minX, maxZ}};
        for (int i = 0; i < 4; i++) {
            double[] p = bottom[i];
            double[] q = bottom[(i + 1) % 4];
            line(player, p[0], minY, p[1], q[0], minY, q[1], step, color, budget, far);
            line(player, p[0], maxY, p[1], q[0], maxY, q[1], step, color, budget, far);
            line(player, p[0], minY, p[1], p[0], maxY, p[1], step, color, budget, far);
        }
    }

    /** A flat circle around a center (for ranges). */
    public static void circle(Player player, Location center, double radius, Color color) {
        circle(player, center, radius, color, NEAR);
    }

    /** A flat circle around a center; {@code far} = {@link #FAR} to draw it past 32 blocks. */
    public static void circle(Player player, Location center, double radius, Color color, boolean far) {
        int points = (int) Math.min(MAX_POINTS, Math.max(16, Math.round(2 * Math.PI * radius * 2)));
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            point(player, center.getX() + Math.cos(angle) * radius, center.getY(), center.getZ() + Math.sin(angle) * radius, color, far);
        }
    }

    private static void line(Player player, double x1, double y1, double z1, double x2, double y2, double z2, double step, Color color, int[] budget, boolean far) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int count = Math.max(1, (int) Math.ceil(length / Math.max(0.05, step)));
        for (int i = 0; i <= count && budget[0] < MAX_POINTS; i++, budget[0]++) {
            double t = (double) i / count;
            point(player, x1 + dx * t, y1 + dy * t, z1 + dz * t, color, far);
        }
    }

    /** One colored dust particle for this player only. */
    public static void point(Player player, double x, double y, double z, Color color) {
        point(player, x, y, z, color, NEAR);
    }

    /** One colored dust particle for this player only; {@code far} = {@link #FAR} to draw it past 32 blocks. */
    public static void point(Player player, double x, double y, double z, Color color, boolean far) {
        try {
            if (LogicVersion.current().isAtLeast(1, 13, 0)) {
                ModernDust.spawn(player, x, y, z, color, far);
            } else {
                LegacyDust.spawn(player, x, y, z, color, far);
            }
        } catch (Throwable ignored) {
            // Never break the calling plugin over a particle.
        }
    }

    // ---- particle types and sizes (0.3.0, LR-018) ----

    /** Smallest and largest dust the game can draw. */
    public static final double MIN_SIZE = 0.01, MAX_SIZE = 4.0;

    /**
     * Type names worth offering in a settings menu, "dust" first: end_rod, flame, soul_fire_flame, happy_villager,
     * heart, portal, crit, glow, electric_spark. Not every version has all of them, see {@link #hasType}.
     */
    public static List<String> types() {
        return ParticleTypes.COMMON;
    }

    /** True if this server can draw the type. Any Bukkit particle name that needs no extra data works too. */
    public static boolean hasType(String type) {
        return ParticleTypes.DUST.equals(ParticleTypes.clean(type)) || ParticleTypes.find(type) != null;
    }

    /** One dust particle with a size (1 is normal). Minecraft 1.12 only has one size. */
    public static void point(Player player, double x, double y, double z, Color color, double size, boolean far) {
        point(player, ParticleTypes.DUST, x, y, z, color, size, far);
    }

    /**
     * One particle of any type, for this player only. Color and size are used by "dust", and when this server
     * doesn't have the type (then dust is drawn instead). Returns true if it was sent.
     */
    public static boolean point(Player player, String type, double x, double y, double z, Color color, double size, boolean far) {
        try {
            Particle p = ParticleTypes.DUST.equals(ParticleTypes.clean(type)) ? null : ParticleTypes.find(type);
            if (p != null) {
                return ParticleTypes.spawn(player, p, x, y, z, far);
            }
            if (LogicVersion.current().isAtLeast(1, 13, 0)) {
                ModernDust.spawn(player, x, y, z, color, (float) cleanSize(size), far);
            } else {
                LegacyDust.spawn(player, x, y, z, color, far);
            }
            return true;
        } catch (Throwable ignored) {
            return false; // Never break the calling plugin over a particle.
        }
    }

    /**
     * The 12 edges of a box with a type, a dust size and the distance between particles in blocks. Draws at most
     * {@value #MAX_POINTS} particles and returns how many it sent.
     */
    public static int box(Player player, double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                          String type, Color color, double size, double step, boolean far) {
        double[][] bottom = {{minX, minZ}, {maxX, minZ}, {maxX, maxZ}, {minX, maxZ}};
        int sent = 0;
        for (int i = 0; i < 4; i++) {
            double[] p = bottom[i], q = bottom[(i + 1) % 4];
            sent += line(player, p[0], minY, p[1], q[0], minY, q[1], type, color, size, step, far, MAX_POINTS - sent);
            sent += line(player, p[0], maxY, p[1], q[0], maxY, q[1], type, color, size, step, far, MAX_POINTS - sent);
            sent += line(player, p[0], minY, p[1], p[0], maxY, p[1], type, color, size, step, far, MAX_POINTS - sent);
        }
        return sent;
    }

    /** A straight line with a type, a dust size and the distance between particles. Returns how many were sent. */
    public static int line(Player player, Location a, Location b, String type, Color color, double size, double step, boolean far) {
        return line(player, a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), type, color, size, step, far, MAX_POINTS);
    }

    /** A flat circle with a type, a dust size and the distance between particles. Returns how many were sent. */
    public static int circle(Player player, Location center, double radius, String type, Color color, double size, double step, boolean far) {
        int points = (int) Math.min(MAX_POINTS, Math.max(8, Math.round(2 * Math.PI * radius / cleanStep(step))));
        int sent = 0;
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            sent += point(player, type, center.getX() + Math.cos(angle) * radius, center.getY(), center.getZ() + Math.sin(angle) * radius,
                    color, size, far) ? 1 : 0;
        }
        return sent;
    }

    private static int line(Player player, double x1, double y1, double z1, double x2, double y2, double z2,
                            String type, Color color, double size, double step, boolean far, int budget) {
        int count = pieces(x2 - x1, y2 - y1, z2 - z1, step), sent = 0;
        for (int i = 0; i <= count && i < budget; i++) {
            double t = (double) i / count;
            sent += point(player, type, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, color, size, far) ? 1 : 0;
        }
        return sent;
    }

    static int pieces(double dx, double dy, double dz, double step) {
        return (int) Math.min(MAX_POINTS, Math.max(1, Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz) / cleanStep(step))));
    }

    static double cleanStep(double step) {
        return step >= 0.05 ? step : 0.05; // also when it isn't a number
    }

    static double cleanSize(double size) {
        return size >= MIN_SIZE ? Math.min(MAX_SIZE, size) : size < MIN_SIZE ? MIN_SIZE : 1.0;
    }

    /** Used by LogicLib's own self-test: null, or what is wrong. */
    static String selfTestTypes(org.bukkit.World world) {
        if (cleanSize(9) != MAX_SIZE || cleanSize(0) != MIN_SIZE || cleanSize(Double.NaN) != 1.0 || cleanSize(0.6) != 0.6) {
            return "sizes aren't limited";
        }
        if (cleanStep(Double.NaN) != 0.05 || pieces(1, 0, 0, 0.25) != 4 || pieces(1e9, 0, 0, 0.1) != MAX_POINTS) {
            return "spacing isn't limited";
        }
        if (!hasType("dust") || !hasType("Minecraft:FLAME") || hasType("no_such_particle")) {
            return "hasType is wrong";
        }
        return ParticleTypes.selfTest(world);
    }

    /** Used by LogicLib's own self-test. */
    static boolean selfTestFar(org.bukkit.World world) {
        try {
            return LogicVersion.current().isAtLeast(1, 13, 0) ? ModernDust.selfTest(world) : LegacyDust.selfTest(world);
        } catch (Throwable t) {
            return false;
        }
    }
}
