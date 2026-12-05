package com.saiyanpower.server;

import com.saiyanpower.data.PlayerStats;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Active Kamehameha beams. The beam lasts 5 seconds and follows where the player looks. */
public final class Beams {
    public static final int DURATION = 100;       // 5 seconds
    public static final int HIT_INTERVAL = 20;    // damages mobs once per second while they stand in the beam
    public static final float DAMAGE = 24.0F;     // 12 hearts per hit
    private static final double RANGE = 32.0;

    private static final DustParticleOptions OUTER = new DustParticleOptions(new Vector3f(0.30F, 0.65F, 1.0F), 2.6F);
    private static final DustParticleOptions CORE = new DustParticleOptions(new Vector3f(0.9F, 0.97F, 1.0F), 1.8F);

    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();

    private Beams() {}

    public static void start(ServerPlayer p) { ACTIVE.put(p.getUUID(), DURATION); }

    public static void remove(UUID id) { ACTIVE.remove(id); }

    public static void tick(ServerPlayer p) {
        Integer left = ACTIVE.get(p.getUUID());
        if (left == null) return;
        if (left <= 0 || !p.isAlive() || PlayerStats.getForm(p) != PlayerStats.FORM_SSJ) {
            ACTIVE.remove(p.getUUID());
            return;
        }

        ServerLevel level = p.serverLevel();
        Vec3 dir = p.getLookAngle();
        Vec3 start = p.getEyePosition().add(0.0, -0.25, 0.0).add(dir.scale(0.8));
        Vec3 end = start.add(dir.scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double length = hit.getType() == HitResult.Type.MISS ? RANGE : start.distanceTo(hit.getLocation());

        int i = 0;
        for (double d = 0.0; d <= length; d += 0.9) {
            Vec3 pt = start.add(dir.scale(d));
            level.sendParticles(OUTER, pt.x, pt.y, pt.z, 3, 0.2, 0.2, 0.2, 0.0);
            if ((i++ & 1) == 0) level.sendParticles(CORE, pt.x, pt.y, pt.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        level.sendParticles(OUTER, start.x, start.y, start.z, 10, 0.35, 0.35, 0.35, 0.0);

        if ((DURATION - left) % HIT_INTERVAL == 0) {
            float dmg = (float) (DAMAGE * PlayerStats.skillMultFor(p));
            Set<LivingEntity> targets = new LinkedHashSet<>();
            for (double d = 0.5; d <= length; d += 1.5) {
                Vec3 pt = start.add(dir.scale(d));
                AABB box = new AABB(pt.x - 1.3, pt.y - 1.3, pt.z - 1.3, pt.x + 1.3, pt.y + 1.3, pt.z + 1.3);
                targets.addAll(level.getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Mob && e.isAlive()));
            }
            for (LivingEntity e : targets) {
                e.invulnerableTime = 0;
                e.hurt(level.damageSources().playerAttack(p), dmg);
            }
        }

        ACTIVE.put(p.getUUID(), left - 1);
    }
}
