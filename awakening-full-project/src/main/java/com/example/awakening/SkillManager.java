package com.example.awakening;

import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * สกิลหลังอเวค (ธีมม่วง-ชมพู)
 * 0 = Z พุ่งฟัน | 1 = X เสาแสง | 2 = C วงเวท | 3 = V หลุมดำ
 */
public class SkillManager {
    public interface Effect { boolean tick(); }

    public static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.75f, 0.2f, 1.0f), 1.6f);
    public static final DustParticleOptions PINK   = new DustParticleOptions(new Vector3f(1.0f, 0.4f, 0.9f), 1.2f);
    public static final DustParticleOptions DARK   = new DustParticleOptions(new Vector3f(0.06f, 0.0f, 0.12f), 2.4f);

    private static final long[] CD = {60, 100, 300, 400}; // tick (20 = 1 วิ)
    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    private static final List<Effect> ACTIVE = new ArrayList<>();

    public static void tick() {
        if (!ACTIVE.isEmpty()) ACTIVE.removeIf(e -> !e.tick());
    }

    public static void use(ServerPlayer p, int id) {
        if (id < 0 || id > 3) return;
        if (!AwakenHandler.isAwakened(p)) {
            p.displayClientMessage(Component.literal("§5ต้องอเวคก่อน (กด K)"), true);
            return;
        }
        ServerLevel lvl = p.serverLevel();
        long now = lvl.getGameTime();
        long[] cd = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new long[4]);
        if (now < cd[id]) {
            p.displayClientMessage(Component.literal("§7คูลดาวน์ " + ((cd[id] - now + 19) / 20) + " วิ"), true);
            return;
        }
        cd[id] = now + CD[id];
        switch (id) {
            case 0 -> dash(p, lvl);
            case 1 -> pillar(p, lvl);
            case 2 -> domain(p, lvl);
            default -> blackHole(p, lvl);
        }
    }

    // ---------- helpers ----------
    static void ring(ServerLevel l, ParticleOptions o, Vec3 c, double r, int n, double rot) {
        for (int i = 0; i < n; i++) {
            double a = rot + i * Math.PI * 2 / n;
            l.sendParticles(o, c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    static void bolt(ServerLevel l, Vec3 p) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(l);
        if (b != null) {
            b.moveTo(p.x, p.y, p.z);
            b.setVisualOnly(true);
            l.addFreshEntity(b);
        }
    }

    static List<LivingEntity> near(ServerLevel l, ServerPlayer p, Vec3 c, double r, double h) {
        return l.getEntitiesOfClass(LivingEntity.class,
                new AABB(c.x - r, c.y - 1, c.z - r, c.x + r, c.y + h, c.z + r),
                e -> e.isAlive() && e != p && !(e instanceof Player));
    }

    static void hurt(ServerLevel l, ServerPlayer p, LivingEntity e, float amt) {
        e.hurt(l.damageSources().indirectMagic(p, p), amt);
    }

    static Vec3 aimPoint(ServerPlayer p, ServerLevel l, double dist) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(dist));
        BlockHitResult r = l.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return r.getLocation();
    }

    // ---------- Z : พุ่งฟัน ----------
    private static void dash(ServerPlayer p, ServerLevel lvl) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 start = p.position().add(0, 1, 0);
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 0; i <= 7; i++) {
            Vec3 pt = start.add(flat.scale(i));
            lvl.sendParticles(PURPLE, pt.x, pt.y, pt.z, 6, 0.3, 0.4, 0.3, 0.02);
            lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 3, 0.3, 0.4, 0.3, 0.3);
            if (i % 2 == 0) lvl.sendParticles(ParticleTypes.SWEEP_ATTACK, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            hit.addAll(near(lvl, p, pt, 1.3, 2.0));
        }
        for (LivingEntity e : hit) {
            e.hurt(lvl.damageSources().playerAttack(p), 8f);
            e.knockback(0.9, -flat.x, -flat.z);
        }
        p.setDeltaMovement(flat.x * 2.4, 0.2, flat.z * 2.4);
        p.hurtMarked = true;
        p.fallDistance = 0;
        lvl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 0.7f);
    }

    // ---------- X : เสาแสง ----------
    private static void pillar(ServerPlayer p, ServerLevel lvl) {
        Vec3 pos = aimPoint(p, lvl, 20);
        BlockHitResult down = lvl.clip(new ClipContext(pos.add(0, 0.5, 0), pos.add(0, -24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        final Vec3 c = down.getLocation();
        final int[] t = {0};
        ACTIVE.add(() -> {
            if (p.isRemoved()) return false;
            int k = t[0]++;
            double h = Math.min(14, k * 1.2);
            for (double y = 0; y <= h; y += 0.7)
                lvl.sendParticles(PINK, c.x, c.y + y, c.z, 2, 0.2, 0, 0.2, 0);
            if (k % 2 == 0) lvl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + h, c.z, 3, 0.3, 0.1, 0.3, 0.02);
            ring(lvl, PURPLE, c, 1 + k * 0.25, 16, k * 0.3);
            if (k == 4) {
                bolt(lvl, c);
                for (LivingEntity e : near(lvl, p, c, 3.5, 4)) {
                    hurt(lvl, p, e, 12f);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.9, 0));
                    e.hurtMarked = true;
                }
            }
            return k < 20;
        });
    }

    // ---------- C : วงเวท ----------
    private static void domain(ServerPlayer p, ServerLevel lvl) {
        final Vec3 c = p.position();
        final int[] t = {0};
        ACTIVE.add(() -> {
            if (p.isRemoved()) return false;
            int k = t[0]++;
            double rot = k * 0.12;
            if (k == 0) lvl.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 0.5f);
            ring(lvl, PURPLE, c, 6, 28, rot);
            ring(lvl, PINK, c, 6.4, 14, -rot);
            ring(lvl, PURPLE, c, 3, 16, -rot * 1.5);
            if (k % 2 == 0) {
                for (int s = 0; s < 6; s++) {
                    double a = rot + s * Math.PI / 3;
                    for (double r = 0.5; r < 6; r += 1.2)
                        lvl.sendParticles(PINK, c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
            for (int i = 0; i < 5; i++) {
                double ang = lvl.random.nextDouble() * Math.PI * 2;
                double rr = Math.sqrt(lvl.random.nextDouble()) * 6;
                double x = c.x + Math.cos(ang) * rr, z = c.z + Math.sin(ang) * rr;
                lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, c.y + 0.3 + lvl.random.nextDouble() * 4, z, 2, 0.05, 0.8, 0.05, 0.1);
                lvl.sendParticles(PURPLE, x, c.y + 2.5, z, 3, 0.1, 2.0, 0.1, 0);
            }
            if (k % 10 == 0 && k > 0) {
                for (LivingEntity e : near(lvl, p, c, 6, 4)) {
                    hurt(lvl, p, e, 3f);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                    lvl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1, e.getZ(), 12, 0.3, 0.8, 0.3, 0.4);
                }
            }
            if (k % 20 == 0 && p.position().distanceToSqr(c) < 36)
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 1, false, false));
            if (k == 99) lvl.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1f, 0.6f);
            return k < 100;
        });
    }

    // ---------- V : หลุมดำ ----------
    private static void blackHole(ServerPlayer p, ServerLevel lvl) {
        Vec3 look = p.getLookAngle();
        final Vec3 c = aimPoint(p, lvl, 9).subtract(look.scale(1.0));
        final int[] t = {0};
        ACTIVE.add(() -> {
            if (p.isRemoved()) return false;
            int k = t[0]++;
            double rot = k * 0.25;
            if (k == 0) lvl.playSound(null, c.x, c.y, c.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6f, 1.4f);
            lvl.sendParticles(DARK, c.x, c.y, c.z, 8, 0.35, 0.35, 0.35, 0);
            ring(lvl, PINK, c.add(0, 0, 0), 1.8, 20, rot);
            ring(lvl, PURPLE, c, 2.5, 14, -rot);
            lvl.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 6, 2, 2, 2, 0.5);
            for (LivingEntity e : near(lvl, p, c, 9, 9)) {
                Vec3 v = c.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                if (v.length() > 0.5) {
                    e.setDeltaMovement(e.getDeltaMovement().add(v.normalize().scale(0.12)));
                    e.hurtMarked = true;
                }
                e.fallDistance = 0;
            }
            if (k % 10 == 0 && k > 0)
                for (LivingEntity e : near(lvl, p, c, 3, 3)) hurt(lvl, p, e, 3f);
            if (k == 79) {
                lvl.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 120, 0.1, 0.1, 0.1, 0.9);
                lvl.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                lvl.sendParticles(PURPLE, c.x, c.y, c.z, 80, 0.3, 0.3, 0.3, 0.6);
                lvl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2f, 0.8f);
                for (LivingEntity e : near(lvl, p, c, 6, 6)) {
                    hurt(lvl, p, e, 12f);
                    Vec3 away = e.position().subtract(c);
                    if (away.lengthSqr() > 1e-4) {
                        e.setDeltaMovement(away.normalize().scale(1.2).add(0, 0.5, 0));
                        e.hurtMarked = true;
                    }
                }
            }
            return k < 80;
        });
    }
}
