package com.example.awakening;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String V = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AwakeningMod.MODID, "main"), () -> V, V::equals, V::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, AwakenPacket.class, (p, b) -> {}, b -> new AwakenPacket(), AwakenPacket::handle);
        CHANNEL.registerMessage(id++, CutscenePacket.class, (p, b) -> {}, b -> new CutscenePacket(), CutscenePacket::handle);
        CHANNEL.registerMessage(id++, SkillPacket.class, SkillPacket::encode, SkillPacket::decode, SkillPacket::handle);
    }
}
