package com.example;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod(EconomyMod.MODID)
public class EconomyMod {
    public static final String MODID = "economymod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);
    public static final Map<UUID, Integer> playerMoney = new HashMap<>();
    public static final net.minecraft.world.item.Item MONEY_ITEM = Items.GOLD_NUGGET;
    public static final ResourceLocation MONEY_SYNC_ID = new ResourceLocation(MODID, "money_sync");
    public static final ResourceLocation BUY_ITEM_ID = new ResourceLocation(MODID, "buy_item");
    public static final ResourceLocation MISSIONS_SYNC_ID = new ResourceLocation(MODID, "missions_sync");
    public static final ResourceLocation ACCEPT_MISSION_ID = new ResourceLocation(MODID, "accept_mission");
    public static final ResourceLocation COMPLETE_MISSION_ID = new ResourceLocation(MODID, "complete_mission");
    public static final ResourceLocation REQUEST_MISSIONS_ID = new ResourceLocation(MODID, "request_missions");
    public static final ResourceLocation DEPOSIT_ITEMS_ID = new ResourceLocation(MODID, "deposit_items");
    public static final ResourceLocation CANCEL_MISSION_ID = new ResourceLocation(MODID, "cancel_mission");

    public EconomyMod() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);

        ModItems.ITEMS.register(modBus);

        RarityJsonConfig.init();

        MinecraftForge.EVENT_BUS.register(new ModEventBusEvents());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Economy Mod initialized!");
        ModNetworking.register();
        TradeConfig.init();
        MissionConfig.init();
        TraderManager.init();
    }

    public static int getMoney(UUID playerId) {
        return playerMoney.getOrDefault(playerId, 0);
    }

    public static void addMoney(UUID playerId, int amount) {
        playerMoney.merge(playerId, amount, Integer::sum);
    }

    public static boolean removeMoney(UUID playerId, int amount) {
        int current = playerMoney.getOrDefault(playerId, 0);
        if (current >= amount) {
            playerMoney.put(playerId, current - amount);
            return true;
        }
        return false;
    }

    public static void addMoney(ServerPlayer player, int amount) {
        UUID uuid = player.getUUID();
        int current = playerMoney.getOrDefault(uuid, 0);
        int newAmount = current + amount;
        playerMoney.put(uuid, newAmount);
        syncMoney(player, newAmount);
        LOGGER.info("{} earned ${}. Total: ${}", player.getName().getString(), amount, newAmount);
    }

    public static boolean removeMoney(ServerPlayer player, int amount) {
        UUID uuid = player.getUUID();
        int current = playerMoney.getOrDefault(uuid, 0);
        if (current >= amount) {
            int newAmount = current - amount;
            playerMoney.put(uuid, newAmount);
            syncMoney(player, newAmount);
            return true;
        }
        return false;
    }

    public static int getMoney(ServerPlayer player) {
        return playerMoney.getOrDefault(player.getUUID(), 0);
    }

    public static void syncMoney(ServerPlayer player, int amount) {
        ModNetworking.INSTANCE.send(
            net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
            new ModNetworking.MoneySyncPacket(amount)
        );
    }

    public static void buyItem(ServerPlayer player, int tradeLevel, int tradeIndex, int quantity) {
        UUID playerId = player.getUUID();
        int playerLevel = TradeConfig.getPlayerLevel(playerId);

        if (tradeLevel > playerLevel) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("No puedes comprar de un nivel superior!"));
            playSound(player, "minecraft:block.note_block.bass");
            return;
        }

        var dailyTrades = TradeConfig.getDailyTradesForLevel(tradeLevel);

        if (tradeIndex < 0 || tradeIndex >= dailyTrades.size()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Trade invalido!"));
            playSound(player, "minecraft:block.note_block.bass");
            return;
        }

        TradeConfig.TradeEntry trade = dailyTrades.get(tradeIndex);

        if (trade.kitItems != null) {
            if (playerLevel > 0) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("El kit inicial solo se puede comprar al nivel 0!"));
                playSound(player, "minecraft:block.note_block.bass");
                return;
            }
            if (TradeConfig.hasKitBeenPurchased(playerId)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Ya compraste el kit inicial!"));
                playSound(player, "minecraft:block.note_block.bass");
                return;
            }
        }

        int totalPrice = trade.price * quantity;

        if (playerLevel < trade.requiredLevel) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Necesitas nivel " + trade.requiredLevel + " para comprar esto!"));
            playSound(player, "minecraft:block.note_block.bass");
            return;
        }

        if (trade.stock > 0) {
            int remaining = TradeConfig.getStockForTrade(trade, tradeLevel);
            if (remaining <= 0) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Agotado! Vuelve manana."));
                playSound(player, "minecraft:block.note_block.bass");
                return;
            }
            if (quantity > remaining) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Solo quedan " + remaining + " disponibles!"));
                playSound(player, "minecraft:block.note_block.bass");
                return;
            }
        }

        if (!removeMoney(player, totalPrice)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("No tienes suficiente dinero! Necesitas $" + totalPrice));
            playSound(player, "minecraft:block.note_block.bass");
            return;
        }

        if (trade.kitItems != null) {
            for (String itemId : trade.kitItems) {
                ItemStack kitItem = new ItemStack(TradeConfig.getItemFromId(itemId));
                player.getInventory().add(kitItem);
            }
            TradeConfig.setKitPurchased(playerId);
            playSound(player, "minecraft:entity.experience_orb.pickup");
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Compraste el Kit Inicial! Has desbloqueado el nivel 1!"));
            return;
        } else {
            for (int i = 0; i < quantity; i++) {
                ItemStack itemStack = new ItemStack(TradeConfig.getItemFromId(trade.item));
                player.getInventory().add(itemStack);
            }
            if (trade.stock > 0) {
                TradeConfig.reduceStock(trade, tradeLevel, quantity);
            }
        }

        int xpEarned = trade.xpValue * quantity;
        TradeConfig.addTradeXP(playerId, xpEarned);

        playSound(player, "minecraft:entity.experience_orb.pickup");
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Comprado " + quantity + "x! Gastaste $" + totalPrice + " y ganaste " + xpEarned + " XP"));
    }

    private static void playSound(ServerPlayer player, SoundEvent sound) {
        if (sound != null) {
            player.playSound(sound, 1.0f, 1.0f);
        }
    }

    private static void playSound(ServerPlayer player, String soundId) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(new ResourceLocation(soundId));
        if (sound != net.minecraft.sounds.SoundEvents.EMPTY && sound != null) {
            player.playSound(sound, 1.0f, 1.0f);
        }
    }
}
