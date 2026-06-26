package com.fogmod.fogcoming.client;

import com.fogmod.fogcoming.common.FogWorldData;
import com.fogmod.fogcoming.events.FogNetworking;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Client-only renderer for:
 *  1. HUD overlay — shows "FOG IS COMING" countdown / arrival banner
 *  2. Fog colour & distance — patches the vanilla fog to look grey & eerie
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FogOverlayRenderer {

    // ─── HUD ─────────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        long remaining = FogNetworking.ClientFogState.getTicksRemaining();
        float intensity = FogNetworking.ClientFogState.getFogIntensity();
        boolean arrived = FogNetworking.ClientFogState.fogArrived;

        int screenW = event.getWindow().getGuiScaledWidth();
        int screenH = event.getWindow().getGuiScaledHeight();
        GuiGraphics gfx = event.getGuiGraphics();

        if (!arrived) {
            // ── Countdown ──────────────────────────────────────────────────
            String countdown = formatCountdown(remaining);

            // Pulsing red tint when < 1 day left
            int alpha = 0xFF;
            int color;
            if (remaining < 24000) {
                float pulse = (float)(0.6 + 0.4 * Math.sin(System.currentTimeMillis() / 400.0));
                alpha = (int)(200 * pulse);
                color = (alpha << 24) | 0xBB2222;
            } else {
                color = 0xCCCCCCCC;
            }

            // Small "FOG IS COMING" label top-centre
            String label = "☁  FOG IS COMING  ☁";
            int labelW = mc.font.width(label);
            gfx.drawString(mc.font, label,
                (screenW - labelW) / 2, 6, color, true);

            // Countdown below
            int cdW = mc.font.width(countdown);
            gfx.drawString(mc.font, countdown,
                (screenW - cdW) / 2, 18, color, true);

        } else {
            // ── Fog arrived — big ominous banner ──────────────────────────
            if (intensity < 0.05f) return; // fade in

            float pulse = (float)(0.7 + 0.3 * Math.sin(System.currentTimeMillis() / 600.0));
            int a = (int)(255 * Math.min(intensity, 1f) * pulse);
            int bannerColor = (a << 24) | 0x888888;

            String topLine   = "☁  THE FOG HAS COME  ☁";
            String bottomLine = "There is no escape";

            int tw = mc.font.width(topLine);
            int bw = mc.font.width(bottomLine);

            // Dark translucent band behind text
            drawFogBand(gfx, screenW, screenH, a);

            gfx.drawString(mc.font, topLine,
                (screenW - tw) / 2, screenH / 2 - 10, bannerColor, false);
            gfx.drawString(mc.font, bottomLine,
                (screenW - bw) / 2, screenH / 2 + 2, (a/2 << 24) | 0x666666, false);
        }
    }

    /** Draws a semi-transparent dark horizontal band across the middle of the screen. */
    private static void drawFogBand(GuiGraphics gfx, int w, int h, int alpha) {
        int bandA = Math.min(alpha / 2, 180);
        int top = h / 2 - 16;
        int bot = h / 2 + 18;
        gfx.fill(0, top, w, bot, (bandA << 24));
    }

    // ─── Fog Colour / Distance ───────────────────────────────────────────────

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float intensity = FogNetworking.ClientFogState.getFogIntensity();
        if (intensity <= 0f) return;

        // Lerp towards a dead, cold grey
        float targetR = 0.35f, targetG = 0.37f, targetB = 0.38f;
        event.setRed  (lerp(event.getRed(),   targetR, intensity));
        event.setGreen(lerp(event.getGreen(), targetG, intensity));
        event.setBlue (lerp(event.getBlue(),  targetB, intensity));
    }

    @SubscribeEvent
    public static void onFogDensity(ViewportEvent.RenderFog event) {
        long remaining = FogNetworking.ClientFogState.getTicksRemaining();
        boolean arrived = FogNetworking.ClientFogState.fogArrived;

        // Subtle pre-arrival haze that grows from 0 to minimal as the deadline nears
        if (!arrived && remaining < FogWorldData.FOG_ARRIVAL_TICKS) {
            float preIntensity = 1f - (float) remaining / (float) FogWorldData.FOG_ARRIVAL_TICKS;
            float start = lerp(event.getFarPlaneDistance(), 4f, preIntensity * 0.3f);
            event.setFogStart(start);
            event.setFogEnd(lerp(event.getFarPlaneDistance(), 30f, preIntensity * 0.5f));
            event.setCanceled(true);
            return;
        }

        if (!arrived) return;

        float intensity = FogNetworking.ClientFogState.getFogIntensity();
        // Dense fog: near plane pushes very close at full intensity
        float fogNear  = lerp(20f, 0.5f, intensity);
        float fogFar   = lerp(80f, 4f,   intensity);
        event.setFogStart(fogNear);
        event.setFogEnd(fogFar);
        event.setCanceled(true);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static String formatCountdown(long ticks) {
        if (ticks <= 0) return "00:00:00";
        // Express as real-time at 20 tps
        long seconds = ticks / 20;
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;

        // Also express in Minecraft days
        long mcDays   = ticks / 24000;
        long mcHours  = (ticks % 24000) / 1000; // approximate

        if (mcDays > 0) {
            return String.format("Day %dd %dh  (%02d:%02d:%02d real)", mcDays, mcHours, h, m, s);
        } else {
            return String.format("%02d:%02d:%02d", h, m, s);
        }
    }
}
