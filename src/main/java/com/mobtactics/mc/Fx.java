package com.mobtactics.mc;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.lang.reflect.Method;

/** Small helpers. Anything whose signature changed between versions is done through reflection and wrapped in try/catch. */
final class Fx {
    private static boolean warnedCreate, warnedParticle;

    private Fx() {}

    /** Creates (but does not add) an entity for the given EntityType constant name, e.g. "ZOMBIE". */
    static Entity create(ServerLevel level, String mob) {
        try {
            EntityType<?> type = (EntityType<?>) EntityType.class.getField(mob).get(null);
            for (Method m : EntityType.class.getMethods()) {
                if (!m.getName().equals("create")) continue;
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 1 && pt[0].isInstance(level)) {
                    Object o = m.invoke(type, level);
                    if (o instanceof Entity e) return e;
                }
            }
            for (Method m : EntityType.class.getMethods()) {
                if (!m.getName().equals("create")) continue;
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 2 && pt[0].isInstance(level) && pt[1].isEnum()) {
                    Object[] consts = pt[1].getEnumConstants();
                    Object pick = consts[0];
                    for (Object c : consts) {
                        String n = ((Enum<?>) c).name();
                        if (n.equals("COMMAND")) { pick = c; break; }
                        if (n.equals("EVENT")) pick = c;
                    }
                    Object o = m.invoke(type, level, pick);
                    if (o instanceof Entity e) return e;
                }
            }
            if (!warnedCreate) { warnedCreate = true; MobTactics.LOG.warn("No usable EntityType.create overload found"); }
        } catch (Throwable t) {
            if (!warnedCreate) { warnedCreate = true; MobTactics.LOG.warn("Could not create mob {}: {}", mob, t.toString()); }
        }
        return null;
    }

    static void freeze(Entity e) {
        try {
            if (e instanceof Mob m) { m.setNoAi(true); m.setPersistenceRequired(); }
            e.setNoGravity(true);
            e.setInvulnerable(true);
            e.setSilent(true);
            e.setCustomNameVisible(true);
            e.addTag("mobtactics");
        } catch (Throwable t) {
            MobTactics.LOG.warn("freeze failed: {}", t.toString());
        }
    }

    static void name(Entity e, String text) {
        try { e.setCustomName(Component.literal(text)); } catch (Throwable ignored) { }
    }

    static void face(Entity e, double yawDeg) {
        try {
            float y = (float) yawDeg;
            e.setYRot(y);
            e.setXRot(0f);
            if (e instanceof LivingEntity le) { le.setYHeadRot(y); le.setYBodyRot(y); }
        } catch (Throwable ignored) { }
    }

    static void swing(Entity e) {
        try { if (e instanceof LivingEntity le) le.swing(InteractionHand.MAIN_HAND); } catch (Throwable ignored) { }
    }

    static void particle(ServerLevel level, String type, double x, double y, double z, int count) {
        try {
            Object p = net.minecraft.core.particles.ParticleTypes.class.getField(type).get(null);
            for (Method m : ServerLevel.class.getMethods()) {
                if (!m.getName().equals("sendParticles") || m.getParameterCount() != 9) continue;
                if (!m.getParameterTypes()[0].isInstance(p)) continue;
                m.invoke(level, p, x, y, z, count, 0.25, 0.3, 0.25, 0.02);
                return;
            }
        } catch (Throwable t) {
            if (!warnedParticle) { warnedParticle = true; MobTactics.LOG.warn("Particles unavailable: {}", t.toString()); }
        }
    }
}
