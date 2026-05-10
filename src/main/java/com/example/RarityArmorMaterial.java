package com.example;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

public record RarityArmorMaterial(ArmorMaterial base, Item baseItem, RarityHelper.Rarity rarity) implements ArmorMaterial {
    @Override public int getDurabilityForType(ArmorItem.Type type) {
        return RarityJsonConfig.getArmorDurability(base, baseItem, rarity, type);
    }
    @Override public int getDefenseForType(ArmorItem.Type type) {
        return RarityJsonConfig.getArmorDefense(base, baseItem, rarity, type);
    }
    @Override public int getEnchantmentValue() { return base.getEnchantmentValue(); }
    @Override public SoundEvent getEquipSound() { return base.getEquipSound(); }
    @Override public Ingredient getRepairIngredient() { return base.getRepairIngredient(); }
    @Override public String getName() { return base.getName(); }
    @Override public float getToughness() { return base.getToughness(); }
    @Override public float getKnockbackResistance() { return base.getKnockbackResistance(); }
}
