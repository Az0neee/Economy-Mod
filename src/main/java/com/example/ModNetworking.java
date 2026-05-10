package com.example;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetworking {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(EconomyMod.MODID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    private static int id = 0;

    public static void register() {
        INSTANCE.registerMessage(id++, BuyItemPacket.class, BuyItemPacket::encode, BuyItemPacket::decode, BuyItemPacket::handle);
        INSTANCE.registerMessage(id++, AcceptMissionPacket.class, AcceptMissionPacket::encode, AcceptMissionPacket::decode, AcceptMissionPacket::handle);
        INSTANCE.registerMessage(id++, CompleteMissionPacket.class, CompleteMissionPacket::encode, CompleteMissionPacket::decode, CompleteMissionPacket::handle);
        INSTANCE.registerMessage(id++, RequestMissionsPacket.class, RequestMissionsPacket::encode, RequestMissionsPacket::decode, RequestMissionsPacket::handle);
        INSTANCE.registerMessage(id++, DepositItemsPacket.class, DepositItemsPacket::encode, DepositItemsPacket::decode, DepositItemsPacket::handle);
        INSTANCE.registerMessage(id++, CancelMissionPacket.class, CancelMissionPacket::encode, CancelMissionPacket::decode, CancelMissionPacket::handle);
        INSTANCE.registerMessage(id++, MoneySyncPacket.class, MoneySyncPacket::encode, MoneySyncPacket::decode, MoneySyncPacket::handle);
        INSTANCE.registerMessage(id++, MissionsSyncPacket.class, MissionsSyncPacket::encode, MissionsSyncPacket::decode, MissionsSyncPacket::handle);
    }

    // ========== Client -> Server packets ==========

    public static class BuyItemPacket {
        public final int tradeLevel;
        public final int tradeIndex;
        public final int quantity;

        public BuyItemPacket(int tradeLevel, int tradeIndex, int quantity) {
            this.tradeLevel = tradeLevel;
            this.tradeIndex = tradeIndex;
            this.quantity = quantity;
        }

        public static void encode(BuyItemPacket pkt, FriendlyByteBuf buf) {
            buf.writeInt(pkt.tradeLevel);
            buf.writeInt(pkt.tradeIndex);
            buf.writeInt(pkt.quantity);
        }

        public static BuyItemPacket decode(FriendlyByteBuf buf) {
            return new BuyItemPacket(buf.readInt(), buf.readInt(), buf.readInt());
        }

        public static void handle(BuyItemPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    EconomyMod.buyItem(player, pkt.tradeLevel, pkt.tradeIndex, pkt.quantity);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class AcceptMissionPacket {
        public final String missionId;

        public AcceptMissionPacket(String missionId) {
            this.missionId = missionId;
        }

        public static void encode(AcceptMissionPacket pkt, FriendlyByteBuf buf) {
            buf.writeUtf(pkt.missionId);
        }

        public static AcceptMissionPacket decode(FriendlyByteBuf buf) {
            return new AcceptMissionPacket(buf.readUtf());
        }

        public static void handle(AcceptMissionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    boolean accepted = MissionConfig.acceptMission(player.getUUID(), pkt.missionId);
                    if (accepted) {
                        MissionConfig.syncMissions(player);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class CompleteMissionPacket {
        public final String missionId;

        public CompleteMissionPacket(String missionId) {
            this.missionId = missionId;
        }

        public static void encode(CompleteMissionPacket pkt, FriendlyByteBuf buf) {
            buf.writeUtf(pkt.missionId);
        }

        public static CompleteMissionPacket decode(FriendlyByteBuf buf) {
            return new CompleteMissionPacket(buf.readUtf());
        }

        public static void handle(CompleteMissionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    boolean completed = MissionConfig.completeMission(player.getUUID(), pkt.missionId, player);
                    if (completed) {
                        MissionConfig.syncMissions(player);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class RequestMissionsPacket {
        public static void encode(RequestMissionsPacket pkt, FriendlyByteBuf buf) {}

        public static RequestMissionsPacket decode(FriendlyByteBuf buf) {
            return new RequestMissionsPacket();
        }

        public static void handle(RequestMissionsPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    MissionConfig.syncMissions(player);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class DepositItemsPacket {
        public final String missionId;

        public DepositItemsPacket(String missionId) {
            this.missionId = missionId;
        }

        public static void encode(DepositItemsPacket pkt, FriendlyByteBuf buf) {
            buf.writeUtf(pkt.missionId);
        }

        public static DepositItemsPacket decode(FriendlyByteBuf buf) {
            return new DepositItemsPacket(buf.readUtf());
        }

        public static void handle(DepositItemsPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    int result = MissionConfig.depositItems(player.getUUID(), pkt.missionId, player);
                    if (result > 0) {
                        MissionConfig.syncMissions(player);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class CancelMissionPacket {
        public final String missionId;

        public CancelMissionPacket(String missionId) {
            this.missionId = missionId;
        }

        public static void encode(CancelMissionPacket pkt, FriendlyByteBuf buf) {
            buf.writeUtf(pkt.missionId);
        }

        public static CancelMissionPacket decode(FriendlyByteBuf buf) {
            return new CancelMissionPacket(buf.readUtf());
        }

        public static void handle(CancelMissionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    boolean cancelled = MissionConfig.cancelMission(player.getUUID(), pkt.missionId);
                    if (cancelled) {
                        MissionConfig.syncMissions(player);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    // ========== Server -> Client packets ==========

    public static class MoneySyncPacket {
        public final int money;

        public MoneySyncPacket(int money) {
            this.money = money;
        }

        public static void encode(MoneySyncPacket pkt, FriendlyByteBuf buf) {
            buf.writeInt(pkt.money);
        }

        public static MoneySyncPacket decode(FriendlyByteBuf buf) {
            return new MoneySyncPacket(buf.readInt());
        }

        public static void handle(MoneySyncPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                var client = net.minecraft.client.Minecraft.getInstance();
                com.example.client.EconomyModClient.displayMoney = pkt.money;
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class MissionsSyncPacket {
        public final com.example.client.EconomyModClient.MissionListData data;

        public MissionsSyncPacket(com.example.client.EconomyModClient.MissionListData data) {
            this.data = data;
        }

        public static void encode(MissionsSyncPacket pkt, FriendlyByteBuf buf) {
            var data = pkt.data;
            buf.writeInt(data.missionCount);
            for (int i = 0; i < data.missionCount; i++) {
                var m = data.missions[i];
                buf.writeUtf(m.id);
                buf.writeUtf(m.type);
                buf.writeUtf(m.objective);
                buf.writeInt(m.targetCount);
                buf.writeInt(m.moneyReward);
                buf.writeInt(m.itemRewardCount);
                for (int j = 0; j < m.itemRewardCount; j++) {
                    buf.writeUtf(m.itemRewards[j]);
                }
                buf.writeInt(m.xpReward);
                buf.writeInt(m.requiredLevel);
                buf.writeUtf(m.description);
            }
            buf.writeInt(data.activeCount);
            for (int i = 0; i < data.activeCount; i++) {
                buf.writeInt(data.activeIndices[i]);
                buf.writeInt(data.activeProgress[i]);
            }
        }

        public static MissionsSyncPacket decode(FriendlyByteBuf buf) {
            var data = new com.example.client.EconomyModClient.MissionListData();
            data.missionCount = buf.readInt();
            data.missions = new com.example.client.EconomyModClient.MissionEntry[data.missionCount];
            for (int i = 0; i < data.missionCount; i++) {
                var m = new com.example.client.EconomyModClient.MissionEntry();
                m.id = buf.readUtf();
                m.type = buf.readUtf();
                m.objective = buf.readUtf();
                m.targetCount = buf.readInt();
                m.moneyReward = buf.readInt();
                m.itemRewardCount = buf.readInt();
                m.itemRewards = new String[m.itemRewardCount];
                for (int j = 0; j < m.itemRewardCount; j++) {
                    m.itemRewards[j] = buf.readUtf();
                }
                m.xpReward = buf.readInt();
                m.requiredLevel = buf.readInt();
                m.description = buf.readUtf();
                data.missions[i] = m;
            }
            data.activeCount = buf.readInt();
            data.activeIndices = new int[data.activeCount];
            data.activeProgress = new int[data.activeCount];
            for (int i = 0; i < data.activeCount; i++) {
                data.activeIndices[i] = buf.readInt();
                data.activeProgress[i] = buf.readInt();
            }
            return new MissionsSyncPacket(data);
        }

        public static void handle(MissionsSyncPacket pkt, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                var client = net.minecraft.client.Minecraft.getInstance();
                var data = pkt.data;
                com.example.client.EconomyModClient.availableMissions.clear();
                ((java.util.ArrayList) com.example.client.EconomyModClient.availableMissions).ensureCapacity(data.missionCount);
                for (int i = 0; i < data.missionCount; i++) {
                    var m = data.missions[i];
                    var md = new com.example.client.EconomyModClient.MissionData();
                    md.id = m.id;
                    md.type = m.type;
                    md.objective = m.objective;
                    md.targetCount = m.targetCount;
                    md.moneyReward = m.moneyReward;
                    md.itemRewards = new java.util.ArrayList<>();
                    for (int j = 0; j < m.itemRewardCount; j++) {
                        md.itemRewards.add(m.itemRewards[j]);
                    }
                    md.xpReward = m.xpReward;
                    md.requiredLevel = m.requiredLevel;
                    md.description = m.description;
                    com.example.client.EconomyModClient.availableMissions.add(md);
                }
                com.example.client.EconomyModClient.activeMissionIndices.clear();
                com.example.client.EconomyModClient.missionProgress.clear();
                for (int i = 0; i < data.activeCount; i++) {
                    com.example.client.EconomyModClient.activeMissionIndices.add(data.activeIndices[i]);
                    com.example.client.EconomyModClient.missionProgress.put(data.activeIndices[i], data.activeProgress[i]);
                }
                if (client.screen instanceof com.example.client.MissionScreen) {
                    ((com.example.client.MissionScreen) client.screen).refresh();
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
