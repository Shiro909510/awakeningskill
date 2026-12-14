package com.example.awakening;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

/** ตัวคุมไทม์ไลน์คัทซีน (ฝั่งไคลเอนต์) 6 วินาที = 120 tick */
public class ClientCutscene {
    public static final int DURATION = 120;
    public static final int BOOM = 70;
    public static int tick = -1;
    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.75f, 0.2f, 1.0f), 1.5f);

    public static boolean active() { return tick >= 0; }

    public static float progress(float pt) {
        return Math.min(1f, (tick + pt) / DURATION);
    }

    public static void start() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        tick = 0;
        mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 0.6f, false);
    }

    public static void clientTick() {
        if (tick < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { tick = -1; return; }
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();

        if (tick < BOOM) {
            // เกลียวพลังไหลขึ้น + พลังไหลเข้าหาตัว
            double rr = 0.8 + tick * 0.03, rot = tick * 0.2;
            for (int i = 0; i < 12; i++) {
                double ang = rot + i * Math.PI / 6;
                mc.level.addParticle(PURPLE, x + Math.cos(ang) * rr, y + 0.05, z + Math.sin(ang) * rr, 0, 0, 0);
            }
            double a = tick * 0.45;
            double r = 1.6 - tick * 0.012;
            for (int i = 0; i < 2; i++) {
                double ang = a + i * Math.PI;
                mc.level.addParticle(ParticleTypes.END_ROD,
                        x + Math.cos(ang) * r, y + (tick % 40) * 0.05, z + Math.sin(ang) * r, 0, 0.08, 0);
            }
            mc.level.addParticle(ParticleTypes.DRAGON_BREATH,
                    x + (Math.random() - .5) * 2, y + 0.1, z + (Math.random() - .5) * 2, 0, 0.1, 0);
            mc.level.addParticle(ParticleTypes.ENCHANT,
                    x + (Math.random() - .5) * 3, y + 1 + Math.random(), z + (Math.random() - .5) * 3, 0, 0, 0);
        }
        if (tick == BOOM) {
            mc.level.playLocalSound(x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8f, 0.7f, false);
            mc.level.addParticle(ParticleTypes.FLASH, x, y + 1, z, 0, 0, 0);
            for (int i = 0; i < 80; i++) {
                double yaw = Math.random() * Math.PI * 2, pitch = (Math.random() - .5) * 1.2;
                double sp = 0.15 + Math.random() * 0.35;
                mc.level.addParticle(ParticleTypes.END_ROD, x, y + 1, z,
                        Math.cos(yaw) * Math.cos(pitch) * sp, Math.sin(pitch) * sp, Math.sin(yaw) * Math.cos(pitch) * sp);
            }
        }
        if (++tick >= DURATION) tick = -1;
    }
}
