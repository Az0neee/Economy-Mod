package com.example.client;

import com.example.EconomyMod;
import com.example.MissionConfig;
import com.example.ModNetworking;
import com.example.TradeConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.text.DecimalFormat;
import java.util.*;

public class MissionScreen extends Screen {
    private int guiWidth, guiHeight, guiLeft, guiTop;
    private int mouseX, mouseY;
    private int scrollOffset = 0;
    private int totalContentHeight = 0;
    private int contentTop, contentHeight;
    private String pendingCancelId = null;
    private int confirmBtnX, confirmBtnY, cancelBtnX, cancelBtnY;

    private static final int CARD_HEIGHT = 52;
    private static final int CARD_SPACING = 3;
    private static final int HEADER_HEIGHT = 12;
    private static final int SECTION_PADDING = 6;

    private List<MissionDefWithProgress> activeMissions = new ArrayList<>();
    private List<MissionDefWithProgress> availableMissions = new ArrayList<>();
    private List<MissionDefWithProgress> completedMissions = new ArrayList<>();

    private static class MissionDefWithProgress {
        MissionConfig.MissionDef def;
        int progress;
        boolean completed;
    }

    public MissionScreen() {
        super(Component.literal("Misiones"));
    }

    @Override
    protected void init() {
        guiWidth = (int) (this.width * 0.8);
        guiHeight = (int) (this.height * 0.85);
        guiLeft = (this.width - guiWidth) / 2;
        guiTop = (this.height - guiHeight) / 2;
        contentTop = guiTop + 40;
        contentHeight = guiHeight - 60;
        scrollOffset = 0;

        this.clearWidgets();
        loadMissions();
        buildPermanentUI();
    }

    public void refresh() {
        this.init();
    }

    private void loadMissions() {
        if (minecraft == null || minecraft.player == null) return;
        UUID playerId = minecraft.player.getUUID();

        List<MissionConfig.MissionDef> daily = MissionConfig.getDailyMissions(playerId);
        List<MissionConfig.MissionDef> activeDefs = MissionConfig.getActiveMissionDefs(playerId);
        Set<String> completedToday = MissionConfig.getCompletedToday(playerId);

        activeMissions.clear();
        availableMissions.clear();
        completedMissions.clear();

        Set<String> activeIds = new HashSet<>();
        for (MissionConfig.MissionDef m : activeDefs) {
            MissionDefWithProgress entry = new MissionDefWithProgress();
            entry.def = m;
            entry.progress = MissionConfig.getActiveMissionProgress(playerId, m.id);
            entry.completed = false;
            activeMissions.add(entry);
            activeIds.add(m.id);
        }

        for (MissionConfig.MissionDef m : daily) {
            if (activeIds.contains(m.id)) continue;
            MissionDefWithProgress entry = new MissionDefWithProgress();
            entry.def = m;
            entry.progress = 0;
            entry.completed = completedToday.contains(m.id);
            if (entry.completed) {
                completedMissions.add(entry);
            } else {
                availableMissions.add(entry);
            }
        }
    }

    private String getEntityDisplayName(String entityId) {
        return MissionConfig.getEntityDisplayName(entityId);
    }

    private String getObjectiveDisplay(MissionConfig.MissionDef m) {
        if (m.type.equals("KILL")) {
            return getEntityDisplayName(m.objective);
        }
        if (m.id.equals("gather_logs")) return "Cualquier tronco";
        if (m.id.equals("gather_wool")) return "Cualquier lana";
        return TradeConfig.formatItemName(m.objective);
    }

