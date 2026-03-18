package com.elementalx.client.screen;

import com.elementalx.disaster.DisasterType;
import com.elementalx.network.ModPackets;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

@Environment(EnvType.CLIENT)
public class TomeScreen extends Screen {

    private static final int BACKGROUND_COLOR = 0xDD1A0A00;
    private static final int TITLE_COLOR       = 0xFFE8C87A;
    private static final int BORDER_COLOR      = 0xFFB8860B;

    private int selectedTab  = 0; // 0=invoke, 1=timer, 2=intensity
    private int intensity    = 1; // 0=easy, 1=normal, 2=hell
    private int timerMinutes = 0; // 0=off

    private static final String[] TIMER_LABELS    = {"Выкл", "5 мин", "10 мин", "15 мин", "30 мин"};
    private static final int[]    TIMER_VALUES     = {0, 5, 10, 15, 30};
    private int timerIndex = 0;

    private static final String[] INTENSITY_LABELS = {"Легко", "Средне", "Адски"};

    public TomeScreen() {
        super(Text.literal("Книга Стихий"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;
        int panelW = 300, panelH = 220;
        int panelX = cx - panelW / 2;
        int panelY = cy - panelH / 2;

        // Tab buttons
        String[] tabs = {"⚡ Вызов", "⏱ Таймер", "🔥 Сила"};
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            addDrawableChild(ButtonWidget.builder(Text.literal(tabs[i]), btn -> {
                selectedTab = idx;
                clearAndInit();
            }).dimensions(panelX + 10 + i * 98, panelY + 20, 90, 16).build());
        }

        if (selectedTab == 0) {
            // Disaster buttons grid
            DisasterType[] types = DisasterType.values();
            for (int i = 0; i < types.length; i++) {
                final DisasterType type = types[i];
                int col = i % 2;
                int row = i / 2;
                addDrawableChild(ButtonWidget.builder(
                        Text.literal(getIcon(type) + " " + type.getDisplayName()),
                        btn -> triggerDisaster(type)
                ).dimensions(panelX + 10 + col * 145, panelY + 48 + row * 28, 135, 22).build());
            }
        } else if (selectedTab == 1) {
            // Timer buttons
            for (int i = 0; i < TIMER_LABELS.length; i++) {
                final int idx = i;
                addDrawableChild(ButtonWidget.builder(Text.literal(TIMER_LABELS[i]), btn -> {
                    timerIndex = idx;
                    ModPackets.sendSetTimer(TIMER_VALUES[idx]);
                }).dimensions(panelX + 10 + i * 58, panelY + 70, 50, 20).build());
            }
        } else if (selectedTab == 2) {
            // Intensity buttons
            for (int i = 0; i < INTENSITY_LABELS.length; i++) {
                final int idx = i;
                int color = idx == 0 ? 0x55FF55 : (idx == 1 ? 0xFFAA00 : 0xFF4444);
                addDrawableChild(ButtonWidget.builder(Text.literal(INTENSITY_LABELS[i]), btn -> {
                    intensity = idx;
                }).dimensions(panelX + 30 + i * 80, panelY + 80, 70, 24).build());
            }
        }

        // Close button
        addDrawableChild(ButtonWidget.builder(Text.literal("✕ Закрыть"), btn -> close())
                .dimensions(panelX + panelW - 70, panelY + panelH - 24, 62, 16).build());

        // Stop all button
        addDrawableChild(ButtonWidget.builder(Text.literal("⏹ Стоп"), btn -> ModPackets.sendStop())
                .dimensions(panelX + 8, panelY + panelH - 24, 62, 16).build());
    }

    private void triggerDisaster(DisasterType type) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        BlockPos pos = mc.player.getBlockPos();
        ModPackets.sendTrigger(type, pos, intensity, 80);
        close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);

        int cx = width / 2;
        int cy = height / 2;
        int panelW = 300, panelH = 220;
        int panelX = cx - panelW / 2;
        int panelY = cy - panelH / 2;

        // Background panel
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, BACKGROUND_COLOR);
        // Border
        ctx.drawBorder(panelX, panelY, panelW, panelH, BORDER_COLOR);

        // Title
        String title = "✦ КНИГА СТИХИЙ ✦";
        ctx.drawCenteredTextWithShadow(textRenderer, title, cx, panelY + 6, TITLE_COLOR);

        // Tab content label
        if (selectedTab == 0) {
            ctx.drawTextWithShadow(textRenderer, "§eВыберите стихийное бедствие:", panelX + 12, panelY + 42, 0xFFFFFF);
        } else if (selectedTab == 1) {
            ctx.drawTextWithShadow(textRenderer, "§eАвто-таймер между бедствиями:", panelX + 12, panelY + 55, 0xFFFFFF);
            ctx.drawTextWithShadow(textRenderer, "§7Текущий: §a" + TIMER_LABELS[timerIndex], panelX + 12, panelY + 100, 0xFFFFFF);
        } else if (selectedTab == 2) {
            ctx.drawTextWithShadow(textRenderer, "§eИнтенсивность бедствий:", panelX + 12, panelY + 60, 0xFFFFFF);
            ctx.drawTextWithShadow(textRenderer, "§7Текущая: §c" + INTENSITY_LABELS[intensity], panelX + 12, panelY + 120, 0xFFFFFF);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private String getIcon(DisasterType type) {
        return switch (type) {
            case EARTHQUAKE    -> "🌍";
            case FOREST_FIRE   -> "🔥";
            case TORNADO       -> "🌪";
            case FLOOD         -> "🌊";
            case METEOR_SHOWER -> "☄";
            case VOLCANO       -> "🌋";
            case SANDSTORM     -> "🏜";
            case MAGNETIC_STORM-> "⚡";
            case DROUGHT       -> "☀";
            case BLIZZARD      -> "❄";
        };
    }

    @Override
    public boolean shouldPause() { return false; }
}
