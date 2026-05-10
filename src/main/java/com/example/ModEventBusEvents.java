package com.example;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.UUID;

@EventBusSubscriber(modid = EconomyMod.MODID)
public class ModEventBusEvents {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();

        // Track kills for missions
        if (source.getEntity() instanceof ServerPlayer player) {
            String entityType = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
            MissionConfig.updateKillProgress(player.getUUID(), entityType, player);
        }

        // Money drops
        if (source.getEntity() instanceof ServerPlayer player) {
            int money = 5;
            if (entity instanceof Zombie || entity instanceof Skeleton) {
                money = 10;
            } else if (entity instanceof Creeper) {
                money = 15;
            } else if (entity instanceof Spider) {
                money = 8;
            } else if (entity instanceof EnderMan) {
                money = 20;
            } else if (entity instanceof EnderDragon) {
                money = 1000;
            } else if (entity instanceof WitherBoss) {
                money = 500;
            }

            EconomyMod.addMoney(player, money);
            player.sendSystemMessage(Component.literal("Has ganado " + money + " monedas!"));
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof WanderingTrader trader) {
            if (trader.hasCustomName() && "Comerciante".equals(trader.getName().getString())) {
                event.setCanceled(true);
                return;
            }
        }
        if (entity instanceof IronGolem golem) {
            if (golem.hasCustomName() && "Guardian".equals(golem.getName().getString())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof WanderingTrader trader) {
            if (trader.hasCustomName() && "Comerciante".equals(trader.getName().getString())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UUID playerId = player.getUUID();
            if (!EconomyMod.playerMoney.containsKey(playerId)) {
                EconomyMod.playerMoney.put(playerId, 0);
            }
            EconomyMod.syncMoney(player, EconomyMod.playerMoney.get(playerId));
            MissionConfig.syncMissions(player);
        }
    }

    @SubscribeEvent
    public static void onCommandsRegister(RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("money")
            .requires(source -> source.hasPermission(2))
            .executes(context -> {
                if (context.getSource().getEntity() instanceof ServerPlayer player) {
                    int money = EconomyMod.getMoney(player.getUUID());
                    int level = TradeConfig.getPlayerLevel(player.getUUID());
                    int xp = TradeConfig.getPlayerXP(player.getUUID());
                    context.getSource().sendSuccess(() -> Component.literal("Tu dinero: $" + money + ", Nivel " + level + ", XP " + xp), false);
                }
                return 1;
            })
            .then(Commands.literal("check")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(context -> {
                        ServerPlayer target = EntityArgument.getPlayer(context, "player");
                        int money = EconomyMod.getMoney(target.getUUID());
                        int level = TradeConfig.getPlayerLevel(target.getUUID());
                        int xp = TradeConfig.getPlayerXP(target.getUUID());
                        context.getSource().sendSuccess(() -> Component.literal(target.getName().getString() + ": $" + money + ", Nivel " + level + ", XP " + xp), false);
                        return 1;
                    })))
            .then(Commands.literal("give")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(context -> {
                        ServerPlayer target = EntityArgument.getPlayer(context, "player");
                        EconomyMod.addMoney(target, 100);
                        context.getSource().sendSuccess(() -> Component.literal("Dado 100 monedas a " + target.getName().getString()), true);
                        return 1;
                    })))
            .then(Commands.literal("take")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(context -> {
                        ServerPlayer target = EntityArgument.getPlayer(context, "player");
                        int current = EconomyMod.getMoney(target.getUUID());
                        int toTake = Math.min(100, current);
                        EconomyMod.removeMoney(target.getUUID(), toTake);
                        EconomyMod.syncMoney(target, EconomyMod.getMoney(target.getUUID()));
                        context.getSource().sendSuccess(() -> Component.literal("Quitado " + toTake + " monedas a " + target.getName().getString()), true);
                        return 1;
                    })))
        );
    }
}
