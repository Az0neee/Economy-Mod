package com.example.client;

import com.example.EconomyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EconomyMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() && event.getTarget() instanceof WanderingTrader trader) {
            if (trader.hasCustomName() && "Comerciante".equals(trader.getName().getString())) {
                Minecraft.getInstance().setScreen(new TraderScreen());
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        while (MissionHudOverlay.TOGGLE_KEY.consumeClick()) {
            MissionHudOverlay.showHud = !MissionHudOverlay.showHud;
        }
    }
}
