package com.example;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public record RarityTier(Tier base, Item baseItem, RarityHelper.Rarity rarity) implements Tier {
    @Override public int getUses() {
        return RarityJsonConfig.getDurability(base, baseItem, rarity);
    }
    @Override public float getSpeed() {
        return RarityJsonConfig.getMiningSpeed(base, baseItem, rarity);
    }
    @Override public float getAttackDamageBonus() {
        return base.getAttackDamageBonus();
    }
    @Override public int getLevel() { return base.getLevel(); }
    @Override public int getEnchantmentValue() { return base.getEnchantmentValue(); }
    @Override public Ingredient getRepairIngredient() { return base.getRepairIngredient(); }
}