    private void buildPermanentUI() {
        this.addRenderableWidget(Button.builder(Component.literal("X"),
            button -> this.onClose())
            .bounds(guiLeft + guiWidth - 30, guiTop + 10, 20, 20)
            .build());

        this.addRenderableWidget(Button.builder(Component.literal("< Tienda"),
            button -> minecraft.setScreen(new TraderScreen()))
            .bounds(guiLeft + 10, guiTop + guiHeight - 25, 70, 20)
            .build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int maxScroll = Math.max(0, totalContentHeight - contentHeight);
        int oldOffset = scrollOffset;
        scrollOffset = (int) Mth.clamp(scrollOffset - (int)amount * 15, 0, maxScroll);
        return scrollOffset != oldOffset;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;

        this.renderBackground(graphics);

        graphics.fill(guiLeft, guiTop, guiLeft + guiWidth, guiTop + guiHeight, 0xCC000000);
        graphics.fill(guiLeft + 2, guiTop + 2, guiLeft + guiWidth - 2, guiTop + guiHeight - 2, 0xCC1A1A1A);
        drawBorder(graphics, guiLeft, guiTop, guiWidth, guiHeight);

        Component title = Component.literal("Misiones diarias").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        int titleX = guiLeft + (guiWidth - this.font.width(title)) / 2;
        graphics.drawString(this.font, title, titleX, guiTop + 10, 0xFFFFFF, false);

        int playerLevel = TradeConfig.getPlayerLevel(minecraft.player.getUUID());
        int xp = TradeConfig.getPlayerXP(minecraft.player.getUUID());
        int xpForNext = TradeConfig.getXPForLevel(playerLevel + 1);

        String levelStr = "Lv " + playerLevel;
        int lvW = font.width(levelStr) + 6;
        graphics.fill(guiLeft + 10, guiTop + 25, guiLeft + 10 + lvW, guiTop + 35, 0xFF3B85FF);
        graphics.drawString(this.font, Component.literal(levelStr).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
            guiLeft + 13, guiTop + 26, 0xFFFFFF, false);

        int barX = guiLeft + 20 + lvW;
        int barY = guiTop + 26;
        int barH = 8;
        int barW = Math.min(150, Math.max(50, guiWidth - barX - 20));
        graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF000000);
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF333333);
        if (xpForNext > 0) {
            int pw = (int) ((float) xp / xpForNext * barW);
            graphics.fill(barX, barY, barX + pw, barY + barH, 0xFF00AA00);
        }
        graphics.drawString(this.font,
            Component.literal(xp + "/" + xpForNext + " XP").withStyle(ChatFormatting.WHITE),
            barX + barW + 5, barY - 1, 0xFFFFFF, false);

        renderMissionCards(graphics);
        renderScrollbar(graphics);

        super.render(graphics, mouseX, mouseY, delta);

