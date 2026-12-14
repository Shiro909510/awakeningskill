package com.example.awakening;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class ClientEvents {
    public static final KeyMapping AWAKEN_KEY = new KeyMapping(
            "key.awakening.awaken", InputConstants.KEY_K, "key.categories.awakening");
    public static final KeyMapping[] SKILL_KEYS = {
            new KeyMapping("key.awakening.skill1", InputConstants.KEY_Z, "key.categories.awakening"),
            new KeyMapping("key.awakening.skill2", InputConstants.KEY_X, "key.categories.awakening"),
            new KeyMapping("key.awakening.skill3", InputConstants.KEY_C, "key.categories.awakening"),
            new KeyMapping("key.awakening.skill4", InputConstants.KEY_V, "key.categories.awakening")
    };

    @Mod.EventBusSubscriber(modid = AwakeningMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(AWAKEN_KEY);
            for (KeyMapping k : SKILL_KEYS) e.register(k);
        }
    }

    @Mod.EventBusSubscriber(modid = AwakeningMod.MODID, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            while (AWAKEN_KEY.consumeClick()) {
                if (!ClientCutscene.active() && Minecraft.getInstance().player != null)
                    ModNetwork.CHANNEL.sendToServer(new AwakenPacket());
            }
            for (int i = 0; i < SKILL_KEYS.length; i++) {
                while (SKILL_KEYS[i].consumeClick()) {
                    if (!ClientCutscene.active() && Minecraft.getInstance().player != null)
                        ModNetwork.CHANNEL.sendToServer(new SkillPacket(i));
                }
            }
            ClientCutscene.clientTick();
        }

        // ล็อกการเดินระหว่างคัทซีน
        @SubscribeEvent
        public static void input(MovementInputUpdateEvent e) {
            if (!ClientCutscene.active()) return;
            e.getInput().forwardImpulse = 0;
            e.getInput().leftImpulse = 0;
            e.getInput().jumping = false;
            e.getInput().shiftKeyDown = false;
        }

        // กล้องสั่น
        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles e) {
            if (!ClientCutscene.active()) return;
            float p = ClientCutscene.progress((float) e.getPartialTick());
            float boom = (float) ClientCutscene.BOOM / ClientCutscene.DURATION;
            float amp = p < boom ? (p / boom) * 2.5f : Math.max(0f, 1f - (p - boom) / 0.25f) * 5f;
            double t = (ClientCutscene.tick + e.getPartialTick());
            e.setYaw(e.getYaw() + (float) Math.sin(t * 2.3) * amp * 0.5f);
            e.setPitch(e.getPitch() + (float) Math.sin(t * 3.1 + 1) * amp * 0.5f);
            e.setRoll((float) Math.sin(t * 1.7) * amp * 0.6f);
        }

        // ซูมค่อยๆ แล้วสะบัดกลับตอนระเบิดพลัง
        @SubscribeEvent
        public static void fov(ViewportEvent.ComputeFov e) {
            if (!ClientCutscene.active()) return;
            float p = ClientCutscene.progress((float) e.getPartialTick());
            float boom = (float) ClientCutscene.BOOM / ClientCutscene.DURATION;
            float zoom = p < boom ? p / boom : Math.max(0f, 1f - (p - boom) / 0.08f);
            e.setFOV(e.getFOV() * (1.0 - 0.3 * zoom));
        }

        // เอฟเฟกต์หน้าจอ: แถบดำ, มืด, แฟลชขาว, ข้อความ
        @SubscribeEvent
        public static void gui(RenderGuiEvent.Post e) {
            if (!ClientCutscene.active()) return;
            GuiGraphics g = e.getGuiGraphics();
            int w = g.guiWidth(), h = g.guiHeight();
            float t = ClientCutscene.tick + e.getPartialTick();
            int D = ClientCutscene.DURATION, B = ClientCutscene.BOOM;

            // วิกเน็ตมืดช่วงรวมพลัง
            if (t < B) g.fill(0, 0, w, h, argb(Mth.clamp(t / B, 0, 1) * 0.55f, 0x0A0014));

            // แถบ cinematic
            float bars = Mth.clamp(Math.min(t / 15f, (D - t) / 15f), 0, 1);
            int bh = (int) (h * 0.12f * bars);
            g.fill(0, 0, w, bh, 0xFF000000);
            g.fill(0, h - bh, w, h, 0xFF000000);

            // แฟลชขาว
            if (t >= B && t < B + 25) g.fill(0, 0, w, h, argb(1f - (t - B) / 25f, 0xFFFFFF));

            // ข้อความ
            if (t >= B + 8) {
                float a = Mth.clamp(Math.min((t - B - 8) / 10f, (D - t) / 10f), 0, 1);
                if (a > 0.05f) {
                    var font = Minecraft.getInstance().font;
                    g.pose().pushPose();
                    g.pose().translate(w / 2f, h / 2f - 20, 0);
                    g.pose().scale(3f, 3f, 1f);
                    g.drawCenteredString(font, "A W A K E N E D", 0, 0, argb(a, 0xD070FF));
                    g.pose().popPose();
                    g.pose().pushPose();
                    g.pose().translate(w / 2f, h / 2f + 14, 0);
                    g.drawCenteredString(font, "พลังของคุณตื่นขึ้นแล้ว", 0, 0, argb(a, 0xFFFFFF));
                    g.pose().popPose();
                }
            }
        }

        private static int argb(float a, int rgb) {
            return (Mth.clamp((int) (a * 255), 0, 255) << 24) | rgb;
        }
    }
}
