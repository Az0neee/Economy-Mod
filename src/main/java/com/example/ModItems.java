package com.example;

import net.minecraft.world.item.*;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = EconomyMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, EconomyMod.MODID);

    // Maps vanilla item -> {rarity -> rarity variant item}
    public static final Map<Item, Map<RarityHelper.Rarity, RegistryObject<Item>>> RARITY_MAP = new LinkedHashMap<>();
    // Maps for bow/crossbow
    public static final Map<Item, Map<RarityHelper.Rarity, RegistryObject<Item>>> BOW_RARITY_MAP = new LinkedHashMap<>();

    static {
        // Tools
        for (int ti = 0; ti < RarityHelper.TOOL_TIERS.length; ti++) {
            RarityHelper.ToolTier tt = RarityHelper.TOOL_TIERS[ti];
            Map<RarityHelper.Rarity, RegistryObject<Item>> swordMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> pickaxeMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> shovelMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> axeMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> hoeMap = new LinkedHashMap<>();

            for (RarityHelper.Rarity r : RarityHelper.Rarity.values()) {
                String s = "_" + r.name().toLowerCase();

                swordMap.put(r, ITEMS.register(tt.name() + "_sword" + s,
                    () -> new RaritySwordItem(tt.tier(), tt.sword(), r, new Item.Properties())));

                pickaxeMap.put(r, ITEMS.register(tt.name() + "_pickaxe" + s,
                    () -> new RarityPickaxeItem(tt.tier(), tt.pickaxe(), r, new Item.Properties())));

                shovelMap.put(r, ITEMS.register(tt.name() + "_shovel" + s,
                    () -> new RarityShovelItem(tt.tier(), tt.shovel(), r, new Item.Properties())));

                axeMap.put(r, ITEMS.register(tt.name() + "_axe" + s,
                    () -> new RarityAxeItem(tt.tier(), tt.axe(), r, new Item.Properties())));

                hoeMap.put(r, ITEMS.register(tt.name() + "_hoe" + s,
                    () -> new RarityHoeItem(tt.tier(), tt.hoe(), r, new Item.Properties())));
            }

            RARITY_MAP.put(tt.sword(), swordMap);
            RARITY_MAP.put(tt.pickaxe(), pickaxeMap);
            RARITY_MAP.put(tt.shovel(), shovelMap);
            RARITY_MAP.put(tt.axe(), axeMap);
            RARITY_MAP.put(tt.hoe(), hoeMap);
        }

        // Armor
        for (RarityHelper.ArmorSet as : RarityHelper.ARMOR_SETS) {
            Map<RarityHelper.Rarity, RegistryObject<Item>> helmetMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> chestplateMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> leggingsMap = new LinkedHashMap<>();
            Map<RarityHelper.Rarity, RegistryObject<Item>> bootsMap = new LinkedHashMap<>();

            for (RarityHelper.Rarity r : RarityHelper.Rarity.values()) {
                String s = "_" + r.name().toLowerCase();

                if (as.helmet() != Items.AIR) {
                    helmetMap.put(r, ITEMS.register(as.name() + "_helmet" + s,
                        () -> new RarityArmorItem(as.material(), as.helmet(), r, ArmorItem.Type.HELMET, new Item.Properties())));
                }
                if (as.chestplate() != Items.AIR) {
                    chestplateMap.put(r, ITEMS.register(as.name() + "_chestplate" + s,
                        () -> new RarityArmorItem(as.material(), as.chestplate(), r, ArmorItem.Type.CHESTPLATE, new Item.Properties())));
                }
                if (as.leggings() != Items.AIR) {
                    leggingsMap.put(r, ITEMS.register(as.name() + "_leggings" + s,
                        () -> new RarityArmorItem(as.material(), as.leggings(), r, ArmorItem.Type.LEGGINGS, new Item.Properties())));
                }
                if (as.boots() != Items.AIR) {
                    bootsMap.put(r, ITEMS.register(as.name() + "_boots" + s,
                        () -> new RarityArmorItem(as.material(), as.boots(), r, ArmorItem.Type.BOOTS, new Item.Properties())));
                }
            }

            if (as.helmet() != Items.AIR) RARITY_MAP.put(as.helmet(), helmetMap);
            if (as.chestplate() != Items.AIR) RARITY_MAP.put(as.chestplate(), chestplateMap);
            if (as.leggings() != Items.AIR) RARITY_MAP.put(as.leggings(), leggingsMap);
            if (as.boots() != Items.AIR) RARITY_MAP.put(as.boots(), bootsMap);
        }

        // Bows and crossbows
        registerBow(Items.BOW, "bow");
        registerBow(Items.CROSSBOW, "crossbow");
    }

    private static void registerBow(Item baseItem, String name) {
        Map<RarityHelper.Rarity, RegistryObject<Item>> map = new LinkedHashMap<>();
        for (RarityHelper.Rarity r : RarityHelper.Rarity.values()) {
            String s = "_" + r.name().toLowerCase();
            map.put(r, ITEMS.register(name + s,
                () -> new RarityBowItem(baseItem, r, new Item.Properties())));
        }
        BOW_RARITY_MAP.put(baseItem, map);
        RARITY_MAP.put(baseItem, map);
    }

    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT || event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (Map<RarityHelper.Rarity, RegistryObject<Item>> rarityMap : RARITY_MAP.values()) {
                RegistryObject<Item> commonRO = rarityMap.get(RarityHelper.Rarity.COMMON);
                if (commonRO == null) continue;
                Item item = commonRO.get();
                boolean combat = item instanceof SwordItem || item instanceof ArmorItem || item instanceof BowItem || item instanceof CrossbowItem;
                boolean tools = item instanceof PickaxeItem || item instanceof ShovelItem ||
                               item instanceof AxeItem || item instanceof HoeItem;
                if (event.getTabKey() == CreativeModeTabs.COMBAT && combat) {
                    event.accept(item);
                } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES && tools) {
                    event.accept(item);
                }
            }
        }
    }
}
