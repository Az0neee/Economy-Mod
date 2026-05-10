package com.example;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

public class RarityPickaxeItem extends PickaxeItem {
    private final RarityHelper.Rarity rarity;
    private final String baseDescId;

    public RarityPickaxeItem(Tier baseTier, Item baseItem, RarityHelper.Rarity rarity, Item.Properties props) {
        super(new RarityTier(baseTier, baseItem, rarity),
              (int) RarityJsonConfig.getAttackDamage(baseItem, rarity, VanillaStats.getToolInfo(baseItem).attackMod()),
              RarityJsonConfig.getAttackSpeed(baseItem, rarity, VanillaStats.getToolInfo(baseItem).attackSpeed()),
              props);
        this.rarity = rarity;
        this.baseDescId = baseItem.getDescriptionId();
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(baseDescId)
            .append(Component.literal(" "))
            .append(Component.translatable("rarity." + EconomyMod.MODID + "." + rarity.name().toLowerCase()).withStyle(rarity.color));
    }
}
