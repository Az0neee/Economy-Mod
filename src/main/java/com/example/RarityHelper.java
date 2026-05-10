package com.example;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.*;

public class RarityHelper {
    public enum Rarity {
        COMMON("Comun", ChatFormatting.GRAY, 0),
        UNCOMMON("Poco Comun", ChatFormatting.GREEN, 1),
        RARE("Raro", ChatFormatting.AQUA, 2),
        VERY_RARE("Muy Raro", ChatFormatting.DARK_PURPLE, 3),
        EPIC("Epico", ChatFormatting.LIGHT_PURPLE, 4),
        LEGENDARY("Legendario", ChatFormatting.GOLD, 5),
        MYTHIC("Mitico", ChatFormatting.DARK_RED, 6);

        public final String displayName;
        public final ChatFormatting color;
        public final int index;

        Rarity(String displayName, ChatFormatting color, int index) {
            this.displayName = displayName;
            this.color = color;
            this.index = index;
        }

        public int weight() { return RarityJsonConfig.safeGetInt(RarityJsonConfig.parsedWeights, index, 0); }
    }

    public enum ToolType {
        SWORD, PICKAXE, SHOVEL, AXE, HOE
    }

    public enum ArmorSlot {
        HELMET, CHESTPLATE, LEGGINGS, BOOTS
    }

    public static final ToolTier[] TOOL_TIERS = {
        new ToolTier("wooden", Tiers.WOOD, Items.WOODEN_SWORD, Items.WOODEN_PICKAXE, Items.WOODEN_SHOVEL, Items.WOODEN_AXE, Items.WOODEN_HOE),
        new ToolTier("stone", Tiers.STONE, Items.STONE_SWORD, Items.STONE_PICKAXE, Items.STONE_SHOVEL, Items.STONE_AXE, Items.STONE_HOE),
        new ToolTier("iron", Tiers.IRON, Items.IRON_SWORD, Items.IRON_PICKAXE, Items.IRON_SHOVEL, Items.IRON_AXE, Items.IRON_HOE),
        new ToolTier("golden", Tiers.GOLD, Items.GOLDEN_SWORD, Items.GOLDEN_PICKAXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_AXE, Items.GOLDEN_HOE),
        new ToolTier("diamond", Tiers.DIAMOND, Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_AXE, Items.DIAMOND_HOE),
        new ToolTier("netherite", Tiers.NETHERITE, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_AXE, Items.NETHERITE_HOE)
    };

    public static final ArmorSet[] ARMOR_SETS = {
        new ArmorSet("leather", ArmorMaterials.LEATHER, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS),
        new ArmorSet("chainmail", ArmorMaterials.CHAIN, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS),
        new ArmorSet("iron", ArmorMaterials.IRON, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS),
        new ArmorSet("golden", ArmorMaterials.GOLD, Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS),
        new ArmorSet("diamond", ArmorMaterials.DIAMOND, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS),
        new ArmorSet("netherite", ArmorMaterials.NETHERITE, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS),
        new ArmorSet("turtle", ArmorMaterials.TURTLE, Items.TURTLE_HELMET, Items.AIR, Items.AIR, Items.AIR)
    };

    public record ToolTier(String name, Tier tier, Item sword, Item pickaxe, Item shovel, Item axe, Item hoe) {}
    public record ArmorSet(String name, ArmorMaterial material, Item helmet, Item chestplate, Item leggings, Item boots) {}

    public static Rarity rollCraftingRarity() {
        int total = 0;
        for (Rarity r : Rarity.values()) total += r.weight();
        if (total <= 0) return Rarity.COMMON;
        int roll = (int)(Math.random() * total);
        int cumulative = 0;
        for (Rarity r : Rarity.values()) {
            cumulative += r.weight();
            if (roll < cumulative) return r;
        }
        return Rarity.COMMON;
    }
}
