package com.example.client;

import com.example.EconomyMod;
import com.example.ModNetworking;
import com.example.TradeConfig;
import com.example.TradeConfig.TradeEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.DecimalFormat;
import java.util.*;

public class TraderScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("economymod-client");
    private int guiWidth, guiHeight, guiLeft, guiTop;
    private Map<Integer, List<TradeEntry>> dailyTradesByLevel;
    private List<Integer> levelList;
    private int selectedTradeIndex = -1;
    private int mouseX, mouseY;
    private int buyQuantity = 1;
    private EditBox quantityField;
    private int scrollOffset = 0;
    private static final int VISIBLE_TRADES = 5;
    private Button buyButton;
    private boolean firstOpen = true;

    public TraderScreen() {
        super(Component.literal("Economy Trader"));
    }

    @Override
    protected void init() {
        guiWidth = (int) (this.width * 0.8);
        guiHeight = (int) (this.height * 0.8);
        guiLeft = (this.width - guiWidth) / 2;
        guiTop = (this.height - guiHeight) / 2;

        dailyTradesByLevel = new LinkedHashMap<>();
        levelList = new ArrayList<>();
        int playerLevel = TradeConfig.getPlayerLevel(minecraft.player.getUUID());

        for (int level = 0; level <= playerLevel + 1; level++) {
            List<TradeEntry> daily = TradeConfig.getDailyTradesForLevel(level);
            if (!daily.isEmpty()) {
                dailyTradesByLevel.put(level, daily);
                levelList.add(level);
            }
        }

        if (firstOpen) {
            firstOpen = false;
            scrollOffset = calculateScrollOffsetForLevel(playerLevel);
        }

        this.clearWidgets();

        int closeSize = 20;
        int closeX = guiLeft + guiWidth - closeSize - 10;
        int closeY = guiTop + 10;
        this.addRenderableWidget(Button.builder(Component.literal("X"),
            button -> this.onClose())
            .bounds(closeX, closeY, closeSize, closeSize)
            .build());

        if (playerLevel >= 1 && guiWidth > 350) {
            int moneyBoxWidth = 120;
            int misionesBtnWidth = 70;
            int misionesBtnX = guiLeft + guiWidth - moneyBoxWidth - 10 - 8 - misionesBtnWidth;
            int misionesBtnY = guiTop + 8;
            this.addRenderableWidget(Button.builder(Component.literal("Misiones"),
                button -> minecraft.setScreen(new MissionScreen()))
                .bounds(misionesBtnX, misionesBtnY, misionesBtnWidth, 25)
                .build());
        }

        int rightX = guiLeft + guiWidth / 2 + 15;
        int priceY = guiTop + guiHeight - 150;

        if (selectedTradeIndex >= 0) {
            TradeEntry trade = getTradeByFlatIndex(selectedTradeIndex);
            if (trade != null) {
                int tradeLevel = getLevelForTrade(trade);
                boolean canBuy = playerLevel >= trade.requiredLevel;

                if (trade.kitItems != null) {
                    canBuy = canBuy && !TradeConfig.hasKitBeenPurchased(minecraft.player.getUUID());
                }

                if (trade.kitItems == null && canBuy) {
                    int qtyFieldX = rightX + 195;
                    int qtyFieldY = priceY + 15;
                    quantityField = new EditBox(this.font, qtyFieldX, qtyFieldY, 40, 15, Component.literal(""));
                    quantityField.setValue(String.valueOf(buyQuantity));
                    quantityField.setMaxLength(2);
                    this.addRenderableWidget(quantityField);
                }

                int currentQty = buyQuantity;
                int totalPrice = trade.price * currentQty;

                String buyText;
                if (trade.kitItems != null && TradeConfig.hasKitBeenPurchased(minecraft.player.getUUID())) {
                    buyText = "Ya comprado";
                    canBuy = false;
                } else {
                    buyText = "Comprar " + currentQty + "x ($" + formatMoney(totalPrice) + ")";
                }

                buyButton = Button.builder(Component.literal(buyText),
                    button -> {
                        int finalQty = 1;
                        if (quantityField != null && trade.kitItems == null) {
                            try {
                                String text = quantityField.getValue().trim();
                                if (!text.isEmpty()) {
                                    int parsed = Integer.parseInt(text);
                                    if (parsed > 0 && parsed <= 64) {
                                        finalQty = parsed;
                                    }
                                }
                            } catch (NumberFormatException e) {}
                        }
                        int lvl = getLevelForTrade(trade);
                        int idx = dailyTradesByLevel.get(lvl).indexOf(trade);
                        ModNetworking.INSTANCE.sendToServer(new ModNetworking.BuyItemPacket(lvl, idx, finalQty));
                        this.init();
                    })
                    .bounds(guiLeft + guiWidth / 2 + 20, guiTop + guiHeight - 60, guiWidth / 2 - 40, 40)
                    .build();

                buyButton.active = canBuy;
                this.addRenderableWidget(buyButton);
            }
        }
    }

    private TradeEntry getTradeByFlatIndex(int flatIndex) {
        int currentIndex = 0;
        for (int level : levelList) {
            List<TradeEntry> trades = dailyTradesByLevel.get(level);
            if (flatIndex < currentIndex + trades.size()) {
                return trades.get(flatIndex - currentIndex);
            }
            currentIndex += trades.size();
        }
        return null;
    }

    private int getLevelForTrade(TradeEntry trade) {
        for (int level : levelList) {
            if (dailyTradesByLevel.get(level).contains(trade)) {
                return level;
            }
        }
        return 0;
    }

    private int calculateScrollOffsetForLevel(int targetLevel) {
        int itemHeight = 62;
        int levelHeaderHeight = 25;
        int currentIndex = 0;
        for (int level : levelList) {
            currentIndex += levelHeaderHeight;
            if (level == targetLevel) {
                int startY = 65;
                return Math.max(0, (currentIndex - startY) / itemHeight);
            }
            currentIndex += dailyTradesByLevel.get(level).size() * itemHeight;
        }
        return 0;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;

        if (quantityField != null) {
            try {
                String text = quantityField.getValue().trim();
                if (!text.isEmpty()) {
                    int parsed = Integer.parseInt(text);
                    if (parsed > 0 && parsed <= 64) {
                        buyQuantity = parsed;
                    }
                }
            } catch (NumberFormatException e) {}
        }

        if (buyButton != null && selectedTradeIndex >= 0) {
            TradeEntry trade = getTradeByFlatIndex(selectedTradeIndex);
            if (trade != null && (trade.kitItems == null || !TradeConfig.hasKitBeenPurchased(minecraft.player.getUUID()))) {
                int totalPrice = trade.price * buyQuantity;
                String buyText = "Comprar " + buyQuantity + "x ($" + formatMoney(totalPrice) + ")";
                buyButton.setMessage(Component.literal(buyText));
            }
        }

        this.renderBackground(graphics);

        graphics.fill(guiLeft, guiTop, guiLeft + guiWidth, guiTop + guiHeight, 0xCC000000);
        graphics.fill(guiLeft + 2, guiTop + 2, guiLeft + guiWidth - 2, guiTop + guiHeight - 2, 0xCC1A1A1A);
        drawBorder(graphics, guiLeft, guiTop, guiWidth, guiHeight);

        int separatorX = guiLeft + guiWidth / 2;
        graphics.fill(separatorX, guiTop + 50, separatorX + 1, guiTop + guiHeight - 5, 0xFFAAAAAA);

        graphics.fill(guiLeft + 5, guiTop + 50, guiLeft + guiWidth / 2 - 5, guiTop + guiHeight - 5, 0x66161616);
        graphics.fill(guiLeft + guiWidth / 2 + 5, guiTop + 50, guiLeft + guiWidth - 5, guiTop + guiHeight - 5, 0x66161616);

        Component title = Component.literal("Tienda del Trader").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        int titleX = guiLeft + (guiWidth - this.font.width(title)) / 2;
        graphics.drawString(this.font, title, titleX, guiTop + 15, 0xFFFFFF, false);

        int moneyBoxWidth = 120;
        int moneyBoxHeight = 25;
        int moneyBoxX = guiLeft + guiWidth - moneyBoxWidth - 10;
        int moneyBoxY = guiTop + 8;
        graphics.fill(moneyBoxX - 1, moneyBoxY - 1, moneyBoxX + moneyBoxWidth + 1, moneyBoxY + moneyBoxHeight + 1, 0xFF000000);
        graphics.fill(moneyBoxX, moneyBoxY, moneyBoxX + moneyBoxWidth, moneyBoxY + moneyBoxHeight, 0x66000000);
        graphics.fill(moneyBoxX, moneyBoxY, moneyBoxX + moneyBoxWidth, moneyBoxY + 1, 0x88FFFFFF);
        String moneyStr = formatMoney(EconomyModClient.displayMoney);
        Component moneyText = Component.literal("$" + moneyStr).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
        graphics.drawString(this.font, moneyText, moneyBoxX + 10, moneyBoxY + 8, 0xFFFFFF, false);

        int playerLevel = TradeConfig.getPlayerLevel(minecraft.player.getUUID());
        drawLevelBadge(graphics, guiLeft + 15, guiTop + 30, playerLevel);

        int xp = TradeConfig.getPlayerXP(minecraft.player.getUUID());
        int xpForNext = TradeConfig.getXPForLevel(playerLevel + 1);
        int leftPanelContentW = guiWidth / 2 - 25;
        int barMaxWidth = leftPanelContentW - 60;
        int barWidth = Math.min(180, Math.max(50, barMaxWidth));
        int barHeight = 10;
        int barX = guiLeft + 65;
        int barY = guiTop + 32;
        graphics.fill(barX - 1, barY - 1, barX + barWidth + 1, barY + barHeight + 1, 0xFF000000);
        graphics.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF333333);
        int progressWidth = (int) ((float) xp / xpForNext * barWidth);
        if (progressWidth > 0) {
            graphics.fill(barX, barY, barX + progressWidth, barY + barHeight, 0xFF00AA00);
            if (progressWidth > 2) {
                graphics.fill(barX, barY, barX + progressWidth, barY + 1, 0x88FFFFFF);
            }
        }
        Component xpText = Component.literal(xp + "/" + xpForNext + " XP").withStyle(ChatFormatting.WHITE);
        graphics.drawString(this.font, xpText, barX + barWidth + 5, barY - 1, 0xFFFFFF, false);

        renderTradeItems(graphics, playerLevel);

        if (selectedTradeIndex >= 0) {
            TradeEntry trade = getTradeByFlatIndex(selectedTradeIndex);
            if (trade != null) {
                renderTradeDetails(graphics, trade, playerLevel);
            }
        }

        super.render(graphics, mouseX, mouseY, delta);
    }

    private String formatMoney(int amount) {
        DecimalFormat formatter = new DecimalFormat("#,###");
        return formatter.format(amount);
    }

    private void drawBorder(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + 3, y + 3, 0xFFFFD700);
        graphics.fill(x + w - 3, y, x + w, y + 3, 0xFFFFD700);
        graphics.fill(x, y + h - 3, x + 3, y + h, 0xFFFFD700);
        graphics.fill(x + w - 3, y + h - 3, x + w, y + h, 0xFFFFD700);
    }

    private void drawLevelBadge(GuiGraphics graphics, int x, int y, int level) {
        String levelStr = "Lv " + level;
        int w = font.width(levelStr) + 6;
        graphics.fill(x - 1, y - 1, x + w + 1, y + 11, 0xFF000000);
        graphics.fill(x, y, x + w, y + 10, 0xFF3B85FF);
        Component levelText = Component.literal(levelStr).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
        graphics.drawString(this.font, levelText, x + 3, y + 1, 0xFFFFFF, false);
    }

    private void renderTradeItems(GuiGraphics graphics, int playerLevel) {
        int startY = guiTop + 65;
        int spacing = 62;
        int levelHeaderH = 25;
        int visibleAreaHeight = VISIBLE_TRADES * spacing;

        int totalContentHeight = 0;
        for (int level : levelList) {
            totalContentHeight += levelHeaderH;
            totalContentHeight += dailyTradesByLevel.get(level).size() * spacing;
        }

        int maxScroll = Math.max(0, (totalContentHeight - visibleAreaHeight) / spacing);
        scrollOffset = Math.min(scrollOffset, maxScroll);

        int scissorX = guiLeft + 5;
        int scissorY = guiTop + 65;
        int scissorW = guiWidth / 2 - 10;
        int scissorH = guiHeight - 70;
        graphics.enableScissor(scissorX, scissorY, scissorX + scissorW, scissorY + scissorH);

        int currentY = startY - scrollOffset * spacing;
        int flatIndex = 0;

        for (int level : levelList) {
            List<TradeEntry> trades = dailyTradesByLevel.get(level);

            if (currentY + levelHeaderH >= startY && currentY <= startY + visibleAreaHeight) {
                int headerAlpha = (level == playerLevel) ? 0x66 : 0x44;
                graphics.fill(guiLeft + 8, currentY, guiLeft + guiWidth / 2 - 8, currentY + levelHeaderH - 2, headerAlpha + 0x888888);
                Component levelHeader = Component.literal("Nivel " + level).withStyle(
                    (level == playerLevel) ? ChatFormatting.GOLD : ChatFormatting.YELLOW, ChatFormatting.BOLD);
                graphics.drawString(this.font, levelHeader, guiLeft + 20, currentY + 8, 0xFFFFFF, false);
            }
            currentY += levelHeaderH;

            for (int i = 0; i < trades.size(); i++) {
                TradeEntry trade = trades.get(i);

                if (currentY + spacing < startY || currentY > startY + visibleAreaHeight) {
                    currentY += spacing;
                    flatIndex++;
                    continue;
                }

                int y = currentY;
                boolean isLocked = playerLevel < trade.requiredLevel;
                boolean isKitPurchased = trade.kitItems != null && TradeConfig.hasKitBeenPurchased(minecraft.player.getUUID());

                if (flatIndex == selectedTradeIndex && !isLocked && !isKitPurchased) {
                    graphics.fill(guiLeft + 8, y - 2, guiLeft + guiWidth / 2 - 8, y + 58, 0x44FFD700);
                }

                if (!isLocked && !isKitPurchased && isPointWithinBounds(guiLeft + 8, y - 2, guiWidth / 2 - 16, 60)) {
                    graphics.fill(guiLeft + 8, y - 2, guiLeft + guiWidth / 2 - 8, y + 58, 0x22FFFFFF);
                }

                ItemStack stack;
                if (trade.kitItems != null) {
                    stack = new ItemStack(TradeConfig.getItemFromId("minecraft:chest"));
                } else {
                    stack = new ItemStack(TradeConfig.getItemFromId(trade.item));
                }

                int itemX = guiLeft + 12;
                int itemY = y + 8;
                int scale = (!isLocked && flatIndex == selectedTradeIndex && !isKitPurchased) ? 3 : 2;
                var pose = graphics.pose();
                pose.pushPose();
                pose.scale(scale, scale, 1.0f);
                graphics.renderItem(stack, (int)(itemX / (float)scale), (int)(itemY / (float)scale));
                pose.popPose();

                if (isLocked || isKitPurchased) {
                    graphics.fill(guiLeft + 8, y - 2, guiLeft + guiWidth / 2 - 8, y + 58, 0x88000000);
                }

                String itemName = trade.kitItems != null ? "Kit Inicial" : TradeConfig.formatItemName(trade.item);
                Component nameText = Component.literal(itemName).withStyle(
                    (isLocked || isKitPurchased) ? ChatFormatting.DARK_GRAY : ChatFormatting.WHITE, ChatFormatting.BOLD);
                graphics.drawString(this.font, nameText, guiLeft + 80, y + 10,
                    (isLocked || isKitPurchased) ? 0xFF555555 : 0xFFFFFF, false);

                if (trade.description != null && !trade.description.isEmpty()) {
                    String desc = trade.description.length() > 30 ? trade.description.substring(0, 27) + "..." : trade.description;
                    graphics.drawString(this.font, Component.literal(desc).withStyle(
                        (isLocked || isKitPurchased) ? ChatFormatting.DARK_GRAY : ChatFormatting.GRAY),
                        guiLeft + 80, y + 24, (isLocked || isKitPurchased) ? 0xFF555555 : 0xFFFFFF, false);
                }

                String priceStr = formatMoney(trade.price);
                int leftPanelSpace = guiWidth / 2 - 90;
                int priceBoxW = Math.min(120, Math.max(60, leftPanelSpace - 55));
                graphics.fill(guiLeft + 80, y + 42, guiLeft + 80 + priceBoxW, y + 55,
                    (isLocked || isKitPurchased) ? 0x44666666 : 0x4400AA00);
                graphics.fill(guiLeft + 80, y + 42, guiLeft + 80 + priceBoxW, y + 43,
                    (isLocked || isKitPurchased) ? 0x88666666 : 0x88FFFFFF);
                Component priceText = Component.literal("$" + priceStr).withStyle(
                    (isLocked || isKitPurchased) ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN, ChatFormatting.BOLD);
                graphics.drawString(this.font, priceText, guiLeft + 83, y + 45,
                    (isLocked || isKitPurchased) ? 0xFF555555 : 0xFFFFFF, false);

                if (trade.stock > 0) {
                    int stock = TradeConfig.getStockForTrade(trade, getLevelForTrade(trade));
                    Component stockText = Component.literal("Stock: " + stock).withStyle(ChatFormatting.AQUA);
                    int stockX = guiLeft + 80 + priceBoxW + 5;
                    if (stockX + 50 < guiLeft + guiWidth / 2) {
                        graphics.drawString(this.font, stockText, stockX, y + 45, 0xFFFFFF, false);
                    }
                }

                if (isKitPurchased) {
                    Component purchased = Component.literal("Ya comprado").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC);
                    graphics.drawString(this.font, purchased, guiLeft + 80, y + 58, 0xFFFFFF, false);
                }

                currentY += spacing;
                flatIndex++;
            }
        }

        graphics.disableScissor();

        if (maxScroll > 0) {
            int scrollbarX = guiLeft + guiWidth / 2 - 12;
            int scrollbarY = guiTop + 65;
            int scrollbarH = visibleAreaHeight;
            int thumbH = Math.max(20, (int) ((float)VISIBLE_TRADES / (totalContentHeight / spacing) * scrollbarH));
            int thumbY = scrollbarY + (int)((float)scrollOffset / maxScroll * (scrollbarH - thumbH));
            graphics.fill(scrollbarX, scrollbarY, scrollbarX + 6, scrollbarY + scrollbarH, 0x44888888);
            graphics.fill(scrollbarX, thumbY, scrollbarX + 6, thumbY + thumbH, 0xAAFFFFFF);
        }
    }

    private void renderTradeDetails(GuiGraphics graphics, TradeEntry trade, int playerLevel) {
        int rightX = guiLeft + guiWidth / 2 + 15;

        String itemName = trade.kitItems != null ? "Kit Inicial" : TradeConfig.formatItemName(trade.item);
        Component title = Component.literal("Detalles: " + itemName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        graphics.drawString(this.font, title, rightX, guiTop + 55, 0xFFFFFF, false);
        graphics.fill(rightX, guiTop + 67, rightX + 200, guiTop + 68, 0xFFFFD700);

        int itemAreaX = rightX + 10;
        int itemAreaY = guiTop + 80;
        int itemAreaW = 80;
        int itemAreaH = 80;
        graphics.fill(itemAreaX - 1, itemAreaY - 1, itemAreaX + itemAreaW + 1, itemAreaY + itemAreaH + 1, 0x44FFFFFF);
        graphics.fill(itemAreaX, itemAreaY, itemAreaX + itemAreaW, itemAreaY + itemAreaH, 0x22000000);

        ItemStack stack;
        if (trade.kitItems != null) {
            stack = new ItemStack(TradeConfig.getItemFromId("minecraft:chest"));
        } else {
            stack = new ItemStack(TradeConfig.getItemFromId(trade.item));
        }

        int centerX = itemAreaX + itemAreaW / 2;
        int centerY = itemAreaY + itemAreaH / 2;
        var pose = graphics.pose();
        pose.pushPose();
        pose.scale(4, 4, 1.0f);
        graphics.renderItem(stack, (int)(centerX / 4.0f) - 8, (int)(centerY / 4.0f) - 8);
        pose.popPose();

        int descY = itemAreaY + itemAreaH + 15;
        graphics.fill(rightX, descY - 5, rightX + 200, descY - 4, 0xFF555555);
        Component descTitle = Component.literal("Descripcion:").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
        graphics.drawString(this.font, descTitle, rightX, descY, 0xFFFFFF, false);

        if (trade.kitItems != null) {
            int kitY = descY + 15;
            graphics.drawString(this.font, Component.literal("Incluye:").withStyle(ChatFormatting.YELLOW), rightX + 10, kitY, 0xFFFFFF, false);
            String[] items = {"Pico de Piedra", "Espada de Piedra", "Hacha de Piedra", "5 Panes", "16 Antorchas"};
            for (int i = 0; i < items.length; i++) {
                graphics.drawString(this.font, Component.literal("- " + items[i]).withStyle(ChatFormatting.WHITE), rightX + 20, kitY + 15 + i * 12, 0xFFFFFF, false);
            }
        } else if (trade.description != null) {
            graphics.drawString(this.font, Component.literal(trade.description).withStyle(ChatFormatting.GRAY), rightX + 10, descY + 15, 0xFFFFFF, false);
        }

        int priceY = guiTop + guiHeight - 150;
        int priceBoxW = 120;
        int priceBoxH = 60;
        int priceBoxX = rightX + 10;

        graphics.fill(priceBoxX - 1, priceY - 1, priceBoxX + priceBoxW + 1, priceY + priceBoxH + 1, 0xFF000000);
        graphics.fill(priceBoxX, priceY, priceBoxX + priceBoxW, priceY + priceBoxH, 0x66000000);
        graphics.fill(priceBoxX, priceY, priceBoxX + priceBoxW, priceY + 1, 0x88FFFFFF);

        Component priceLabel = Component.literal("Precio:").withStyle(ChatFormatting.YELLOW);
        graphics.drawString(this.font, priceLabel, priceBoxX + 10, priceY + 8, 0xFFFFFF, false);

        String priceStr = formatMoney(trade.price);
        Component price = Component.literal("$" + priceStr).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
        graphics.drawString(this.font, price, priceBoxX + 10, priceY + 22, 0xFFFFFF, false);

        int totalPrice = trade.price * buyQuantity;
        String totalStr = formatMoney(totalPrice);
        Component totalLabel = Component.literal("Total (" + buyQuantity + "x): $" + totalStr).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        graphics.drawString(this.font, totalLabel, priceBoxX + 10, priceY + 38, 0xFFFFFF, false);

        if (trade.requiredLevel > 0) {
            Component levelReq = Component.literal("Nivel: " + trade.requiredLevel).withStyle(ChatFormatting.RED);
            graphics.drawString(this.font, levelReq, priceBoxX + 10, priceY + 52, 0xFFFFFF, false);
        }

        if (trade.kitItems != null) {
            if (TradeConfig.hasKitBeenPurchased(minecraft.player.getUUID())) {
                Component unavailable = Component.literal("Ya comprado").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC);
                graphics.drawString(this.font, unavailable, rightX + 140, priceY + 15, 0xFFFFFF, false);
            } else {
                Component onceOnly = Component.literal("Solo una vez").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC);
                graphics.drawString(this.font, onceOnly, rightX + 140, priceY + 15, 0xFFFFFF, false);
            }
        } else {
            graphics.drawString(this.font, Component.literal("Cantidad:").withStyle(ChatFormatting.YELLOW), rightX + 140, priceY + 15, 0xFFFFFF, false);
        }
    }

    private boolean isPointWithinBounds(int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
        int itemHeight = 62;
        int levelHeaderH = 25;
        int totalContentHeight = 0;
        for (int level : levelList) {
            totalContentHeight += levelHeaderH;
            totalContentHeight += dailyTradesByLevel.get(level).size() * itemHeight;
        }
        int visibleHeight = VISIBLE_TRADES * itemHeight;
        int maxScroll = Math.max(0, (totalContentHeight - visibleHeight) / itemHeight);

        if (verticalAmount > 0 && scrollOffset > 0) {
            scrollOffset--;
            return true;
        } else if (verticalAmount < 0 && scrollOffset < maxScroll) {
            scrollOffset++;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, verticalAmount);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int startY = guiTop + 65;
        int spacing = 62;
        int levelHeaderH = 25;

        int currentY = startY - scrollOffset * spacing;
        int playerLevel = TradeConfig.getPlayerLevel(minecraft.player.getUUID());
        int flatIndex = 0;

        for (int level : levelList) {
            List<TradeEntry> trades = dailyTradesByLevel.get(level);
            currentY += levelHeaderH;

            for (int i = 0; i < trades.size(); i++) {
                TradeEntry trade = trades.get(i);

                if (currentY + spacing < startY || currentY > startY + VISIBLE_TRADES * spacing) {
                    currentY += spacing;
                    flatIndex++;
                    continue;
                }

                int y = currentY;
                boolean isLocked = playerLevel < trade.requiredLevel;
                boolean isKitPurchased = trade.kitItems != null && TradeConfig.hasKitBeenPurchased(minecraft.player.getUUID());

                if (mouseX >= guiLeft + 8 && mouseX <= guiLeft + guiWidth / 2 - 8 &&
                    mouseY >= y - 2 && mouseY <= y + 58) {

                    if (!isLocked && !isKitPurchased) {
                        selectedTradeIndex = flatIndex;
                        this.init();
                        return true;
                    }
                }

                currentY += spacing;
                flatIndex++;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }
}
