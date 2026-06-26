package com.fogmod.fogcoming.common;

import com.fogmod.fogcoming.FogComingMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Persistent world data that tracks how many ticks have passed since the world was created.
 * Fog arrives after FOG_ARRIVAL_TICKS (3 in-game days = 3 * 24000 = 72000 ticks).
 * After arrival, FOG_DURATION_TICKS of intense fog occur before the fog "settles".
 */
public class FogWorldData extends SavedData {

    private static final String DATA_NAME = FogComingMod.MODID + "_fog_data";

    // 3 Minecraft days in ticks (1 day = 24000 ticks)
    public static final long FOG_ARRIVAL_TICKS = 72000L;
    // Fog intensifies over 2 in-game days after arrival
    public static final long FOG_DURATION_TICKS = 48000L;

    private long ticksElapsed = 0L;
    private boolean fogHasArrived = false;
    private boolean warningShown = false;

    public FogWorldData() {}

    public static FogWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            FogWorldData::load,
            FogWorldData::new,
            DATA_NAME
        );
    }

    public static FogWorldData load(CompoundTag tag) {
        FogWorldData data = new FogWorldData();
        data.ticksElapsed = tag.getLong("TicksElapsed");
        data.fogHasArrived = tag.getBoolean("FogHasArrived");
        data.warningShown = tag.getBoolean("WarningShown");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("TicksElapsed", ticksElapsed);
        tag.putBoolean("FogHasArrived", fogHasArrived);
        tag.putBoolean("WarningShown", warningShown);
        return tag;
    }

    public void tick() {
        ticksElapsed++;
        if (ticksElapsed >= FOG_ARRIVAL_TICKS && !fogHasArrived) {
            fogHasArrived = true;
        }
        setDirty();
    }

    /** Returns ticks remaining until fog arrives, or 0 if already arrived. */
    public long getTicksRemaining() {
        return Math.max(0, FOG_ARRIVAL_TICKS - ticksElapsed);
    }

    /** 0.0 = no fog, 1.0 = full fog at peak arrival phase */
    public float getFogIntensity() {
        if (ticksElapsed < FOG_ARRIVAL_TICKS) return 0f;
        long afterArrival = ticksElapsed - FOG_ARRIVAL_TICKS;
        if (afterArrival >= FOG_DURATION_TICKS) return 1f;
        return (float) afterArrival / (float) FOG_DURATION_TICKS;
    }

    public boolean isFogArrived() { return fogHasArrived; }
    public long getTicksElapsed() { return ticksElapsed; }
    public boolean isWarningShown() { return warningShown; }
    public void setWarningShown(boolean shown) { warningShown = shown; setDirty(); }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        FogComingMod.LOGGER.debug("Level loaded - fog data will be initialized on first tick.");
    }
}
