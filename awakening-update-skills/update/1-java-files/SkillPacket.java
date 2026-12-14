package com.example.awakening;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> Server : ใช้สกิล (id 0-3) */
public class SkillPacket {
    public final int id;
    public SkillPacket(int id) { this.id = id; }

    public static void encode(SkillPacket p, FriendlyByteBuf b) { b.writeVarInt(p.id); }
    public static SkillPacket decode(FriendlyByteBuf b) { return new SkillPacket(b.readVarInt()); }

    public static void handle(SkillPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) SkillManager.use(p, msg.id);
        });
        ctx.get().setPacketHandled(true);
    }
}
