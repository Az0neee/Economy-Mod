package com.example;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class RarityJsonConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FMLPaths.CONFIGDIR.get().resolve("economymod");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("rarity_config.json");

    public static int[] parsedWeights = {30, 25, 20, 13, 12, 0, 0};
    public static boolean loaded = false;

    // Per-rarity additive bonuses: index 0=common..6=mythic
    // Common is slightly worse than vanilla, Mythic is ~1.4x base
    public static int[] bonusDamage = {-1, 0, 0, 1, 1, 2, 2};
    public static float[] bonusSpeed = {0f, 0f, 0f, 0f, 0f, 0f, 0f};
    public static int[] bonusDurability = {-100, 0, 50, 150, 300, 500, 800};
    public static float[] bonusMiningSpeed = {-0.5f, 0f, 0.3f, 0.6f, 1f, 2f, 3f};

    // Per-item per-rarity overrides: "minecraft:diamond_pickaxe" -> {"common" -> {attack_damage: X, ...}}
    public static Map<String, Map<String, RarityItemOverride>> itemOverrides = new LinkedHashMap<>();

    public record ConfigFile(
        int[] weights,
        RarityBonusEntry[] rarity_bonuses,
        Map<String, Map<String, RarityItemOverride>> item_overrides
    ) {
        public ConfigFile() {
            this(new int[]{30, 25, 20, 13, 12, 0, 0},
                 new RarityBonusEntry[]{
                     new RarityBonusEntry("common", new RarityItemOverride(-1, 0f, -100, -0.5f)),
                     new RarityBonusEntry("uncommon", new RarityItemOverride(0, 0f, 0, 0f)),
                     new RarityBonusEntry("rare", new RarityItemOverride(0, 0f, 50, 0.3f)),
                     new RarityBonusEntry("very_rare", new RarityItemOverride(1, 0f, 150, 0.6f)),
                     new RarityBonusEntry("epic", new RarityItemOverride(1, 0f, 300, 1f)),
                     new RarityBonusEntry("legendary", new RarityItemOverride(2, 0f, 500, 2f)),
                     new RarityBonusEntry("mythic", new RarityItemOverride(2, 0f, 800, 3f))
                 },
                 new LinkedHashMap<>());
        }
    }

    public record RarityBonusEntry(String rarity, RarityItemOverride bonus) {}
    public record RarityItemOverride(
        Integer attack_damage,
        Float attack_speed,
        Integer durability,
        Float mining_speed
    ) {
        public RarityItemOverride() { this(null, null, null, null); }
    }

    public static void init() {
        try {
            if (!Files.exists(CONFIG_DIR)) Files.createDirectories(CONFIG_DIR);
            if (!Files.exists(CONFIG_FILE)) writeDefault();
            load();
            loaded = true;
            EconomyMod.LOGGER.info("Rarity config loaded from {}", CONFIG_FILE);
        } catch (Exception e) {
            EconomyMod.LOGGER.error("Failed to load rarity config, using defaults", e);
        }
    }

    private static void writeDefault() {
        try (FileWriter w = new FileWriter(CONFIG_FILE.toFile())) {
            ConfigFile def = new ConfigFile();
            // Add example overrides for hoes and bows
            Map<String, Map<String, RarityItemOverride>> overrides = new LinkedHashMap<>();
            Map<String, RarityItemOverride> hoe = new LinkedHashMap<>();
            int[] hoeDmg = {-3, -2, -1, 0, 1, 2, 3};
            int[] hoeDur = {19, 38, 76, 150, 300, 600, 1200};
            float[] hoeSpd = {-3f, -2.8f, -2.6f, -2.5f, -2.4f, -2.3f, -2.2f};
            float[] hoeMine = {12f, 14f, 16f, 18f, 20f, 22f, 26f};
            String[] names = {"common","uncommon","rare","very_rare","epic","legendary","mythic"};
            for (int i = 0; i < 7; i++) {
                hoe.put(names[i], new RarityItemOverride(hoeDmg[i], hoeSpd[i], hoeDur[i], hoeMine[i]));
            }
            overrides.put("minecraft:golden_hoe", hoe);
            overrides.put("minecraft:wooden_hoe", hoe);
            overrides.put("minecraft:stone_hoe", hoe);
            overrides.put("minecraft:iron_hoe", hoe);
            overrides.put("minecraft:diamond_hoe", hoe);
            overrides.put("minecraft:netherite_hoe", hoe);

            Map<String, RarityItemOverride> bow = new LinkedHashMap<>();
            int[] bowDur = {384, 500, 700, 1000, 1500, 2000, 3000};
            int[] bowDmg = {1, 2, 3, 4, 5, 6, 7};
            float[] bowSpd = {-1f, -0.8f, -0.6f, -0.5f, -0.4f, -0.3f, -0.2f};
            for (int i = 0; i < 7; i++) {
                bow.put(names[i], new RarityItemOverride(bowDmg[i], bowSpd[i], bowDur[i], null));
            }
            overrides.put("minecraft:bow", bow);
            overrides.put("minecraft:crossbow", bow);

            def = new ConfigFile(def.weights(), def.rarity_bonuses(), overrides);
            GSON.toJson(def, w);
        } catch (Exception e) {
            EconomyMod.LOGGER.error("Failed to write default config", e);
        }
    }

    private static void load() {
        try (FileReader r = new FileReader(CONFIG_FILE.toFile())) {
            Type type = new TypeToken<ConfigFile>() {}.getType();
            ConfigFile data = GSON.fromJson(r, type);
            if (data != null) {
                if (data.weights() != null && data.weights().length == 7)
                    parsedWeights = data.weights();

                itemOverrides.clear();
                if (data.item_overrides() != null)
                    itemOverrides.putAll(data.item_overrides());

                // Build bonus arrays from rarity_bonuses
                if (data.rarity_bonuses() != null) {
                    Map<String, Integer> idx = new HashMap<>();
                    for (int i = 0; i < 7; i++) {
                        String[] names = {"common","uncommon","rare","very_rare","epic","legendary","mythic"};
                        idx.put(names[i], i);
                    }
                    for (RarityBonusEntry e : data.rarity_bonuses()) {
                        Integer i = idx.get(e.rarity());
                        if (i != null && e.bonus() != null) {
                            if (e.bonus().attack_damage() != null) bonusDamage[i] = e.bonus().attack_damage();
                            if (e.bonus().attack_speed() != null) bonusSpeed[i] = e.bonus().attack_speed();
                            if (e.bonus().durability() != null) bonusDurability[i] = e.bonus().durability();
                            if (e.bonus().mining_speed() != null) bonusMiningSpeed[i] = e.bonus().mining_speed();
                        }
                    }
                }
            }
        } catch (Exception e) {
            EconomyMod.LOGGER.error("Failed to parse rarity config, using defaults", e);
        }
    }

    // ===== Public API for computing item stats =====

    /** Get attack damage modifier for a base item at a given rarity. NEVER returns negative. */
    public static float getAttackDamage(Item baseItem, RarityHelper.Rarity rarity, float defaultMod) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.attack_damage() != null) return Math.max(0, ov.attack_damage());
        }
        return Math.max(0, defaultMod + bonusDamage[rarity.index]);
    }

    /** Get attack speed modifier for a base item at a given rarity */
    public static float getAttackSpeed(Item baseItem, RarityHelper.Rarity rarity, float defaultSpeed) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.attack_speed() != null) return ov.attack_speed();
        }
        return defaultSpeed + bonusSpeed[rarity.index];
    }

    /** Get mining speed for a tier+item at a given rarity */
    public static float getMiningSpeed(Tier tier, Item baseItem, RarityHelper.Rarity rarity) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.mining_speed() != null) return ov.mining_speed();
        }
        return tier.getSpeed() + bonusMiningSpeed[rarity.index];
    }

    /** Get durability for a tier+item at a given rarity */
    public static int getDurability(Tier tier, Item baseItem, RarityHelper.Rarity rarity) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.durability() != null) return ov.durability();
        }
        return Math.max(1, tier.getUses() + bonusDurability[rarity.index]);
    }

    /** Get armor durability for a material+type at a given rarity */
    public static int getArmorDurability(ArmorMaterial mat, Item baseItem, RarityHelper.Rarity rarity, ArmorItem.Type type) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.durability() != null) return ov.durability();
        }
        return Math.max(1, mat.getDurabilityForType(type) + bonusDurability[rarity.index]);
    }

    /** Get armor defense for a material+type at a given rarity */
    public static int getArmorDefense(ArmorMaterial mat, Item baseItem, RarityHelper.Rarity rarity, ArmorItem.Type type) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.attack_damage() != null) return Math.max(0, ov.attack_damage());
        }
        return Math.max(0, mat.getDefenseForType(type) + bonusDamage[rarity.index]);
    }

    /** Get bow/crossbow durability */
    public static int getItemDurability(Item baseItem, RarityHelper.Rarity rarity) {
        String id = ForgeRegistries.ITEMS.getKey(baseItem).toString();
        Map<String, RarityItemOverride> itemOv = itemOverrides.get(id);
        if (itemOv != null) {
            RarityItemOverride ov = itemOv.get(rarity.name().toLowerCase());
            if (ov != null && ov.durability() != null) return ov.durability();
        }
        return Math.max(1, baseItem.getMaxDamage() + bonusDurability[rarity.index]);
    }

    // Utility
    public static double safeGet(double[] arr, int i, double def) {
        return (arr != null && i >= 0 && i < arr.length) ? arr[i] : def;
    }
    public static int safeGetInt(int[] arr, int i, int def) {
        return (arr != null && i >= 0 && i < arr.length) ? arr[i] : def;
    }
}
