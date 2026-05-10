# Create EconomyMod.java
$content = @"
package com.example;

import net.fabricmc.api.ModInitializer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomyMod implements ModInitializer {
    public static final String MOD_ID = "economymod";
    public static final Map<UUID, Integer> PLAYER_MONEY = new HashMap<>();

    @Override
    public void onInitialize() {
    }

    public static int getMoney(UUID playerUuid) {
        return PLAYER_MONEY.getOrDefault(playerUuid, 0);
    }

    public static void addMoney(UUID playerUuid, int amount) {
        PLAYER_MONEY.merge(playerUuid, amount, Integer::sum);
    }

    public static void setMoney(UUID playerUuid, int amount) {
        PLAYER_MONEY.put(playerUuid, amount);
    }
}
"@
Set-Content -Path "C:\Users\Azoneee\Desktop\fabric-example-mod-26.1.2\src\main\java\com\example\EconomyMod.java" -Value $content -Encoding UTF8

# Create EconomyModClient.java
$content2 = @"
package com.example.client;

import com.example.EconomyMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

public class EconomyModClient implements ClientModInitializer {
    public static int displayMoney = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                displayMoney = EconomyMod.getMoney(client.player.getUuid());
            }
        });
    }
}
"@
Set-Content -Path "C:\Users\Azoneee\Desktop\fabric-example-mod-26.1.2\src\client\java\com\example\client\EconomyModClient.java" -Value $content2 -Encoding UTF8

# Create LivingEntityMixin.java
$content3 = @"
package com.example.mixin;

import com.example.EconomyMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends EntityType {
    public LivingEntityMixin() {
        super(null, null, false, false, false, false);
    }

    @Inject(method = "onDeath", at = @At("TAIL"))
    private void onDeath(DamageSource source, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        World world = entity.getWorld();

        if (!world.isClient) {
            if (source.getAttacker() instanceof PlayerEntity player) {
                int money = calculateMoney(entity);
                EconomyMod.addMoney(player.getUuid(), money);
            }
        }
    }

    private int calculateMoney(LivingEntity entity) {
        String entityName = entity.getType().getTranslationKey();
        if (entityName.contains("zombie") || entityName.contains("skeleton")) {
            return 10;
        } else if (entityName.contains("creeper")) {
            return 15;
        } else if (entityName.contains("spider")) {
            return 8;
        } else if (entityName.contains("enderman")) {
            return 20;
        } else if (entityName.contains("dragon")) {
            return 1000;
        } else if (entityName.contains("wither")) {
            return 500;
        }
        return 5;
    }
}
"@
Set-Content -Path "C:\Users\Azoneee\Desktop\fabric-example-mod-26.1.2\src\main\java\com\example\mixin\LivingEntityMixin.java" -Value $content3 -Encoding UTF8

# Create InGameHudMixin.java
$content4 = @"
package com.example.client.mixin;

import com.example.client.EconomyModClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void render(DrawContext context, float tickDelta, CallbackInfo ci) {
        int money = EconomyModClient.displayMoney;
        int screenWidth = context.getScaledWindowWidth();
        int x = screenWidth - 110;
        int y = 10;
        int width = 100;
        int height = 25;
        int offset = 8;

        context.fill(x + offset, y, x + width, y + 1, 0xFF4A4A4A);
        context.fill(x + width - offset, y, x + width, y + height, 0xFF4A4A4A);
        context.fill(x, y + height, x + width - offset, y + height + 1, 0xFF4A4A4A);
        context.fill(x, y, x + 1, y + height, 0xFF4A4A4A);

        context.fill(x + offset, y, x + width - offset, y + height, 0xAA2D2D2D);

        String moneyText = "$" + money;
        int textX = x + offset + 10;
        int textY = y + 8;
        context.drawText(null, moneyText, textX, textY, 0xFFFFFF, true);
    }
}
"@
Set-Content -Path "C:\Users\Azoneee\Desktop\fabric-example-mod-26.1.2\src\client\java\com\example\client\mixin\InGameHudMixin.java" -Value $content4 -Encoding UTF8

Write-Host "Files created successfully!"
