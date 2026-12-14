package com.example.awakening;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

public class AwakenHandler {
    public static final String TAG = "awakening_awakened";
    private static final UUID HP_ID  = UUID.fromString("5a1c0f10-0001-4a4e-9a11-aaaaaaaa0001");
    private static final UUID ATK_ID = UUID.fromString("5a1c0f10-0002-4a4e-9a11-aaaaaaaa0002");
    private static final UUID SPD_ID = UUID.fromString("5a1c0f10-0003-4a4e-9a11-aaaaaaaa0003");

    public static boolean isAwakened(Player p) {
        return p.getPersistentData().getBoolean(TAG);
    }

    public static void awaken(ServerPlayer p) {
        if (isAwakened(p)) {
            p.displayClientMessage(Component.literal("§bคุณตื่นรู้แล้ว"), true);
            return;
        }
        p.getPersistentData().putBoolean(TAG, true);
        applyBuffs(p);
        p.setHealth(p.getMaxHealth());
        // กันตายระหว่างคัทซีน
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 4, false, false));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new CutscenePacket());
        ServerEvents.PENDING.put(p.getUUID(), 70); // ฟ้าผ่าที่ tick 70
    }

    public static void applyBuffs(Player p) {
        set(p, Attributes.MAX_HEALTH, HP_ID, "awaken_hp", 10.0, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_DAMAGE, ATK_ID, "awaken_atk", 3.0, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MOVEMENT_SPEED, SPD_ID, "awaken_spd", 0.15, AttributeModifier.Operation.MULTIPLY_BASE);
    }

    private static void set(Player p, Attribute attr, UUID id, String name, double amt, AttributeModifier.Operation op) {
        AttributeInstance a = p.getAttribute(attr);
        if (a == null) return;
        a.removeModifier(id);
        a.addPermanentModifier(new AttributeModifier(id, name, amt, op));
    }
}
