package com.example;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.*;

public class TradeConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("economymod-config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_PATH = "config/economymod_trades.json";
    private static final String DAILY_SEED_PATH = "config/economymod_daily_seed.txt";

    public static class TradeEntry {
        public String item;
        public int price;
        public int requiredLevel;
        public int stock;
        public List<String> kitItems;
        public String description;
        public int xpValue;

        public TradeEntry(String item, int price, int requiredLevel, int stock) {
            this.item = item;
            this.price = price;
            this.requiredLevel = requiredLevel;
            this.stock = stock;
            this.kitItems = null;
            this.description = null;
            this.xpValue = 0;
        }

        public TradeEntry(String item, int price, int requiredLevel, int stock, List<String> kitItems, String description) {
            this.item = item;
            this.price = price;
            this.requiredLevel = requiredLevel;
            this.stock = stock;
            this.kitItems = kitItems;
            this.description = description;
            this.xpValue = 0;
        }
    }

    private static List<TradeEntry> allTrades = new ArrayList<>();
    private static Map<Integer, List<TradeEntry>> tradesByLevel = new HashMap<>();
    private static Map<UUID, Integer> playerLevels = new HashMap<>();
    private static Map<UUID, Integer> playerXP = new HashMap<>();
    private static Map<UUID, Boolean> kitPurchased = new HashMap<>();
    private static Map<String, Integer> dailyStock = new HashMap<>();
    private static long currentDay = 0;

    public static int getXPForLevel(int level) {
        if (level <= 0) return 0;
        switch (level) {
            case 1: return 25;
            case 2: return 50;
            case 3: return 75;
            case 4: return 125;
            default:
                return (int) (180 * Math.pow(1.5, level - 5));
        }
    }

    public static void init() {
        loadOrCreateConfig();
        loadPlayerData();
        loadDailySeed();
    }

    private static void loadOrCreateConfig() {
        File configFile = new File(CONFIG_PATH);
        if (!configFile.exists()) {
            generateDefaultConfig();
            saveConfig();
        } else {
            loadConfig();
        }
        organizeTradesByLevel();
    }

    private static void generateDefaultConfig() {
        allTrades.clear();

        List<String> starterKitItems = new ArrayList<>();
        starterKitItems.add("minecraft:stone_pickaxe");
        starterKitItems.add("minecraft:stone_sword");
        starterKitItems.add("minecraft:stone_axe");
        for (int i = 0; i < 5; i++) starterKitItems.add("minecraft:bread");
        for (int i = 0; i < 16; i++) starterKitItems.add("minecraft:torch");

        TradeEntry kit = new TradeEntry("minecraft:chest", 0, 0, 1, starterKitItems,
            "Incluye: Pico/Piedra, Espada/Piedra, Hacha/Piedra, 5 Panes, 16 Antorchas");
        kit.xpValue = 25;
        allTrades.add(kit);

        addTrade("minecraft:stone_pickaxe", 100, 1, 5, "Herramienta de piedra", 5);
        addTrade("minecraft:stone_sword", 100, 1, 5, "Espada de piedra", 5);
        addTrade("minecraft:stone_axe", 100, 1, 5, "Hacha de piedra", 5);
        addTrade("minecraft:stone_shovel", 80, 1, 5, "Pala de piedra", 4);
        addTrade("minecraft:stone_hoe", 80, 1, 5, "Azada de piedra", 4);
        addTrade("minecraft:leather_helmet", 150, 1, 5, "Casco de cuero", 8);
        addTrade("minecraft:leather_chestplate", 200, 1, 5, "Pechera de cuero", 10);
        addTrade("minecraft:leather_leggings", 175, 1, 5, "Pantalones de cuero", 9);
        addTrade("minecraft:leather_boots", 125, 1, 5, "Botas de cuero", 7);
        addTrade("minecraft:bread", 10, 1, 10, "Pan fresco", 3);
        addTrade("minecraft:cooked_beef", 15, 1, 10, "Carne cocinada", 4);
        addTrade("minecraft:oak_log", 20, 1, 10, "Tronco de roble", 2);
        addTrade("minecraft:spruce_log", 20, 1, 10, "Tronco de abeto", 2);
        addTrade("minecraft:oak_sapling", 15, 1, 5, "Plantula de roble", 2);
        addTrade("minecraft:wheat_seeds", 10, 1, 5, "Semillas de trigo", 1);
        addTrade("minecraft:carrot", 15, 1, 5, "Zanahoria", 2);
        addTrade("minecraft:potato", 15, 1, 5, "Papa", 2);
        addTrade("minecraft:coal", 30, 1, 10, "Carbon para horno", 3);
        addTrade("minecraft:torch", 5, 1, 20, "Antorcha para iluminar", 1);

        addTrade("minecraft:iron_pickaxe", 500, 2, 5, "Pico de hierro basico", 15);
        addTrade("minecraft:iron_sword", 500, 2, 5, "Espada de hierro", 15);
        addTrade("minecraft:iron_axe", 500, 2, 5, "Hacha de hierro", 15);
        addTrade("minecraft:iron_shovel", 400, 2, 5, "Pala de hierro", 12);
        addTrade("minecraft:iron_hoe", 400, 2, 5, "Azada de hierro", 12);
        addTrade("minecraft:iron_ingot", 200, 2, 10, "Barra de hierro", 10);
        addTrade("minecraft:birch_log", 30, 2, 10, "Tronco de abedul", 2);
        addTrade("minecraft:jungle_log", 30, 2, 10, "Tronco de jungla", 2);
        addTrade("minecraft:glass", 50, 2, 10, "Vidrio", 3);
        addTrade("minecraft:crafting_table", 15, 2, 5, "Mesa de trabajo", 3);
        addTrade("minecraft:furnace", 150, 2, 5, "Horno", 5);
        addTrade("minecraft:chest", 80, 2, 5, "Cofre de madera", 3);
        addTrade("minecraft:bread", 10, 2, 15, "Pan fresco", 3);
        addTrade("minecraft:coal", 30, 2, 15, "Carbon", 3);

        addTrade("minecraft:iron_pickaxe", 5000, 3, 5, "Pico de hierro duradebero", 20);
        addTrade("minecraft:iron_sword", 5000, 3, 5, "Espada de hierro", 20);
        addTrade("minecraft:iron_axe", 5000, 3, 5, "Hacha de hierro", 20);
        addTrade("minecraft:iron_helmet", 6000, 3, 3, "Casco de hierro", 25);
        addTrade("minecraft:iron_chestplate", 8000, 3, 3, "Pechera de hierro", 35);
        addTrade("minecraft:iron_leggings", 7000, 3, 3, "Pantalones de hierro", 30);
        addTrade("minecraft:iron_boots", 5000, 3, 3, "Botas de hierro", 20);
        addTrade("minecraft:iron_block", 4500, 3, 5, "Bloque de hierro", 30);
        addTrade("minecraft:bucket", 300, 3, 3, "Cubo de hierro", 8);
        addTrade("minecraft:water_bucket", 350, 3, 3, "Cubo de agua", 8);

        for (int level = 4; level <= 6; level++) {
            addTrade("minecraft:iron_pickaxe", 5000 + (level-3)*1000, level, 5, "Pico de hierro reforzado", 20);
            addTrade("minecraft:iron_sword", 5000 + (level-3)*1000, level, 5, "Espada de hierro", 20);
            addTrade("minecraft:iron_chestplate", 8000 + (level-3)*1000, level, 3, "Pechera de hierro", 35);
            addTrade("minecraft:gold_ingot", 800, level, 10, "Barra de oro", 12);
            addTrade("minecraft:copper_ingot", 400, level, 10, "Barra de cobre", 8);
            addTrade("minecraft:golden_apple", 1000, level, 3, "Manzana dorada", 25);
        }

        for (int level = 7; level <= 9; level++) {
            addTrade("minecraft:diamond_pickaxe", 15000 + (level-6)*2000, level, 2, "Pico de diamante", 50);
            addTrade("minecraft:diamond_sword", 15000 + (level-6)*2000, level, 2, "Espada de diamante", 50);
            addTrade("minecraft:enchanting_table", 50000, level, 1, "Mesa de encantamientos", 80);
            addTrade("minecraft:anvil", 40000, level, 1, "Yunque de hierro", 60);
            addTrade("minecraft:obsidian", 500, level, 10, "Obsidiana para portal", 10);
        }

        for (int level = 10; level <= 12; level++) {
            addTrade("minecraft:diamond_pickaxe", 15000, level, 5, "Pico de diamante", 50);
            addTrade("minecraft:diamond_sword", 15000, level, 5, "Espada de diamante", 50);
            addTrade("minecraft:diamond_axe", 15000, level, 5, "Hacha de diamante", 50);
            addTrade("minecraft:diamond_helmet", 18000, level, 3, "Casco de diamante", 75);
            addTrade("minecraft:diamond_chestplate", 24000, level, 3, "Pechera de diamante", 100);
            addTrade("minecraft:diamond_leggings", 21000, level, 3, "Pantalones de diamante", 85);
            addTrade("minecraft:diamond_boots", 15000, level, 3, "Botas de diamante", 65);
            addTrade("minecraft:diamond", 1200, level, 10, "Diamante", 30);
            addTrade("minecraft:diamond_block", 10800, level, 5, "Bloque de diamante", 50);
        }

        for (int level = 13; level <= 14; level++) {
            addTrade("minecraft:diamond_pickaxe", 15000, level, 5, "Pico de diamante", 50);
            addTrade("minecraft:diamond_sword", 15000, level, 5, "Espada de diamante", 50);
            addTrade("minecraft:enchanted_book", 20000, level, 2, "Libro encantado", 100);
            addTrade("minecraft:lapis_lazuli", 200, level, 20, "Lapislazuli para encantar", 5);
            addTrade("minecraft:experience_bottle", 3000, level, 5, "Botella de experiencia", 50);
        }

        for (int level = 15; level <= 20; level++) {
            addTrade("minecraft:netherite_pickaxe", 30000 + (level-14)*5000, level, 2, "Pico de netherita", 150);
            addTrade("minecraft:netherite_sword", 30000 + (level-14)*5000, level, 2, "Espada de netherita", 150);
            addTrade("minecraft:netherite_axe", 30000 + (level-14)*5000, level, 2, "Hacha de netherita", 150);
            addTrade("minecraft:netherite_helmet", 35000 + (level-14)*5000, level, 1, "Casco de netherita", 200);
            addTrade("minecraft:netherite_chestplate", 45000 + (level-14)*5000, level, 1, "Pechera de netherita", 250);
            addTrade("minecraft:netherite_leggings", 40000 + (level-14)*5000, level, 1, "Pantalones de netherita", 225);
            addTrade("minecraft:netherite_boots", 30000 + (level-14)*5000, level, 1, "Botas de netherita", 175);
            addTrade("minecraft:netherite_ingot", 25000 + (level-14)*5000, level, 3, "Barra de netherita", 200);
            addTrade("minecraft:ancient_debris", 50000, level, 2, "Escombros antiguos", 250);
        }

        for (int level = 20; level <= 30; level++) {
            addTrade("minecraft:netherite_pickaxe", 50000, level, 3, "Pico de netherita", 150);
            addTrade("minecraft:netherite_sword", 50000, level, 3, "Espada de netherita", 150);
            addTrade("minecraft:enchanted_book", 30000 + level*1000, level, 2, "Libro encantado nivel " + level, 120);
            addTrade("minecraft:enchanted_golden_apple", 1000, level, 5, "Manzana encantada", 30);
            addTrade("minecraft:nether_star", 100000, level, 1, "Estrella del Nether", 500);
        }

        LOGGER.info("Generated default trade config with " + allTrades.size() + " trades");
    }

    private static void addTrade(String item, int price, int level, int stock, String desc) {
        allTrades.add(new TradeEntry(item, price, level, stock, null, desc));
    }

    private static void addTrade(String item, int price, int level, int stock, String desc, int xpValue) {
        TradeEntry entry = new TradeEntry(item, price, level, stock, null, desc);
        entry.xpValue = xpValue;
        allTrades.add(entry);
    }

    private static void saveConfig() {
        try (FileWriter writer = new FileWriter(CONFIG_PATH)) {
            Type listType = new TypeToken<List<TradeEntry>>(){}.getType();
            GSON.toJson(allTrades, listType, writer);
            LOGGER.info("Saved trade config to " + CONFIG_PATH);
        } catch (Exception e) {
            LOGGER.error("Failed to save config", e);
        }
    }

    private static void loadConfig() {
        try (FileReader reader = new FileReader(CONFIG_PATH)) {
            Type listType = new TypeToken<List<TradeEntry>>(){}.getType();
            allTrades = GSON.fromJson(reader, listType);
            LOGGER.info("Loaded trade config with " + allTrades.size() + " trades");
        } catch (Exception e) {
            LOGGER.error("Failed to load config, regenerating", e);
            generateDefaultConfig();
            saveConfig();
        }
    }

    private static void organizeTradesByLevel() {
        tradesByLevel.clear();
        for (TradeEntry trade : allTrades) {
            tradesByLevel.computeIfAbsent(trade.requiredLevel, k -> new ArrayList<>()).add(trade);
        }
    }

    public static List<TradeEntry> getDailyTradesForLevel(int level) {
        long seed = currentDay * 1000 + level;
        Random rand = new Random(seed);
        List<TradeEntry> levelTrades = tradesByLevel.getOrDefault(level, new ArrayList<>());
        if (levelTrades.isEmpty()) return new ArrayList<>();
        List<TradeEntry> shuffled = new ArrayList<>(levelTrades);
        Collections.shuffle(shuffled, rand);
        int numToPick = Math.min(5, shuffled.size());
        return shuffled.subList(0, numToPick);
    }

    public static List<TradeEntry> getAllTrades() {
        return new ArrayList<>(allTrades);
    }

    public static int getStockForTrade(TradeEntry trade, int level) {
        String key = level + "-" + trade.item;
        if (!dailyStock.containsKey(key)) {
            dailyStock.put(key, trade.stock);
        }
        return dailyStock.get(key);
    }

    public static void reduceStock(TradeEntry trade, int level, int quantity) {
        String key = level + "-" + trade.item;
        int current = dailyStock.getOrDefault(key, trade.stock);
        int newStock = Math.max(0, current - quantity);
        dailyStock.put(key, newStock);
        saveDailyStock();
    }

    public static boolean hasKitBeenPurchased(UUID playerId) {
        return kitPurchased.getOrDefault(playerId, false);
    }

    public static void setKitPurchased(UUID playerId) {
        kitPurchased.put(playerId, true);
        playerLevels.put(playerId, 1);
        playerXP.put(playerId, 0);
        savePlayerData();
        LOGGER.info("Player {} purchased kit, set to level 1 with 0 XP", playerId);
    }

    public static long getCurrentDay() {
        return currentDay;
    }

    public static void setCurrentDay(long day) {
        if (day != currentDay) {
            currentDay = day;
            dailyStock.clear();
            saveDailySeed();
            saveDailyStock();
            LOGGER.info("New day started! Day " + day + " - trades and stock refreshed");
        }
    }

    private static void loadDailySeed() {
        File seedFile = new File(DAILY_SEED_PATH);
        if (seedFile.exists()) {
            try (FileReader reader = new FileReader(seedFile)) {
                char[] chars = new char[20];
                int len = reader.read(chars);
                currentDay = Long.parseLong(new String(chars, 0, len).trim());
            } catch (Exception e) {
                currentDay = 0;
            }
        } else {
            currentDay = 0;
        }
    }

    private static void saveDailySeed() {
        try (FileWriter writer = new FileWriter(DAILY_SEED_PATH)) {
            writer.write(String.valueOf(currentDay));
        } catch (Exception e) {
            LOGGER.error("Failed to save daily seed", e);
        }
    }

    private static void loadDailyStock() {
        File stockFile = new File("config/economymod_daily_stock.json");
        if (stockFile.exists()) {
            try (FileReader reader = new FileReader(stockFile)) {
                Type type = new TypeToken<Map<String, Integer>>(){}.getType();
                Map<String, Integer> data = GSON.fromJson(reader, type);
                dailyStock = new HashMap<>(data);
            } catch (Exception e) {
                dailyStock = new HashMap<>();
            }
        }
    }

    private static void saveDailyStock() {
        try (FileWriter writer = new FileWriter("config/economymod_daily_stock.json")) {
            GSON.toJson(dailyStock, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save daily stock", e);
        }
    }

    public static int getPlayerLevel(UUID playerId) {
        return playerLevels.getOrDefault(playerId, 0);
    }

    public static void addTradeXP(UUID playerId, int xp) {
        int currentXP = playerXP.getOrDefault(playerId, 0);
        int level = playerLevels.getOrDefault(playerId, 0);
        currentXP += xp;
        int xpForNext = getXPForLevel(level + 1);
        while (currentXP >= xpForNext && level < 100) {
            currentXP -= xpForNext;
            level++;
            xpForNext = getXPForLevel(level + 1);
        }
        playerXP.put(playerId, currentXP);
        playerLevels.put(playerId, level);
        savePlayerData();
    }

    public static int getPlayerXP(UUID playerId) {
        return playerXP.getOrDefault(playerId, 0);
    }

    private static void loadPlayerData() {
        File playerFile = new File("config/economymod_players.json");
        if (playerFile.exists()) {
            try (FileReader reader = new FileReader(playerFile)) {
                Type type = new TypeToken<Map<String, PlayerData>>(){}.getType();
                Map<String, PlayerData> data = GSON.fromJson(reader, type);
                for (Map.Entry<String, PlayerData> entry : data.entrySet()) {
                    UUID uuid = UUID.fromString(entry.getKey());
                    playerLevels.put(uuid, entry.getValue().level);
                    playerXP.put(uuid, entry.getValue().xp);
                    kitPurchased.put(uuid, entry.getValue().kitPurchased);
                }
            } catch (Exception e) {
                LOGGER.error("Failed to load player data", e);
            }
        }
        loadDailyStock();
    }

    private static void savePlayerData() {
        Map<String, PlayerData> data = new HashMap<>();
        for (UUID uuid : playerLevels.keySet()) {
            PlayerData pd = new PlayerData();
            pd.level = playerLevels.get(uuid);
            pd.xp = playerXP.getOrDefault(uuid, 0);
            pd.kitPurchased = kitPurchased.getOrDefault(uuid, false);
            data.put(uuid.toString(), pd);
        }
        try (FileWriter writer = new FileWriter("config/economymod_players.json")) {
            GSON.toJson(data, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save player data", e);
        }
    }

    static class PlayerData {
        int level;
        int xp;
        boolean kitPurchased;
    }

    public static Item getItemFromId(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    public static String formatItemName(String itemId) {
        String name = itemId.split(":")[1].replace("_", " ");
        String[] parts = name.split(" ");
        StringBuilder formatted = new StringBuilder();
        for (String part : parts) {
            if (part.length() > 0) {
                formatted.append(Character.toUpperCase(part.charAt(0)))
                       .append(part.substring(1))
                       .append(" ");
            }
        }
        return formatted.toString().trim();
    }
}
