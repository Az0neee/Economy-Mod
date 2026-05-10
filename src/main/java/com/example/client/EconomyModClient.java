package com.example.client;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EconomyModClient {
    public static final String MOD_ID = "economymod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static int displayMoney = 0;

    public static List<MissionData> availableMissions = new ArrayList<>();
    public static Set<Integer> activeMissionIndices = new HashSet<>();
    public static Map<Integer, Integer> missionProgress = new HashMap<>();

    public static class MissionData {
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

    // Flat data transfer objects for network serialization
    public static class MissionEntry {
        public String id;
        public String type;
        public String objective;
        public int targetCount;
        public int moneyReward;
        public int itemRewardCount;
        public String[] itemRewards;
        public int xpReward;
        public int requiredLevel;
        public String description;
    }

    public static class MissionListData {
        public int missionCount;
        public MissionEntry[] missions;
        public int activeCount;
        public int[] activeIndices;
        public int[] activeProgress;
    }
}
