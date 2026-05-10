@echo off
echo Creating Java files...

mkdir "src\main\java\com\example" 2>nul
mkdir "src\client\java\com\example\client" 2>nul
mkdir "src\main\java\com\example\mixin" 2>nul
mkdir "src\client\java\com\example\client\mixin" 2>nul

echo package com.example; > "src\main\java\com\example\EconomyMod.java"
echo. >> "src\main\java\com\example\EconomyMod.java"
echo import net.fabricmc.api.ModInitializer; >> "src\main\java\com\example\EconomyMod.java"
echo import java.util.HashMap; >> "src\main\java\com\example\EconomyMod.java"
echo import java.util.Map; >> "src\main\java\com\example\EconomyMod.java"
echo import java.util.UUID; >> "src\main\java\com\example\EconomyMod.java"
echo. >> "src\main\java\com\example\EconomyMod.java"
echo public class EconomyMod implements ModInitializer { >> "src\main\java\com\example\EconomyMod.java"
echo     public static final String MOD_ID = "economymod"; >> "src\main\java\com\example\EconomyMod.java"
echo     public static final Map^<UUID, Integer^> PLAYER_MONEY = new HashMap^<^>(); >> "src\main\java\com\example\EconomyMod.java"
echo. >> "src\main\java\com\example\EconomyMod.java"
echo     @Override >> "src\main\java\com\example\EconomyMod.java"
echo     public void onInitialize() { } >> "src\main\java\com\example\EconomyMod.java"
echo. >> "src\main\java\com\example\EconomyMod.java"
echo     public static int getMoney(UUID playerUuid) { >> "src\main\java\com\example\EconomyMod.java"
echo         return PLAYER_MONEY.getOrDefault(playerUuid, 0); >> "src\main\java\com\example\EconomyMod.java"
echo     } >> "src\main\java\com\example\EconomyMod.java"
echo. >> "src\main\java\com\example\EconomyMod.java"
echo     public static void addMoney(UUID playerUuid, int amount) { >> "src\main\java\com\example\EconomyMod.java"
echo         PLAYER_MONEY.merge(playerUuid, amount, Integer::sum); >> "src\main\java\com\example\EconomyMod.java"
echo     } >> "src\main\java\com\example\EconomyMod.java"
echo. >> "src\main\java\com\example\EconomyMod.java"
echo     public static void setMoney(UUID playerUuid, int amount) { >> "src\main\java\com\example\EconomyMod.java"
echo         PLAYER_MONEY.put(playerUuid, amount); >> "src\main\java\com\example\EconomyMod.java"
echo     } >> "src\main\java\com\example\EconomyMod.java"
echo } >> "src\main\java\com\example\EconomyMod.java"

echo Done!
pause
