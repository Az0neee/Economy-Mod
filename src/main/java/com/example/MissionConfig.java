package com.example;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.*;

public class MissionConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("economymod-missions");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String MISSIONS_PATH = "config/economymod_missions.json";
    private static final String PROGRESS_PATH = "config/economymod_mission_progress.json";

    public static class MissionDef {
        public String id;
        public String type;
        public String objective;
        public int targetCount;
        public int moneyReward;
        public List<String> itemRewards;
        public int xpReward;
        public int requiredLevel;
        public String description;
    }

    public static class ActiveMission {
        public int missionIndex;
        public int progress;
    }

    public static class PlayerMissionData {
        public Map<String, Integer> activeMissions = new HashMap<>();
        public Set<String> completedToday = new HashSet<>();
        public long lastDay = 0;
    }

    private static List<MissionDef> allMissions = new ArrayList<>();
    private static Map<UUID, PlayerMissionData> playerData = new HashMap<>();

    public static void init() {
        loadAllMissions();
        loadPlayerProgress();
        LOGGER.info("MissionConfig initialized with {} total mission definitions", allMissions.size());
    }

    private static void loadAllMissions() {
        File file = new File(MISSIONS_PATH);
        if (!file.exists()) {
            generateDefaultMissions();
            saveAllMissions();
        } else {
            try (FileReader reader = new FileReader(file)) {
                Type type = new TypeToken<List<MissionDef>>(){}.getType();
                allMissions = GSON.fromJson(reader, type);
                if (allMissions == null) allMissions = new ArrayList<>();
                LOGGER.info("Loaded {} mission definitions from file", allMissions.size());
            } catch (Exception e) {
                LOGGER.error("Failed to load missions, regenerating", e);
                generateDefaultMissions();
                saveAllMissions();
            }
        }
    }

    private static void saveAllMissions() {
        try (FileWriter writer = new FileWriter(MISSIONS_PATH)) {
            Type type = new TypeToken<List<MissionDef>>(){}.getType();
            GSON.toJson(allMissions, type, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save missions", e);
        }
    }

    private static void generateDefaultMissions() {
        allMissions.clear();

        addMission("gather_logs", "GATHER", "minecraft:oak_log", 16,
            50, List.of("minecraft:iron_ingot"), 5, 1,
            "Consigue 16 troncos (cualquier tipo)");
        addMission("gather_cobble", "GATHER", "minecraft:cobblestone", 32,
            30, List.of("minecraft:furnace"), 5, 1,
            "Consigue 32 piedras");
        addMission("gather_bread", "GATHER", "minecraft:bread", 16,
            40, List.of("minecraft:cooked_beef", "minecraft:cooked_beef", "minecraft:cooked_beef"), 8, 2,
            "Consigue 16 panes");
        addMission("gather_iron", "GATHER", "minecraft:iron_ingot", 8,
            100, List.of("minecraft:iron_pickaxe"), 15, 2,
            "Consigue 8 barras de hierro");
        addMission("kill_zombies", "KILL", "minecraft:zombie", 10,
            60, List.of("minecraft:iron_sword"), 10, 1,
            "Mata 10 zombies");
        addMission("kill_skeletons", "KILL", "minecraft:skeleton", 5,
            50, List.of("minecraft:bow"), 10, 1,
            "Mata 5 esqueletos");
        addMission("kill_spiders", "KILL", "minecraft:spider", 10,
            70, List.of("minecraft:iron_helmet"), 10, 2,
            "Mata 10 arañas");
        addMission("gather_wool", "GATHER", "minecraft:white_wool", 8,
            35, List.of("minecraft:bed"), 5, 1,
            "Consigue 8 lanas (cualquier color)");

        addMission("gather_iron2", "GATHER", "minecraft:iron_ingot", 32,
            300, List.of("minecraft:diamond_pickaxe"), 40, 4,
            "Consigue 32 barras de hierro");
        addMission("gather_gold", "GATHER", "minecraft:gold_ingot", 16,
            400, List.of("minecraft:golden_apple", "minecraft:golden_apple", "minecraft:golden_apple"), 50, 4,
            "Consigue 16 barras de oro");
        addMission("gather_diamonds", "GATHER", "minecraft:diamond", 8,
            600, List.of("minecraft:diamond_sword"), 60, 5,
            "Consigue 8 diamantes");
        addMission("kill_zombies2", "KILL", "minecraft:zombie", 20,
            200, List.of("minecraft:diamond_sword"), 30, 4,
            "Mata 20 zombies");
        addMission("kill_creepers", "KILL", "minecraft:creeper", 10,
            400, List.of("minecraft:diamond_chestplate"), 50, 5,
            "Mata 10 creepers");
        addMission("kill_endermen", "KILL", "minecraft:enderman", 5,
            300, List.of("minecraft:diamond_helmet"), 40, 5,
            "Mata 5 endermen");

        addMission("gather_diamond_block", "GATHER", "minecraft:diamond_block", 4,
            2000, List.of("minecraft:diamond_chestplate"), 100, 7,
            "Consigue 4 bloques de diamante");
        addMission("gather_obsidian", "GATHER", "minecraft:obsidian", 32,
            1000, List.of("minecraft:enchanting_table"), 80, 7,
            "Consigue 32 obsidianas");
        addMission("kill_creepers2", "KILL", "minecraft:creeper", 20,
            1000, List.of("minecraft:diamond_block"), 100, 7,
            "Mata 20 creepers");
        addMission("kill_skeletons2", "KILL", "minecraft:skeleton", 30,
            600, List.of("minecraft:diamond"), 80, 7,
            "Mata 30 esqueletos");

        addMission("gather_netherite", "GATHER", "minecraft:netherite_ingot", 4,
            5000, List.of("minecraft:netherite_pickaxe"), 200, 10,
            "Consigue 4 barras de netherita");
        addMission("gather_diamonds2", "GATHER", "minecraft:diamond", 16,
            3000, List.of("minecraft:netherite_sword"), 150, 10,
            "Consigue 16 diamantes");
        addMission("kill_blazes", "KILL", "minecraft:blaze", 10,
            2000, List.of("minecraft:netherite_ingot"), 150, 10,
            "Mata 10 blazes");
        addMission("kill_wither_skeletons", "KILL", "minecraft:wither_skeleton", 5,
            3000, List.of("minecraft:netherite_sword"), 200, 11,
            "Mata 5 esqueletos wither");

        addMission("kill_chickens", "KILL", "minecraft:chicken", 16,
            30, List.of("minecraft:feather", "minecraft:feather", "minecraft:feather"), 5, 1,
            "Mata 16 gallinas");
        addMission("gather_wheat", "GATHER", "minecraft:wheat", 32,
            35, List.of("minecraft:bread", "minecraft:bread"), 5, 2,
            "Consigue 32 trigo");

        addMission("gather_carrots", "GATHER", "minecraft:carrot", 32,
            50, List.of("minecraft:golden_carrot"), 10, 3,
            "Consigue 32 zanahorias");
        addMission("kill_cows", "KILL", "minecraft:cow", 10,
            40, List.of("minecraft:leather"), 10, 3,
            "Mata 10 vacas");
        addMission("gather_cactus", "GATHER", "minecraft:cactus", 16,
            45, List.of("minecraft:shears"), 10, 3,
            "Consigue 16 cactus");

        addMission("kill_witches", "KILL", "minecraft:witch", 5,
            300, List.of("minecraft:redstone"), 40, 6,
            "Mata 5 brujas");
        addMission("gather_pumpkin", "GATHER", "minecraft:pumpkin", 16,
            100, List.of("minecraft:pumpkin_pie", "minecraft:pumpkin_pie"), 25, 6,
            "Consigue 16 calabazas");
        addMission("gather_lapis", "GATHER", "minecraft:lapis_lazuli", 32,
            150, List.of("minecraft:lapis_block"), 30, 6,
            "Consigue 32 lapislazuli");

        addMission("kill_ghasts", "KILL", "minecraft:ghast", 10,
            800, List.of("minecraft:ghast_tear"), 60, 8,
            "Mata 10 ghasts");
        addMission("gather_quartz", "GATHER", "minecraft:quartz", 64,
            500, List.of("minecraft:netherite_scrap"), 50, 8,
            "Consigue 64 cuarzo del Nether");
        addMission("kill_hoglins", "KILL", "minecraft:hoglin", 10,
            600, List.of("minecraft:cooked_porkchop"), 55, 8,
            "Mata 10 hoglins");

        addMission("kill_wither", "KILL", "minecraft:wither", 1,
            5000, List.of("minecraft:nether_star"), 300, 12,
            "Mata al Wither");
        addMission("gather_shulker", "GATHER", "minecraft:shulker_shell", 2,
            3000, List.of("minecraft:shulker_box"), 200, 12,
            "Consigue 2 caparazones de shulker");

        LOGGER.info("Generated {} mission definitions", allMissions.size());
    }

    public static String getEntityDisplayName(String entityId) {
        switch (entityId) {
            case "minecraft:zombie": return "Zombi";
            case "minecraft:skeleton": return "Esqueleto";
            case "minecraft:spider": return "Araña";
            case "minecraft:creeper": return "Creeper";
            case "minecraft:enderman": return "Enderman";
            case "minecraft:blaze": return "Blaze";
            case "minecraft:wither_skeleton": return "Esqueleto Wither";
            case "minecraft:wither": return "Wither";
            case "minecraft:chicken": return "Gallina";
            case "minecraft:cow": return "Vaca";
            case "minecraft:ghast": return "Ghast";
            case "minecraft:hoglin": return "Hoglin";
            case "minecraft:witch": return "Bruja";
            default: {
                String[] parts = entityId.split(":");
                return parts.length > 1 ? parts[1] : entityId;
            }
        }
    }

    private static void addMission(String id, String type, String objective, int targetCount,
                                   int moneyReward, List<String> itemRewards, int xpReward,
                                   int requiredLevel, String description) {
        MissionDef m = new MissionDef();
        m.id = id;
        m.type = type;
        m.objective = objective;
        m.targetCount = targetCount;
        m.moneyReward = moneyReward;
        m.itemRewards = itemRewards;
        m.xpReward = xpReward;
        m.requiredLevel = requiredLevel;
        m.description = description;
        allMissions.add(m);
    }

    public static List<MissionDef> getDailyMissions(UUID playerId) {
        int playerLevel = TradeConfig.getPlayerLevel(playerId);
        long currentDay = TradeConfig.getCurrentDay();
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());

        if (currentDay != data.lastDay) {
            data.completedToday.clear();
            data.lastDay = currentDay;
            savePlayerProgress();
        }

        Random rand = new Random(currentDay * 100 + playerId.hashCode());

        List<MissionDef> eligible = new ArrayList<>();
        for (MissionDef m : allMissions) {
            if (m.requiredLevel <= playerLevel) {
                eligible.add(m);
            }
        }

        Collections.shuffle(eligible, rand);
        int count = Math.min(5, eligible.size());
        return new ArrayList<>(eligible.subList(0, count));
    }

    public static Set<String> getCompletedToday(UUID playerId) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        return new HashSet<>(data.completedToday);
    }

    public static List<MissionDef> getActiveMissionDefs(UUID playerId) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        List<MissionDef> result = new ArrayList<>();
        for (String missionId : data.activeMissions.keySet()) {
            for (MissionDef m : allMissions) {
                if (m.id.equals(missionId)) {
                    result.add(m);
                    break;
                }
            }
        }
        return result;
    }

    public static int getActiveMissionProgress(UUID playerId, String missionId) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        return data.activeMissions.getOrDefault(missionId, 0);
    }

    public static List<ActiveMission> getActiveMissions(UUID playerId) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        List<MissionDef> daily = getDailyMissions(playerId);
        List<ActiveMission> result = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : data.activeMissions.entrySet()) {
            String missionId = entry.getKey();
            int progress = entry.getValue();
            for (int i = 0; i < daily.size(); i++) {
                if (daily.get(i).id.equals(missionId)) {
                    ActiveMission am = new ActiveMission();
                    am.missionIndex = i;
                    am.progress = progress;
                    result.add(am);
                    break;
                }
            }
        }
        return result;
    }

    public static boolean acceptMission(UUID playerId, String missionId) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        if (data.activeMissions.size() >= 3) return false;

        List<MissionDef> daily = getDailyMissions(playerId);
        boolean found = false;
        for (MissionDef m : daily) {
            if (m.id.equals(missionId)) {
                found = true;
                break;
            }
        }
        if (!found) return false;

        if (data.activeMissions.containsKey(missionId)) return false;
        if (data.completedToday.contains(missionId)) return false;

        data.activeMissions.put(missionId, 0);
        savePlayerProgress();
        return true;
    }

    public static boolean completeMission(UUID playerId, String missionId, ServerPlayer player) {
        MissionDef mission = findMissionById(missionId);
        if (mission == null) return false;

        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        Integer currentProgress = data.activeMissions.get(missionId);
        if (currentProgress == null) return false;
        if (currentProgress < mission.targetCount) return false;

        EconomyMod.addMoney(player, mission.moneyReward);
        for (String rewardItem : mission.itemRewards) {
            ItemStack reward = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(rewardItem)));
            player.getInventory().add(reward);
        }
        TradeConfig.addTradeXP(playerId, mission.xpReward);

        data.activeMissions.remove(missionId);
        data.completedToday.add(missionId);
        savePlayerProgress();

        LOGGER.info("Player {} COMPLETED mission '{}'! Reward: ${}, {} XP",
            player.getName().getString(), missionId, mission.moneyReward, mission.xpReward);
        return true;
    }

    private static MissionDef findMissionById(String missionId) {
        for (MissionDef m : allMissions) {
            if (m.id.equals(missionId)) return m;
        }
        return null;
    }

    public static int depositItems(UUID playerId, String missionId, ServerPlayer player) {
        MissionDef mission = findMissionById(missionId);
        if (mission == null) return -1;

        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        if (!data.activeMissions.containsKey(missionId)) return -1;

        boolean anyLog = missionId.equals("gather_logs");
        boolean anyWool = missionId.equals("gather_wool");
        String itemId = mission.objective;

        int inInventory = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            String stackId = ForgeRegistries.ITEMS.getKey(stack.getItem()).toString();
            if ((anyLog && stackId.contains("_log")) ||
                (anyWool && stackId.contains("_wool")) ||
                stackId.equals(itemId)) {
                inInventory += stack.getCount();
            }
        }

        if (inInventory <= 0) return -1;

        int currentProgress = data.activeMissions.get(missionId);
        int needed = mission.targetCount - currentProgress;
        if (needed <= 0) return -1;

        int toDeposit = Math.min(inInventory, needed);
        int consumed = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            String stackId = ForgeRegistries.ITEMS.getKey(stack.getItem()).toString();
            boolean matches = (anyLog && stackId.contains("_log")) ||
                (anyWool && stackId.contains("_wool")) || stackId.equals(itemId);
            if (matches) {
                int toTake = Math.min(stack.getCount(), toDeposit - consumed);
                stack.shrink(toTake);
                consumed += toTake;
                if (consumed >= toDeposit) break;
            }
        }

        int newProgress = currentProgress + toDeposit;
        data.activeMissions.put(missionId, newProgress);
        savePlayerProgress();
        syncMissions(player);

        return newProgress;
    }

    public static boolean cancelMission(UUID playerId, String missionId) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        if (!data.activeMissions.containsKey(missionId)) return false;
        data.activeMissions.remove(missionId);
        savePlayerProgress();
        return true;
    }

    public static void updateKillProgress(UUID playerId, String entityType, ServerPlayer player) {
        PlayerMissionData data = playerData.computeIfAbsent(playerId, k -> new PlayerMissionData());
        boolean changed = false;

        for (Map.Entry<String, Integer> entry : data.activeMissions.entrySet()) {
            String missionId = entry.getKey();
            for (MissionDef m : allMissions) {
                if (m.id.equals(missionId) && m.type.equals("KILL") && m.objective.equals(entityType)) {
                    int newProgress = entry.getValue() + 1;
                    data.activeMissions.put(missionId, newProgress);
                    changed = true;
                    break;
                }
            }
        }

        if (changed) {
            savePlayerProgress();
            syncMissions(player);
        }
    }

    public static void syncMissions(ServerPlayer player) {
        UUID playerId = player.getUUID();
        List<MissionDef> daily = getDailyMissions(playerId);
        List<ActiveMission> active = getActiveMissions(playerId);

        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());

        buf.writeInt(daily.size());
        for (MissionDef m : daily) {
            buf.writeUtf(m.id);
            buf.writeUtf(m.type);
            buf.writeUtf(m.objective);
            buf.writeInt(m.targetCount);
            buf.writeInt(m.moneyReward);
            buf.writeInt(m.itemRewards.size());
            for (String item : m.itemRewards) {
                buf.writeUtf(item);
            }
            buf.writeInt(m.xpReward);
            buf.writeInt(m.requiredLevel);
            buf.writeUtf(m.description);
        }

        buf.writeInt(active.size());
        for (ActiveMission am : active) {
            buf.writeInt(am.missionIndex);
            buf.writeInt(am.progress);
        }

        // Build the packet data into a flat structure for serialization
        var data = new com.example.client.EconomyModClient.MissionListData();
        data.missionCount = daily.size();
        data.missions = new com.example.client.EconomyModClient.MissionEntry[daily.size()];
        for (int i = 0; i < daily.size(); i++) {
            MissionDef m = daily.get(i);
            var entry = new com.example.client.EconomyModClient.MissionEntry();
            entry.id = m.id;
            entry.type = m.type;
            entry.objective = m.objective;
            entry.targetCount = m.targetCount;
            entry.moneyReward = m.moneyReward;
            entry.itemRewardCount = m.itemRewards.size();
            entry.itemRewards = m.itemRewards.toArray(new String[0]);
            entry.xpReward = m.xpReward;
            entry.requiredLevel = m.requiredLevel;
            entry.description = m.description;
            data.missions[i] = entry;
        }
        data.activeCount = active.size();
        data.activeIndices = new int[active.size()];
        data.activeProgress = new int[active.size()];
        for (int i = 0; i < active.size(); i++) {
            data.activeIndices[i] = active.get(i).missionIndex;
            data.activeProgress[i] = active.get(i).progress;
        }

        ModNetworking.INSTANCE.send(
            net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
            new ModNetworking.MissionsSyncPacket(data)
        );
    }

    private static void loadPlayerProgress() {
        File file = new File(PROGRESS_PATH);
        if (!file.exists()) return;
        try (FileReader reader = new FileReader(file)) {
            Type type = new TypeToken<Map<String, PlayerMissionData>>(){}.getType();
            Map<String, PlayerMissionData> raw = GSON.fromJson(reader, type);
            if (raw == null) return;
            for (Map.Entry<String, PlayerMissionData> entry : raw.entrySet()) {
                playerData.put(UUID.fromString(entry.getKey()), entry.getValue());
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load mission progress", e);
        }
    }

    private static void savePlayerProgress() {
        Map<String, PlayerMissionData> raw = new HashMap<>();
        for (Map.Entry<UUID, PlayerMissionData> entry : playerData.entrySet()) {
            raw.put(entry.getKey().toString(), entry.getValue());
        }
        try (FileWriter writer = new FileWriter(PROGRESS_PATH)) {
            GSON.toJson(raw, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save mission progress", e);
        }
    }
}
