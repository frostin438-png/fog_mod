package com.fogmod.fogcoming.events;

import com.fogmod.fogcoming.FogComingMod;
import com.fogmod.fogcoming.common.FogWorldData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Server-side event handler:
 *  - Ticks the FogWorldData counter every server tick
 *  - Broadcasts countdown messages in chat
 *  - Applies blindness/slowness once the fog arrives
 *  - Sends a packet to clients so they can render the overlay
 */
public class FogEventHandler {

    // Milestone ticks before arrival at which we warn players (in ticks remaining)
    private static final long[] WARNING_MILESTONES = {
        48000L, // 2 days left
        24000L, // 1 day left
        12000L, // 12 hours left
        6000L,  // 6 hours left
        1200L,  // 1 hour left
        600L,   // 30 minutes left
        200L,   // 10 minutes left
        100L,   // 5 minutes left
        20L,    // 1 minute left
        0L      // FOG HAS ARRIVED
    };

    // Track which milestones have been announced (per server session)
    private final boolean[] milestoneAnnounced = new boolean[WARNING_MILESTONES.length];

    @SubscribeEvent
    public void onServerTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel serverLevel)) return;
        if (serverLevel.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;

        FogWorldData data = FogWorldData.get(serverLevel);
        data.tick();

        long remaining = data.getTicksRemaining();
        checkMilestones(serverLevel, data, remaining);

        // Apply effects to all players once fog arrives
        if (data.isFogArrived()) {
            applyFogEffects(serverLevel, data);
        }

        // Sync data to clients every 10 ticks
        if (data.getTicksElapsed() % 10 == 0) {
            FogNetworking.sendFogDataToAll(serverLevel, data);
        }
    }

    private void checkMilestones(ServerLevel level, FogWorldData data, long remaining) {
        for (int i = 0; i < WARNING_MILESTONES.length; i++) {
            if (!milestoneAnnounced[i] && remaining <= WARNING_MILESTONES[i]) {
                milestoneAnnounced[i] = true;
                broadcastFogMessage(level, WARNING_MILESTONES[i], data.isFogArrived());
            }
        }
    }

    private void broadcastFogMessage(ServerLevel level, long milestone, boolean arrived) {
        Component msg;

        if (arrived || milestone == 0L) {
            // THE FOG ARRIVES
            msg = Component.literal("☁ THE FOG HAS ARRIVED ☁")
                .withStyle(Style.EMPTY
                    .withColor(net.minecraft.ChatFormatting.DARK_GRAY)
                    .withBold(true));
            // Play ominous sound for all players
            for (ServerPlayer p : level.players()) {
                p.playSound(SoundEvents.AMBIENT_CAVE.get(), 1.0f, 0.5f);
            }
        } else {
            String timeLeft = formatTicks(milestone);
            msg = Component.empty()
                .append(Component.literal("☁ FOG IS COMING ☁ — ")
                    .withStyle(Style.EMPTY.withColor(net.minecraft.ChatFormatting.GRAY).withBold(true)))
                .append(Component.literal(timeLeft + " remaining")
                    .withStyle(Style.EMPTY.withColor(net.minecraft.ChatFormatting.WHITE)));
        }

        level.getServer().getPlayerList().broadcastSystemMessage(msg, false);
        FogComingMod.LOGGER.info("Fog milestone broadcast: milestone={}", milestone);
    }

    private void applyFogEffects(ServerLevel level, FogWorldData data) {
        float intensity = data.getFogIntensity();

        // Scale effect duration to intensity (0 → no effect, 1 → long duration)
        int blindnessDuration = (int) (intensity * 60);   // up to 3 seconds of blindness
        int slownessDuration = (int) (intensity * 100);  // up to 5 seconds of slowness

        for (ServerPlayer player : level.players()) {
            if (blindnessDuration > 0 && Math.random() < 0.005 * intensity) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blindnessDuration, 0, false, false));
            }
            if (slownessDuration > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slownessDuration, 0, false, false));
            }
        }
    }

    private String formatTicks(long ticks) {
        long seconds = ticks / 20;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) return days + (days == 1 ? " day" : " days");
        if (hours > 0) return hours + (hours == 1 ? " hour" : " hours");
        if (minutes > 0) return minutes + (minutes == 1 ? " minute" : " minutes");
        return seconds + " seconds";
    }
}
