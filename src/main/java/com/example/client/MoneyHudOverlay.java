package com.example.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class MoneyHudOverlay implements IGuiOverlay {
    public static final MoneyHudOverlay INSTANCE = new MoneyHudOverlay();

    private static int lastMoney = -1;
    private static int moneyDiff = 0;
    private static long animStartTime = 0;
    private static final long ANIM_DURATION = 2000;

    @Override
    public void render(net.minecraftforge.client.gui.overlay.ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        int money = EconomyModClient.displayMoney;
        Minecraft client = Minecraft.getInstance();

        if (client.player == null) return;

        if (lastMoney == -1) {
            lastMoney = money;
        }

        if (money != lastMoney) {
            moneyDiff = money - lastMoney;
            animStartTime = System.currentTimeMillis();
            lastMoney = money;
        }

        int width = 90;
        int height = 22;
        int margin = 10;
        int x = screenWidth - width - margin;
        int y = screenHeight - height - 45;

        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF000000);
        graphics.fill(x, y, x + width, y + height, 0xCC2D2D2D);
        graphics.fill(x, y, x + width, y + 1, 0x88FFFFFF);
        graphics.fill(x, y, x + 3, y + height, 0xFF00AA00);

        String moneyStr = "$" + money;
        int textColor = money >= 1000 ? 0xFFFFD700 : 0xFFFFFFFF;
        Component text = Component.literal(moneyStr).withStyle(ChatFormatting.BOLD);
        int textX = x + 10;
        int textY = y + (height - client.font.lineHeight) / 2;
        graphics.drawString(client.font, text, textX + 1, textY + 1, 0x88000000, false);
        graphics.drawString(client.font, text, textX, textY, textColor, false);

        // Animated +/- indicator
        if (moneyDiff != 0 && animStartTime > 0) {
            long elapsed = System.currentTimeMillis() - animStartTime;
            if (elapsed < ANIM_DURATION) {
                float progress = elapsed / (float) ANIM_DURATION;
                int alpha = (int) (255 * (1.0f - progress));
                int offsetY = (int) (-25 * progress);

                if (alpha > 0) {
                    String animText = (moneyDiff > 0 ? "+" : "") + moneyDiff;
                    Component anim = Component.literal(animText).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                    int animX = x + width + 5;
                    int animY = y + offsetY;
                    int color = (alpha << 24) | 0x00FF00;
                    graphics.drawString(client.font, anim, animX, animY, color, false);
                }
            } else {
                moneyDiff = 0;
                animStartTime = 0;
            }
        }
    }
}
