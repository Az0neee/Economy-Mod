package com.example;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;

@Mod.EventBusSubscriber(modid = EconomyMod.MODID)
public class RarityCraftingEvents {

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        ItemStack result = event.getCrafting();
        if (result.isEmpty()) return;

        Map<RarityHelper.Rarity, RegistryObject<Item>> rarityMap = ModItems.RARITY_MAP.get(result.getItem());
        if (rarityMap == null) return;

        Player player = event.getEntity();
        int count = result.getCount();

        RarityHelper.Rarity rarity = RarityHelper.rollCraftingRarity();
        RegistryObject<Item> targetRO = rarityMap.get(rarity);
        if (targetRO == null) return;

        Item targetItem = targetRO.get();
        if (targetItem == null) return;

        // Remove the vanilla result from inventory and cursor
        Item resultType = result.getItem();
        int toReplace = count;

        ItemStack cursor = player.containerMenu.getCarried();
        if (!cursor.isEmpty() && cursor.getItem() == resultType) {
            int remove = Math.min(cursor.getCount(), toReplace);
            cursor.shrink(remove);
            toReplace -= remove;
        }

        if (toReplace > 0) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack invStack = player.getInventory().getItem(i);
                if (!invStack.isEmpty() && invStack.getItem() == resultType) {
                    int remove = Math.min(invStack.getCount(), toReplace);
                    invStack.shrink(remove);
                    toReplace -= remove;
                    if (toReplace <= 0) break;
                }
            }
        }

        // Give the rarity variant
        if (count > 0) {
            ItemStack rarityStack = new ItemStack(targetItem, count);
            if (!player.addItem(rarityStack)) {
                player.drop(rarityStack, false);
            }
        }
    }
}
