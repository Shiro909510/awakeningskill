package com.example.awakening;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> Server : ผู้เล่นกดปุ่มอเวค */
public class AwakenPacket {
    public static void handle(AwakenPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) AwakenHandler.awaken(p);
        });
        ctx.get().setPacketHandled(true);
    }
}