        if (pendingCancelId != null) {
            renderCancelConfirmation(graphics);
        }
    }

    private void renderScrollbar(GuiGraphics graphics) {
        int maxScroll = Math.max(0, totalContentHeight - contentHeight);
        if (maxScroll <= 0) return;

        int scrollbarRight = guiLeft + guiWidth - 5;
        int scrollbarLeft = scrollbarRight - 4;
        int scrollbarHeight = contentHeight;
        int scrollbarY = contentTop;

        graphics.fill(scrollbarLeft, scrollbarY, scrollbarRight, scrollbarY + scrollbarHeight, 0x44FFFFFF);

        float ratio = (float) contentHeight / totalContentHeight;
        int handleHeight = (int) (ratio * scrollbarHeight);
        handleHeight = Math.max(8, handleHeight);
        float scrollRatio = (float) scrollOffset / maxScroll;
        int handleY = scrollbarY + (int) (scrollRatio * (scrollbarHeight - handleHeight));

        graphics.fill(scrollbarLeft, handleY, scrollbarRight, handleY + handleHeight, 0xAAFFFFFF);
    }

    private void renderMissionCards(GuiGraphics graphics) {
        boolean hasActive = !activeMissions.isEmpty();
        boolean hasAvailable = !availableMissions.isEmpty();
        boolean hasCompleted = !completedMissions.isEmpty();

        if (!hasActive && !hasAvailable && !hasCompleted) {
            String msg = "No hay misiones disponibles hoy";
            Component empty = Component.literal(msg).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            graphics.drawString(this.font, empty,
                guiLeft + (guiWidth - this.font.width(empty)) / 2,
                contentTop + contentHeight / 2, 0xFFFFFF, false);
            return;
        }

        // Calculate total content height for scroll
        totalContentHeight = 0;
        if (hasActive) {
            totalContentHeight += SECTION_PADDING + HEADER_HEIGHT;
            totalContentHeight += activeMissions.size() * (CARD_HEIGHT + CARD_SPACING) - CARD_SPACING;
        }
        if (hasAvailable) {
            totalContentHeight += SECTION_PADDING + HEADER_HEIGHT;
            totalContentHeight += availableMissions.size() * (CARD_HEIGHT + CARD_SPACING) - CARD_SPACING;
        }
        if (hasCompleted) {
            totalContentHeight += SECTION_PADDING + HEADER_HEIGHT;
            totalContentHeight += completedMissions.size() * (CARD_HEIGHT + CARD_SPACING) - CARD_SPACING;
        }

        int maxScroll = Math.max(0, totalContentHeight - contentHeight);
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

        int currentY = contentTop - scrollOffset;

        if (hasActive) {
            currentY += SECTION_PADDING;
            Component header = Component.literal("Misiones Aceptadas").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            graphics.drawString(this.font, header, guiLeft + 15, currentY, 0xFFFFFF, false);
            currentY += HEADER_HEIGHT;

            for (MissionDefWithProgress entry : activeMissions) {
                if (currentY + CARD_HEIGHT > guiTop + guiHeight - 35) break;
                renderActiveCard(graphics, entry, currentY);
                currentY += CARD_HEIGHT + CARD_SPACING;
            }
        }

        if (hasAvailable) {
            currentY += SECTION_PADDING;
            Component header = Component.literal("Misiones Disponibles").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
            graphics.drawString(this.font, header, guiLeft + 15, currentY, 0xFFFFFF, false);
            currentY += HEADER_HEIGHT;

            for (MissionDefWithProgress entry : availableMissions) {
                if (currentY + CARD_HEIGHT > guiTop + guiHeight - 35) break;
                renderAvailableCard(graphics, entry, currentY);
                currentY += CARD_HEIGHT + CARD_SPACING;
            }
        }

        if (hasCompleted) {
            currentY += SECTION_PADDING;
            Component header = Component.literal("Misiones Completadas").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
            graphics.drawString(this.font, header, guiLeft + 15, currentY, 0xFFFFFF, false);
            currentY += HEADER_HEIGHT;

            for (MissionDefWithProgress entry : completedMissions) {
                if (currentY + CARD_HEIGHT > guiTop + guiHeight - 35) break;
                renderCompletedCard(graphics, entry, currentY);
                currentY += CARD_HEIGHT + CARD_SPACING;
            }
        }
    }

    private void renderActiveCard(GuiGraphics graphics, MissionDefWithProgress entry, int y) {
        MissionConfig.MissionDef m = entry.def;
        boolean canComplete = entry.progress >= m.targetCount;

        int cardColor = canComplete ? 0x442266AA : 0x44333333;
        graphics.fill(guiLeft + 10, y, guiLeft + guiWidth - 10, y + CARD_HEIGHT, cardColor);
        graphics.fill(guiLeft + 10, y, guiLeft + guiWidth - 10, y + 1, 0x44FFD700);

        graphics.drawString(this.font,
            Component.literal(m.description).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
            guiLeft + 15, y + 3, 0xFFFFFF, false);

        String typeText = m.type.equals("GATHER") ? "Entrega" : "Mata";
        String objName = getObjectiveDisplay(m);
        ChatFormatting progressColor = canComplete ? ChatFormatting.GREEN : ChatFormatting.YELLOW;
        graphics.drawString(this.font,
            Component.literal(typeText + ": " + objName + " (" + entry.progress + "/" + m.targetCount + ")")
                .withStyle(progressColor),
            guiLeft + 15, y + 13, 0xFFFFFF, false);

        graphics.drawString(this.font,
            Component.literal("$" + formatMoney(m.moneyReward) + " | " + m.xpReward + " XP")
                .withStyle(ChatFormatting.GREEN),
            guiLeft + 15, y + 22, 0xFFFFFF, false);

        int pBarX = guiLeft + 15, pBarY = y + CARD_HEIGHT - 7, pBarW = guiWidth - 100, pBarH = 4;
        graphics.fill(pBarX - 1, pBarY - 1, pBarX + pBarW + 1, pBarY + pBarH + 1, 0xFF000000);
        graphics.fill(pBarX, pBarY, pBarX + pBarW, pBarY + pBarH, 0xFF333333);
        if (m.targetCount > 0) {
            int pw = (int) ((float) entry.progress / m.targetCount * pBarW);
            int bc = canComplete ? 0xFF00FF00 : 0xFF0088FF;
            graphics.fill(pBarX, pBarY, pBarX + pw, pBarY + pBarH, bc);
        }
    }

    private void renderAvailableCard(GuiGraphics graphics, MissionDefWithProgress entry, int y) {
        MissionConfig.MissionDef m = entry.def;

        graphics.fill(guiLeft + 10, y, guiLeft + guiWidth - 10, y + CARD_HEIGHT, 0x44333333);
        graphics.fill(guiLeft + 10, y, guiLeft + guiWidth - 10, y + 1, 0x44FFD700);

        graphics.drawString(this.font,
            Component.literal(m.description).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
            guiLeft + 15, y + 3, 0xFFFFFF, false);

        String objName = getObjectiveDisplay(m);
        graphics.drawString(this.font,
            Component.literal("Entrega: " + objName + " (" + m.targetCount + ")").withStyle(ChatFormatting.YELLOW),
            guiLeft + 15, y + 13, 0xFFFFFF, false);

        graphics.drawString(this.font,
            Component.literal("$" + formatMoney(m.moneyReward) + " | " + m.xpReward + " XP")
                .withStyle(ChatFormatting.GREEN),
            guiLeft + 15, y + 22, 0xFFFFFF, false);
    }

    private void renderCompletedCard(GuiGraphics graphics, MissionDefWithProgress entry, int y) {
        MissionConfig.MissionDef m = entry.def;

        graphics.fill(guiLeft + 10, y, guiLeft + guiWidth - 10, y + CARD_HEIGHT, 0x44224422);
        graphics.fill(guiLeft + 10, y, guiLeft + guiWidth - 10, y + 1, 0x4400FF00);

        graphics.drawString(this.font,
            Component.literal(m.description).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
            guiLeft + 15, y + 3, 0xFFFFFF, false);

        String objName = getObjectiveDisplay(m);
        graphics.drawString(this.font,
            Component.literal("Entrega: " + objName).withStyle(ChatFormatting.GREEN),
            guiLeft + 15, y + 13, 0xFFFFFF, false);

        graphics.drawString(this.font,
            Component.literal("Completada - Recompensa recibida").withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC),
            guiLeft + 15, y + 22, 0xFFFFFF, false);
    }

    private void drawBorder(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + 3, y + 3, 0xFFFFD700);
        graphics.fill(x + w - 3, y, x + w, y + 3, 0xFFFFD700);
        graphics.fill(x, y + h - 3, x + 3, y + h, 0xFFFFD700);
        graphics.fill(x + w - 3, y + h - 3, x + w, y + h, 0xFFFFD700);
    }

    private String formatMoney(int amount) {
        DecimalFormat formatter = new DecimalFormat("#,###");
        return formatter.format(amount);
    }

    private void renderCancelConfirmation(GuiGraphics graphics) {
        String missionDesc = "";
        for (MissionDefWithProgress entry : activeMissions) {
            if (entry.def.id.equals(pendingCancelId)) {
                missionDesc = entry.def.description;
                break;
            }
        }

        graphics.fill(0, 0, width, height, 0xAA000000);

        int dialogW = Math.min(300, width - 40);
        int dialogH = 120;
        int dialogX = (width - dialogW) / 2;
        int dialogY = (height - dialogH) / 2;

        graphics.fill(dialogX, dialogY, dialogX + dialogW, dialogY + dialogH, 0xFF333333);
        graphics.fill(dialogX, dialogY, dialogX + 2, dialogY + dialogH, 0xFFFFD700);
        graphics.fill(dialogX + dialogW - 2, dialogY, dialogX + dialogW, dialogY + dialogH, 0xFFFFD700);
        graphics.fill(dialogX, dialogY, dialogX + dialogW, dialogY + 2, 0xFFFFD700);
        graphics.fill(dialogX, dialogY + dialogH - 2, dialogX + dialogW, dialogY + dialogH, 0xFFFFD700);

        Component title = Component.literal("Cancelar misión").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        graphics.drawString(this.font, title,
            dialogX + (dialogW - this.font.width(title)) / 2,
            dialogY + 10, 0xFFFFFF, false);

        graphics.drawString(this.font,
            Component.literal(missionDesc).withStyle(ChatFormatting.YELLOW),
            dialogX + 15, dialogY + 30, 0xFFFFFF, false);

        Component confirmText = Component.literal("¿Estás seguro de que deseas cancelar esta misión?");
        graphics.drawString(this.font, confirmText,
            dialogX + 15, dialogY + 48, 0xCCCCCC, false);

        int btnY = dialogY + dialogH - 30;
        int btnW = 80;
        confirmBtnX = dialogX + dialogW / 2 - btnW - 10;
        cancelBtnX = dialogX + dialogW / 2 + 10;
        confirmBtnY = btnY;
        cancelBtnY = btnY;

        graphics.fill(confirmBtnX, btnY, confirmBtnX + btnW, btnY + 20, 0xFF006600);
        graphics.drawString(this.font,
            Component.literal("Confirmar").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
            confirmBtnX + (btnW - this.font.width("Confirmar")) / 2,
            btnY + 6, 0xFFFFFF, false);

        graphics.fill(cancelBtnX, btnY, cancelBtnX + btnW, btnY + 20, 0xFF660000);
        graphics.drawString(this.font,
            Component.literal("Cancelar").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
            cancelBtnX + (btnW - this.font.width("Cancelar")) / 2,
            btnY + 6, 0xFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (pendingCancelId != null) {
            if (button == 0) {
                if (mouseX >= confirmBtnX && mouseX <= confirmBtnX + 80 &&
                    mouseY >= confirmBtnY && mouseY <= confirmBtnY + 20) {
                    ModNetworking.INSTANCE.sendToServer(new ModNetworking.CancelMissionPacket(pendingCancelId));
                    pendingCancelId = null;
                    this.refresh();
                    return true;
                }
                if (mouseX >= cancelBtnX && mouseX <= cancelBtnX + 80 &&
                    mouseY >= cancelBtnY && mouseY <= cancelBtnY + 20) {
                    pendingCancelId = null;
                    return true;
                }
                pendingCancelId = null;
                return true;
            }
            return true;
        }

        // Check for mission card clicks based on scroll offset
        int currentY = contentTop - scrollOffset;

        boolean hasActive = !activeMissions.isEmpty();
        boolean hasAvailable = !availableMissions.isEmpty();

        if (hasActive) {
            currentY += SECTION_PADDING;
            currentY += HEADER_HEIGHT;
            for (MissionDefWithProgress entry : activeMissions) {
                if (currentY + CARD_HEIGHT > guiTop + guiHeight - 35) break;
                int btnX = guiLeft + guiWidth - 85;
                boolean canComplete = entry.progress >= entry.def.targetCount;

                // Check "Completar" button
                if (canComplete && isInRect(mouseX, mouseY, btnX, currentY + 4, 70, 20)) {
                    ModNetworking.INSTANCE.sendToServer(new ModNetworking.CompleteMissionPacket(entry.def.id));
                    this.refresh();
                    return true;
                }

                // Check "Depositar" button
                if (!canComplete && entry.def.type.equals("GATHER") &&
                    isInRect(mouseX, mouseY, btnX, currentY + 4, 70, 20)) {
                    ModNetworking.INSTANCE.sendToServer(new ModNetworking.DepositItemsPacket(entry.def.id));
                    return true;
                }

                // Check "Cancelar" button
                if (isInRect(mouseX, mouseY, btnX, currentY + 26, 70, 20)) {
                    pendingCancelId = entry.def.id;
                    return true;
                }

                currentY += CARD_HEIGHT + CARD_SPACING;
            }
        }

        if (hasAvailable) {
            currentY += SECTION_PADDING;
            currentY += HEADER_HEIGHT;
            for (MissionDefWithProgress entry : availableMissions) {
                if (currentY + CARD_HEIGHT > guiTop + guiHeight - 35) break;
                int btnX = guiLeft + guiWidth - 85;

                // Check "Aceptar" button
                if (isInRect(mouseX, mouseY, btnX, currentY + 14, 70, 22)) {
                    ModNetworking.INSTANCE.sendToServer(new ModNetworking.AcceptMissionPacket(entry.def.id));
                    return true;
                }

                currentY += CARD_HEIGHT + CARD_SPACING;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isInRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
