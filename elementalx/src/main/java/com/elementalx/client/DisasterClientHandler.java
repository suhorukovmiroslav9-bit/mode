package com.elementalx.client;

import com.elementalx.disaster.DisasterType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

@Environment(EnvType.CLIENT)
public class DisasterClientHandler {

    public static DisasterType activeDisaster = null;
    public static int activeIntensity = 0;

    // Camera shake state
    public static float shakeIntensity = 0f;
    public static float shakeYaw   = 0f;
    public static float shakePitch = 0f;
    private static int shakeTicks  = 0;

    // Fog/overlay state
    public static float fogDensity     = 0f;
    public static float[] fogColor     = {1f, 1f, 1f, 0f};
    public static boolean darkSky      = false;
    public static int darkSkyTimer     = 0;

    public static void init() {
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> renderHud(drawContext));
    }

    public static void onDisasterStart(DisasterType type, BlockPos center, int intensity) {
        activeDisaster = type;
        activeIntensity = intensity;

        switch (type) {
            case EARTHQUAKE -> {
                startShake(2.0f + intensity, 600 + intensity * 200);
            }
            case SANDSTORM -> {
                fogDensity = 0.05f + intensity * 0.03f;
                fogColor   = new float[]{0.85f, 0.75f, 0.3f, 0.7f};
            }
            case BLIZZARD -> {
                fogDensity = 0.04f + intensity * 0.02f;
                fogColor   = new float[]{0.9f, 0.95f, 1.0f, 0.7f};
            }
            case METEOR_SHOWER -> {
                darkSky      = true;
                darkSkyTimer = 200; // 10 sec dark intro
            }
            case VOLCANO -> {
                fogDensity = 0.03f;
                fogColor   = new float[]{0.5f, 0.2f, 0.1f, 0.5f};
            }
            default -> {}
        }
    }

    public static void onDisasterStop() {
        activeDisaster = null;
        shakeIntensity = 0f;
        fogDensity     = 0f;
        fogColor       = new float[]{1f, 1f, 1f, 0f};
        darkSky        = false;
    }

    /** Called by GameRendererMixin every render tick */
    public static void tickShake() {
        if (shakeIntensity > 0f) {
            double time = System.currentTimeMillis() * 0.01;
            shakeYaw   = (float)(Math.sin(time * 7.3) * shakeIntensity);
            shakePitch = (float)(Math.cos(time * 6.1) * shakeIntensity * 0.7f);
            shakeTicks--;
            if (shakeTicks <= 0) {
                shakeIntensity = 0f;
                shakeYaw       = 0f;
                shakePitch     = 0f;
            }
        }
    }

    public static void startShake(float intensity, int ticks) {
        shakeIntensity = intensity;
        shakeTicks     = ticks;
    }

    private static void renderHud(net.minecraft.client.gui.DrawContext ctx) {
        if (activeDisaster == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        // Render disaster name at top of screen
        String name = "⚠ " + activeDisaster.getDisplayName();
        int w = mc.textRenderer.getWidth(name);
        int x = mc.getWindow().getScaledWidth() / 2 - w / 2;
        int y = 8;

        // Blinking effect
        long time = System.currentTimeMillis();
        if ((time / 500) % 2 == 0) {
            ctx.drawTextWithShadow(mc.textRenderer, name, x, y, 0xFF4444);
        }

        // Overlay tint based on disaster type (drawn as translucent rect)
        if (fogDensity > 0f) {
            int alpha = (int)(fogColor[3] * 80);
            int color = (alpha << 24) |
                        ((int)(fogColor[0] * 255) << 16) |
                        ((int)(fogColor[1] * 255) << 8)  |
                        ((int)(fogColor[2] * 255));
            ctx.fill(0, 0,
                    mc.getWindow().getScaledWidth(),
                    mc.getWindow().getScaledHeight(),
                    color);
        }
    }
}
