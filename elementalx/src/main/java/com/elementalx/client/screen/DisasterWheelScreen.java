package com.elementalx.client.screen;

import com.elementalx.disaster.DisasterType;
import com.elementalx.network.ModPackets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

@Environment(EnvType.CLIENT)
public class DisasterWheelScreen extends Screen {

    private static final DisasterType[] TYPES = DisasterType.values();
    private static final int   SEGMENTS      = TYPES.length;
    private static final float TWO_PI        = (float)(Math.PI * 2);

    private int hoveredSegment = -1;
    private int intensity      = 1;

    public DisasterWheelScreen() {
        super(Text.literal("Жезл Катаклизмов"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int cx = width / 2;
        int cy = height / 2;
        int outerR = 120;
        int innerR = 35;

        // Dark overlay
        ctx.fill(0, 0, width, height, 0xAA000000);

        // Calculate hovered segment from mouse angle
        double angle = Math.atan2(mouseY - cy, mouseX - cx);
        double dist  = Math.sqrt((mouseX - cx) * (double)(mouseX - cx) + (mouseY - cy) * (double)(mouseY - cy));
        if (dist > innerR && dist < outerR + 20) {
            double normalized = (angle + Math.PI) / TWO_PI; // 0-1
            hoveredSegment = (int)(normalized * SEGMENTS) % SEGMENTS;
        } else {
            hoveredSegment = -1;
        }

        // Draw segments
        for (int i = 0; i < SEGMENTS; i++) {
            float startAngle = (float)(i * TWO_PI / SEGMENTS) - (float)Math.PI;
            float endAngle   = (float)((i + 1) * TWO_PI / SEGMENTS) - (float)Math.PI;
            float midAngle   = (startAngle + endAngle) / 2f;

            boolean hovered = (i == hoveredSegment);
            int bgColor = hovered ? 0xCCFF6600 : 0xCC331100;

            // Draw arc segment as filled triangle fan approximation
            drawSegment(ctx, cx, cy, innerR, outerR, startAngle, endAngle, bgColor);

            // Icon and label
            float labelR = (innerR + outerR) / 2f;
            int lx = (int)(cx + Math.cos(midAngle) * labelR);
            int ly = (int)(cy + Math.sin(midAngle) * labelR);
            String label = getShortName(TYPES[i]);
            ctx.drawCenteredTextWithShadow(textRenderer, label,
                    lx, ly - 4, hovered ? 0xFFFFFF00 : 0xFFDDDDDD);
        }

        // Center circle
        ctx.fill(cx - innerR, cy - innerR, cx + innerR, cy + innerR, 0xFF220000);
        ctx.drawCenteredTextWithShadow(textRenderer,
                "§6Жезл§r", cx, cy - 5, 0xFFFFAA00);

        // Hovered name at bottom
        if (hoveredSegment >= 0) {
            String name = "➤ " + TYPES[hoveredSegment].getDisplayName();
            ctx.drawCenteredTextWithShadow(textRenderer, name, cx, cy + outerR + 20, 0xFFFF6600);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawSegment(DrawContext ctx, int cx, int cy,
                              int inner, int outer,
                              float startA, float endA, int color) {
        int steps = 8;
        for (int s = 0; s < steps; s++) {
            float a0 = startA + (endA - startA) * s / steps;
            float a1 = startA + (endA - startA) * (s + 1) / steps;

            int ix0 = (int)(cx + Math.cos(a0) * inner);
            int iy0 = (int)(cy + Math.sin(a0) * inner);
            int ox0 = (int)(cx + Math.cos(a0) * outer);
            int oy0 = (int)(cy + Math.sin(a0) * outer);
            int ix1 = (int)(cx + Math.cos(a1) * inner);
            int iy1 = (int)(cy + Math.sin(a1) * inner);
            int ox1 = (int)(cx + Math.cos(a1) * outer);
            int oy1 = (int)(cy + Math.sin(a1) * outer);

            // Two triangles per step
            ctx.fill(Math.min(ix0, ox0), Math.min(iy0, oy0),
                     Math.max(ix0, ox0) + 1, Math.max(iy0, oy0) + 1, color);
            ctx.fill(Math.min(ix1, ox1), Math.min(iy1, oy1),
                     Math.max(ix1, ox1) + 1, Math.max(iy1, oy1) + 1, color);
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && hoveredSegment >= 0) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                BlockPos pos = mc.player.getBlockPos();
                ModPackets.sendTrigger(TYPES[hoveredSegment], pos, intensity, 80);
                close();
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private String getShortName(DisasterType type) {
        return switch (type) {
            case EARTHQUAKE    -> "Земл.\nтрясение";
            case FOREST_FIRE   -> "Пожар";
            case TORNADO       -> "Торнадо";
            case FLOOD         -> "Цунами";
            case METEOR_SHOWER -> "Метео-\nриты";
            case VOLCANO       -> "Вулкан";
            case SANDSTORM     -> "Буря";
            case MAGNETIC_STORM-> "Магн.\nбуря";
            case DROUGHT       -> "Засуха";
            case BLIZZARD      -> "Ледник";
        };
    }

    @Override
    public boolean shouldPause() { return false; }
}
