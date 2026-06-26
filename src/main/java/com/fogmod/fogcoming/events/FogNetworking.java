package com.fogmod.fogcoming.events;

import com.fogmod.fogcoming.FogComingMod;
import com.fogmod.fogcoming.common.FogWorldData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/**
 * Simple networking layer for syncing FogWorldData to all clients.
 */
public class FogNetworking {

    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(FogComingMod.MODID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    public static void register() {
        CHANNEL.registerMessage(0, FogSyncPacket.class, FogSyncPacket::encode, FogSyncPacket::decode, FogSyncPacket::handle);
    }

    public static void sendFogDataToAll(ServerLevel level, FogWorldData data) {
        FogSyncPacket packet = new FogSyncPacket(data.getTicksElapsed(), data.isFogArrived());
        for (ServerPlayer player : level.players()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    // ─── Packet ──────────────────────────────────────────────────────────────

    public static class FogSyncPacket {
        public final long ticksElapsed;
        public final boolean fogArrived;

        public FogSyncPacket(long ticksElapsed, boolean fogArrived) {
            this.ticksElapsed = ticksElapsed;
            this.fogArrived = fogArrived;
        }

        public static void encode(FogSyncPacket msg, FriendlyByteBuf buf) {
            buf.writeLong(msg.ticksElapsed);
            buf.writeBoolean(msg.fogArrived);
        }

        public static FogSyncPacket decode(FriendlyByteBuf buf) {
            return new FogSyncPacket(buf.readLong(), buf.readBoolean());
        }

        public static void handle(FogSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                // Update client-side cache
                ClientFogState.ticksElapsed = msg.ticksElapsed;
                ClientFogState.fogArrived = msg.fogArrived;
            });
            ctx.setPacketHandled(true);
        }
    }

    // ─── Client State ─────────────────────────────────────────────────────────

    /**
     * Simple client-side singleton that holds the latest fog state received from server.
     * Used by the HUD renderer and fog renderer.
     */
    public static class ClientFogState {
        public static long ticksElapsed = 0;
        public static boolean fogArrived = false;

        public static long getTicksRemaining() {
            return Math.max(0, FogWorldData.FOG_ARRIVAL_TICKS - ticksElapsed);
        }

        public static float getFogIntensity() {
            if (ticksElapsed < FogWorldData.FOG_ARRIVAL_TICKS) return 0f;
            long afterArrival = ticksElapsed - FogWorldData.FOG_ARRIVAL_TICKS;
            if (afterArrival >= FogWorldData.FOG_DURATION_TICKS) return 1f;
            return (float) afterArrival / (float) FogWorldData.FOG_DURATION_TICKS;
        }
    }
}
