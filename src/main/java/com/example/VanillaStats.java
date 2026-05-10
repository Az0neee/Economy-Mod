package com.example;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;

import java.util.HashMap;
import java.util.Map;

public class VanillaStats {
    private static final Map<Item, ToolInfo> CACHE = new HashMap<>();

    public record ToolInfo(float attackMod, float attackSpeed, int tierUses, float tierSpeed) {}

    public static ToolInfo getToolInfo(Item item) {
        return CACHE.computeIfAbsent(item, k -> {
            float dmg = 0;
            float spd = 0;
            var mods = k.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND);
            for (var entry : mods.entries()) {
                Attribute attr = entry.getKey();
                AttributeModifier mod = entry.getValue();
                if (attr == Attributes.ATTACK_DAMAGE) dmg = (float) mod.getAmount();
                if (attr == Attributes.ATTACK_SPEED) spd = (float) mod.getAmount();
            }
            Tier tier = findTier(k);
            int uses = tier != null ? tier.getUses() : 0;
            float speed = tier != null ? tier.getSpeed() : 0;
            float baseMod = dmg - (tier != null ? tier.getAttackDamageBonus() : 0);
            return new ToolInfo(baseMod, spd, uses, speed);
        });
    }

    private static Tier findTier(Item item) {
        for (RarityHelper.ToolTier tt : RarityHelper.TOOL_TIERS) {
            if (item == tt.sword() || item == tt.pickaxe() || item == tt.shovel() || item == tt.axe() || item == tt.hoe()) {
                return tt.tier();
            }
        }
        return null;
    }

    public static ArmorMaterial findArmorMaterial(Item item) {
        for (RarityHelper.ArmorSet as : RarityHelper.ARMOR_SETS) {
            if (item == as.helmet() || item == as.chestplate() || item == as.leggings() || item == as.boots()) {
                return as.material();
            }
        }
        return null;
    }

    public static ArmorItem.Type findArmorType(Item item) {
        if (item instanceof ArmorItem armor) {
            return armor.getType();
        }
        return ArmorItem.Type.HELMET;
    }

    public static String getTierName(Tier tier) {
        for (RarityHelper.ToolTier tt : RarityHelper.TOOL_TIERS) {
            if (tt.tier() == tier) return tt.name();
        }
        return "unknown";
    }

    public static String getMaterialName(ArmorMaterial mat) {
        for (RarityHelper.ArmorSet as : RarityHelper.ARMOR_SETS) {
            if (as.material() == mat) return as.name();
        }
        return "unknown";
    }
}
