package com.example;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mod.EventBusSubscriber(modid = EconomyMod.MODID)
public class RarityEvents {

    private static final Map<UUID, Set<Item>> knownCreativeItems = new HashMap<>();

    // ========== /give command interception ==========
    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        CommandSourceStack source = event.getParseResults().getContext().getSource();
        String input = event.getParseResults().getReader().getString();

        if (!input.startsWith("/give ") && !input.startsWith("give ")) return;

        String[] parts = input.split(" ");
        if (parts.length < 3) return;

        String itemId = parts[2];
        Item baseItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        if (baseItem == null || baseItem == net.minecraft.world.item.Items.AIR) return;

        Map<RarityHelper.Rarity, RegistryObject<Item>> rarityMap = ModItems.RARITY_MAP.get(baseItem);
        if (rarityMap == null) return;

        RarityHelper.Rarity rarity = RarityHelper.rollCraftingRarity();
        RegistryObject<Item> targetRO = rarityMap.get(rarity);
        if (targetRO == null) return;

        Item rarityItem = targetRO.get();
        ResourceLocation rarityId = ForgeRegistries.ITEMS.getKey(rarityItem);
        if (rarityId == null) return;

        String newInput = input.replaceFirst(
            Pattern.quote(itemId),
            Matcher.quoteReplacement(rarityId.toString())
        );

        event.setCanceled(true);
        source.getServer().getCommands().performPrefixedCommand(source, newInput);
    }

    // ========== Creative tab auto-rarity ==========
    @SubscribeEvent
    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide()) return;
        if (!player.isCreative()) return;
        if (!(player instanceof ServerPlayer sp)) return;
        if (sp.level().getGameTime() % 2 != 0) return; // Every 2 ticks (~100ms)

        Inventory inv = sp.getInventory();
        UUID pid = sp.getUUID();
        Set<Item> current = new HashSet<>();
        boolean changed = false;

        // Check cursor/carried item
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty()) {
            Map<RarityHelper.Rarity, RegistryObject<Item>> rarityMap = ModItems.RARITY_MAP.get(carried.getItem());
            if (rarityMap != null) {
                RarityHelper.Rarity r = RarityHelper.rollCraftingRarity();
                RegistryObject<Item> ro = rarityMap.get(r);
                if (ro != null) {
                    player.containerMenu.setCarried(new ItemStack(ro.get(), carried.getCount()));
                }
            }
        }

        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (stack.isEmpty()) continue;
            current.add(stack.getItem());

            Map<RarityHelper.Rarity, RegistryObject<Item>> rarityMap = ModItems.RARITY_MAP.get(stack.getItem());
            if (rarityMap == null) continue;

            Set<Item> prev = knownCreativeItems.get(pid);
            if (prev != null && prev.contains(stack.getItem())) continue;

            RarityHelper.Rarity r = RarityHelper.rollCraftingRarity();
            RegistryObject<Item> ro = rarityMap.get(r);
            if (ro == null) continue;
            inv.items.set(i, new ItemStack(ro.get(), stack.getCount()));
            changed = true;
            current.add(ro.get());
        }

        knownCreativeItems.put(pid, current);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        knownCreativeItems.remove(event.getEntity().getUUID());
    }

    // ========== Anvil rarity preservation ==========
    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || right.isEmpty()) return;

        // Find which base the left rarity variant belongs to
        Item leftItem = left.getItem();
        Item leftBase = null;
        Map<RarityHelper.Rarity, RegistryObject<Item>> leftMap = null;
        for (Map.Entry<Item, Map<RarityHelper.Rarity, RegistryObject<Item>>> entry : ModItems.RARITY_MAP.entrySet()) {
            for (RegistryObject<Item> ro : entry.getValue().values()) {
                if (ro.get() == leftItem) {
                    leftBase = entry.getKey();
                    leftMap = entry.getValue();
                    break;
                }
            }
            if (leftBase != null) break;
        }
        if (leftBase == null || leftMap == null) return;

        // Determine left rarity
        RarityHelper.Rarity leftRarity = null;
        for (Map.Entry<RarityHelper.Rarity, RegistryObject<Item>> entry : leftMap.entrySet()) {
            if (entry.getValue().get() == leftItem) {
                leftRarity = entry.getKey();
                break;
            }
        }
        if (leftRarity == null) return;

        // Check if right item is compatible (vanilla base or same-base rarity variant)
        boolean compatible = right.getItem() == leftBase;
        if (!compatible) {
            Map<RarityHelper.Rarity, RegistryObject<Item>> rightMap = ModItems.RARITY_MAP.get(right.getItem());
            if (rightMap == leftMap) compatible = true;
            if (!compatible) {
                for (RegistryObject<Item> ro : leftMap.values()) {
                    if (ro.get() == right.getItem()) { compatible = true; break; }
                }
            }
        }
        if (!compatible) return;

        // Re-roll to a random rarity when combining two same-type rarity items
        RarityHelper.Rarity newRarity = RarityHelper.rollCraftingRarity();
        RegistryObject<Item> newRO = leftMap.get(newRarity);
        if (newRO == null) return;

        ItemStack output = new ItemStack(newRO.get(), 1);

        // Merge enchantments from both items
        var leftEnch = EnchantmentHelper.getEnchantments(left);
        var rightEnch = EnchantmentHelper.getEnchantments(right);
        for (var entry : rightEnch.entrySet()) {
            int existing = leftEnch.getOrDefault(entry.getKey(), 0);
            if (entry.getValue() > existing) {
                leftEnch.put(entry.getKey(), entry.getValue());
            }
        }
        EnchantmentHelper.setEnchantments(leftEnch, output);

        int repairCost = Math.max(left.getBaseRepairCost(), right.getBaseRepairCost()) + 1;
        output.setRepairCost(repairCost);

        if (event.getName() != null && !event.getName().isEmpty()) {
            output.setHoverName(Component.literal(event.getName()));
        }

        event.setOutput(output);
        event.setMaterialCost(1);
        event.setCost(Math.min(repairCost, 40));
    }
}
