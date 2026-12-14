package com.example.awakening;

import java.util.function.Supplier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Server -> Client : สั่งเริ่มคัทซีน */
public class CutscenePacket {
    public static void handle(CutscenePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientCutscene.start()));
        ctx.get().setPacketHandled(true);
    }
}
