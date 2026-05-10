package com.example;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

public class RarityArmorItem extends ArmorItem {
    private final RarityHelper.Rarity rarity;
    private final String baseDescId;

    public RarityArmorItem(ArmorMaterial baseMat, Item baseItem, RarityHelper.Rarity rarity, ArmorItem.Type type, Item.Properties props) {
        super(new RarityArmorMaterial(baseMat, baseItem, rarity), type, props);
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
