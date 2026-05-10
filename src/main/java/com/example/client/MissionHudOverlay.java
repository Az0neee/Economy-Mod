package com.example.client;

import com.example.EconomyMod;
import com.example.MissionConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.UUID;

public class MissionHudOverlay implements IGuiOverlay {
    public static final MissionHudOverlay INSTANCE = new MissionHudOverlay();
    public static boolean showHud = true;
    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
        "key.economymod.toggle_hud",
        GLFW.GLFW_KEY_K,
        "category.economymod"
    );

    @Override
    public void render(net.minecraftforge.client.gui.overlay.ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (!showHud) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        if (client.screen != null) return;

        UUID playerId = client.player.getUUID();
        List<MissionConfig.MissionDef> activeDefs;
        try {
            activeDefs = MissionConfig.getActiveMissionDefs(playerId);
        } catch (Exception e) {
            return;
        }
        if (activeDefs.isEmpty()) return;

        int lineH = 11;
        int totalH = 1 + activeDefs.size();
        int contentHeight = totalH * (lineH + 1);
        int startY = (client.getWindow().getGuiScaledHeight() - contentHeight) / 2;
        int x = 5;
        int y = startY;

        graphics.drawString(client.font,
            Component.literal("--- Misiones ---").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            x, y, 0xFFFFFF, false);
        y += lineH + 2;

        for (MissionConfig.MissionDef m : activeDefs) {
            int progress = MissionConfig.getActiveMissionProgress(playerId, m.id);
            boolean completed = progress >= m.targetCount;

            String name = getObjectiveName(m);
            String typeIcon = m.type.equals("GATHER") ? "[E]" : "[K]";
            String progressStr = completed ? "Completada!" : progress + "/" + m.targetCount;

            Component line = Component.literal(typeIcon + " " + name + ": " + progressStr)
                .withStyle(completed ? ChatFormatting.GREEN : ChatFormatting.WHITE);
            graphics.drawString(client.font, line, x + 2, y, 0xFFFFFF, false);
            y += lineH + 1;
        }
    }

    private static String getObjectiveName(MissionConfig.MissionDef m) {
        if (m.type.equals("KILL")) {
            return MissionConfig.getEntityDisplayName(m.objective);
        }
        if (m.id.equals("gather_logs")) return "Cualquier tronco";
        if (m.id.equals("gather_wool")) return "Cualquier lana";
        return com.example.TradeConfig.formatItemName(m.objective);
    }
}
