package dev.forvisual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Косметические эффекты в мире на частицах. Видны только вам. */
public final class WorldFx {
    private static int ticks;
    private static int combo;
    private static long comboUntil;
    private static LivingEntity target;
    private static long targetUntil;

    private static boolean on(Module m) {
        return ForVisual.config.get(m).enabled;
    }

    /** В LOW эффекты вдвое реже. */
    private static int density(int n) {
        return Opt.mode() == 1 ? Math.max(4, n / 2) : n;
    }

    public static int combo() {
        return System.currentTimeMillis() < comboUntil ? combo : 0;
    }

    public static void attacked(Minecraft mc, LivingEntity e) {
        long now = System.currentTimeMillis();
        combo = now < comboUntil ? combo + 1 : 1;
        comboUntil = now + 3000L;
        target = e;
        targetUntil = now + 3000L;
        if (on(Module.HIT_BUBBLE) && mc.level != null) {
            DustParticleOptions dust = dust("hbColor", 0.5F);
            double r = Fx.get("hbSize") / 10.0;
            int n = density(48);
            for (int i = 0; i < n; i++) {
                double k = 1.0 - 2.0 * (i + 0.5) / n;
                double s = Math.sqrt(1.0 - k * k);
                double a = i * 2.39996;
                put(mc, dust, e.getX() + Math.cos(a) * s * r, e.getY() + 1.0 + k * r, e.getZ() + Math.sin(a) * s * r);
            }
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            target = null;
            combo = 0;
            return;
        }
        if (mc.isPaused()) return;
        ticks++;
        // Когда смотрите вверх, шляпа и нимб скрываются, чтобы не закрывать обзор.
        Vec3 look = p.getLookAngle();
        boolean clear = look.y < 0.45;
        if (on(Module.CHINA_HAT) && clear && ticks % 2 == 0) {
            DustParticleOptions dust = dust("chColor", 0.4F);
            double r = Fx.get("chSize") / 10.0;
            for (int layer = 0; layer < 3; layer++) {
                ring(mc, dust, p.getX(), p.getY() + 1.95 + layer * 0.12, p.getZ(), r * (1.0 - layer / 3.0), density(24 - layer * 7), 0.0);
            }
        }
        if (on(Module.NIMBUS) && clear && ticks % 2 == 0) {
            ring(mc, dust("nbColor", 0.5F), p.getX(), p.getY() + 2.3, p.getZ(), Fx.get("nbSize") / 10.0, density(20), ticks * 0.1);
        }
        if (on(Module.TARGET_ESP)) {
            if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
                target = living;
                targetUntil = System.currentTimeMillis() + 2000L;
            }
            if (target != null && System.currentTimeMillis() < targetUntil && !target.isDeadOrDying()) {
                DustParticleOptions dust = dust("teColor", 0.7F);
                double r = Fx.get("teSize") / 10.0;
                double y = target.getY() + 1.0 + Math.sin(ticks * 0.15) * 0.8;
                ring(mc, dust, target.getX(), y, target.getZ(), r, 3, ticks * 0.35);
            }
        }
        if (on(Module.WORLD_PARTICLES) && ticks % 2 == 0) {
            DustParticleOptions dust = dust("wpColor", 0.6F);
            for (int i = 0; i < density(Fx.get("wpAmount")); i++) {
                put(mc, dust, p.getX() + Math.random() * 16.0 - 8.0, p.getY() + Math.random() * 6.0, p.getZ() + Math.random() * 16.0 - 8.0);
            }
        }
    }

    private static DustParticleOptions dust(String key, float size) {
        return new DustParticleOptions(Fx.color(key, 255), size);
    }

    private static void ring(Minecraft mc, DustParticleOptions dust, double x, double y, double z, double r, int n, double turn) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n + turn;
            put(mc, dust, x + Math.cos(a) * r, y, z + Math.sin(a) * r);
        }
    }

    private static void put(Minecraft mc, DustParticleOptions dust, double x, double y, double z) {
        mc.level.addParticle(dust, x, y, z, 0.0, 0.0, 0.0);
    }
}
