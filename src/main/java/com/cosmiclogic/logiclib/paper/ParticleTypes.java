package com.cosmiclogic.logiclib.paper;

import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Particle types by name on every version (Bukkit renamed some of them in 1.20.5). Added in 0.3.0 (LR-018). */
final class ParticleTypes {

    static final String DUST = "dust";

    /** The names that are worth offering in a settings menu; {@link #find} also takes any Bukkit particle name. */
    static final List<String> COMMON = Collections.unmodifiableList(Arrays.asList(DUST, "end_rod", "flame", "soul_fire_flame",
            "happy_villager", "heart", "portal", "crit", "glow", "electric_spark"));

    /** An array so that "not on this server" can be remembered too. */
    private static final Map<String, Particle[]> FOUND = new ConcurrentHashMap<>();

    private ParticleTypes() {
    }

    static String clean(String type) {
        return type == null ? DUST : type.trim().toLowerCase(Locale.ROOT).replace("minecraft:", "");
    }

    /** The server's particle for a name, or null if this version doesn't have it or it needs extra data (like a block). */
    static Particle find(String type) {
        String name = clean(type);
        Particle[] hit = FOUND.get(name);
        if (hit == null) {
            Particle p = lookUp(name);
            hit = p == null ? new Particle[0] : new Particle[]{p};
            if (FOUND.size() < 500) {
                FOUND.put(name, hit);
            }
        }
        return hit.length == 0 ? null : hit[0];
    }

    private static Particle lookUp(String name) {
        String old = name.equals("happy_villager") ? "VILLAGER_HAPPY" : name;
        for (Particle p : Particle.values()) {
            if ((p.name().equalsIgnoreCase(name) || p.name().equalsIgnoreCase(old)) && p.getDataType() == Void.class) {
                return p;
            }
        }
        return null;
    }

    static boolean spawn(Player player, Particle p, double x, double y, double z, boolean far) {
        if (!(far && FarParticles.spawn(player, p, x, y, z, 1, 0, 0, 0, 0, null))) {
            player.spawnParticle(p, x, y, z, 1, 0, 0, 0, 0);
        }
        return true;
    }

    /** Self-test: every common type is found where the version has it, and can be sent (to nobody). Null = all fine. */
    static String selfTest(World world) {
        LogicVersion v = LogicVersion.current();
        for (String type : COMMON) {
            if (type.equals(DUST)) {
                continue;
            }
            boolean expected = type.equals("soul_fire_flame") ? v.isAtLeast(1, 16, 0)
                    : !(type.equals("glow") || type.equals("electric_spark")) || v.isAtLeast(1, 17, 0);
            Particle p = find(type);
            if ((p != null) != expected) {
                return type + (expected ? " not found" : " found, but this version shouldn't have it");
            }
            if (p != null && FarParticles.supported()
                    && !FarParticles.spawn(world, Collections.<Player>emptyList(), p, 0, 64, 0, 1, 0, 0, 0, 0, null)) {
                return type + " could not be sent";
            }
        }
        if (find("no_such_particle") != null) {
            return "a made-up type was found";
        }
        return null;
    }
}
