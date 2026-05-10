package com.example;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@EventBusSubscriber(modid = EconomyMod.MODID)
public class TraderManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("economymod-trader");
    private static boolean initialized = false;

    public static void init() {
        // Called during common setup, actual work happens in events
    }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel world) {
            if (world.dimension() == Level.OVERWORLD && !initialized) {
                initialized = true;
                BlockPos doorPos = new BlockPos(0, 64, -5);
                boolean houseExists = world.getBlockState(doorPos).getBlock() == Blocks.OAK_DOOR;

                if (!houseExists) {
                    BlockPos surfacePos = findSurfacePos(world, 0, 0);
                    if (world.getBlockState(surfacePos).getBlock() == Blocks.WATER) {
                        createNaturalIslandAndBridge(world, surfacePos);
                    } else {
                        buildBeautifulHouse(world, surfacePos);
                    }
                    LOGGER.info("Built new house at spawn");
                } else {
                    LOGGER.info("House already exists at spawn, skipping build");
                }

                spawnTraderAndGolems(world);
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel world)) return;
        if (world.dimension() != Level.OVERWORLD) return;

        // Track day changes
        long currentDay = world.getDayTime() / 24000;
        if (currentDay != TradeConfig.getCurrentDay()) {
            TradeConfig.setCurrentDay(currentDay);
        }

        checkAndTeleportEntities(world);
        dismountTraderIfRiding(world);
    }

    private static BlockPos findSurfacePos(ServerLevel world, int x, int z) {
        BlockPos pos = new BlockPos(x, world.getMaxBuildHeight(), z);
        while (pos.getY() > world.getMinBuildHeight()) {
            if (world.getBlockState(pos).isAir() || world.getBlockState(pos).getBlock() == Blocks.WATER) {
                pos = pos.below();
            } else {
                return pos.above();
            }
        }
        return new BlockPos(x, 64, z);
    }

    private static void createNaturalIslandAndBridge(ServerLevel world, BlockPos surfacePos) {
        int x = surfacePos.getX();
        int z = surfacePos.getZ();
        createNaturalIsland(world, x, z, 8);
        buildBeautifulHouse(world, new BlockPos(x, 64, z));

        BlockPos nearestLand = findNearestLand(world, x, z);
        if (nearestLand != null) {
            buildWalkableBridge(world, new BlockPos(x, 64, z), nearestLand);
        }
        LOGGER.info("Created natural island with bridge at " + surfacePos);
    }

    private static void createNaturalIsland(ServerLevel world, int centerX, int centerZ, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx*dx + dz*dz);
                if (distance <= radius) {
                    int heightVariation = (int)(Math.sin(dx * 0.5) * Math.cos(dz * 0.5) * 2);
                    int baseY = 63;

                    for (int dy = baseY - 5; dy <= baseY + heightVariation; dy++) {
                        BlockPos pos = new BlockPos(centerX + dx, dy, centerZ + dz);
                        if (dy < baseY) {
                            world.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                        } else if (dy == baseY) {
                            world.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
                        } else if (dy <= baseY + 3) {
                            world.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
                        }
                    }

                    if (distance > radius - 2) {
                        BlockPos beachPos = new BlockPos(centerX + dx, 63, centerZ + dz);
                        world.setBlockAndUpdate(beachPos, Blocks.SAND.defaultBlockState());
                        world.setBlockAndUpdate(beachPos.above(), Blocks.AIR.defaultBlockState());
                    }

                    if (distance < radius - 1 && Math.random() < 0.1) {
                        BlockPos floraPos = new BlockPos(centerX + dx, 64, centerZ + dz);
                        if (Math.random() < 0.5) {
                            world.setBlockAndUpdate(floraPos, Blocks.GRASS.defaultBlockState());
                        } else if (Math.random() < 0.5) {
                            world.setBlockAndUpdate(floraPos, Blocks.POPPY.defaultBlockState());
                        } else {
                            world.setBlockAndUpdate(floraPos, Blocks.DANDELION.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    private static BlockPos findNearestLand(ServerLevel world, int x, int z) {
        for (int radius = 10; radius <= 100; radius += 10) {
            for (int dx = -radius; dx <= radius; dx++) {
                BlockPos pos1 = findSurfacePos(world, x + dx, z - radius);
                if (world.getBlockState(pos1).getBlock() != Blocks.WATER) return pos1;
                BlockPos pos2 = findSurfacePos(world, x + dx, z + radius);
                if (world.getBlockState(pos2).getBlock() != Blocks.WATER) return pos2;
            }
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos pos1 = findSurfacePos(world, x - radius, z + dz);
                if (world.getBlockState(pos1).getBlock() != Blocks.WATER) return pos1;
                BlockPos pos2 = findSurfacePos(world, x + radius, z + dz);
                if (world.getBlockState(pos2).getBlock() != Blocks.WATER) return pos2;
            }
        }
        return null;
    }

    private static void buildWalkableBridge(ServerLevel world, BlockPos from, BlockPos to) {
        int x1 = from.getX(), z1 = from.getZ();
        int x2 = to.getX(), z2 = to.getZ();
        int y = 63;

        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            world.setBlockAndUpdate(new BlockPos(x, y - 1, z1), Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x, y, z1), Blocks.OAK_PLANKS.defaultBlockState());
            if (x % 3 == 0) {
                world.setBlockAndUpdate(new BlockPos(x, y + 1, z1 - 1), Blocks.OAK_FENCE.defaultBlockState());
                world.setBlockAndUpdate(new BlockPos(x, y + 1, z1 + 1), Blocks.OAK_FENCE.defaultBlockState());
            }
            world.setBlockAndUpdate(new BlockPos(x, y + 2, z1), Blocks.AIR.defaultBlockState());
        }

        for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
            world.setBlockAndUpdate(new BlockPos(x2, y - 1, z), Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x2, y, z), Blocks.OAK_PLANKS.defaultBlockState());
            if (z % 3 == 0) {
                world.setBlockAndUpdate(new BlockPos(x2 - 1, y + 1, z), Blocks.OAK_FENCE.defaultBlockState());
                world.setBlockAndUpdate(new BlockPos(x2 + 1, y + 1, z), Blocks.OAK_FENCE.defaultBlockState());
            }
            world.setBlockAndUpdate(new BlockPos(x2, y + 2, z), Blocks.AIR.defaultBlockState());
        }

        LOGGER.info("Built walkable bridge from " + from + " to " + to);
    }

    private static void buildBeautifulHouse(ServerLevel world, BlockPos center) {
        int x = center.getX();
        int y = center.getY();
        int z = center.getZ();

        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -1; dy <= 10; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    world.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState());
                }
            }
        }

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                world.setBlockAndUpdate(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE_BRICKS.defaultBlockState());
                world.setBlockAndUpdate(new BlockPos(x + dx, y, z + dz), Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
        for (int dx = -7; dx <= 7; dx++) {
            world.setBlockAndUpdate(new BlockPos(x + dx, y, z - 7), Blocks.STONE_BRICKS.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x + dx, y, z + 7), Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (int dz = -7; dz <= 7; dz++) {
            world.setBlockAndUpdate(new BlockPos(x - 7, y, z + dz), Blocks.STONE_BRICKS.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x + 7, y, z + dz), Blocks.STONE_BRICKS.defaultBlockState());
        }

        for (int dy = 1; dy <= 5; dy++) {
            for (int dx = -5; dx <= 5; dx++) {
                if (!(dx == 0 && dy >= 2 && dy <= 4)) {
                    world.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z - 5), Blocks.OAK_PLANKS.defaultBlockState());
                }
                world.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z + 5), Blocks.OAK_PLANKS.defaultBlockState());
                if (dx == -5 || dx == 5) {
                    world.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z - 5), Blocks.STONE_BRICKS.defaultBlockState());
                    world.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z + 5), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
            for (int dz = -4; dz <= 4; dz++) {
                world.setBlockAndUpdate(new BlockPos(x - 5, y + dy, z + dz), Blocks.OAK_PLANKS.defaultBlockState());
                world.setBlockAndUpdate(new BlockPos(x + 5, y + dy, z + dz), Blocks.OAK_PLANKS.defaultBlockState());
            }
        }

        int[] windowPositions = {-3, -1, 1, 3};
        for (int wx : windowPositions) {
            world.setBlockAndUpdate(new BlockPos(x + wx, y + 3, z - 5), Blocks.GLASS_PANE.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x + wx, y + 3, z + 5), Blocks.GLASS_PANE.defaultBlockState());
        }
        for (int wz : windowPositions) {
            world.setBlockAndUpdate(new BlockPos(x - 5, y + 3, z + wz), Blocks.GLASS_PANE.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x + 5, y + 3, z + wz), Blocks.GLASS_PANE.defaultBlockState());
        }

        world.setBlockAndUpdate(new BlockPos(x, y + 1, z - 5),
            Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        world.setBlockAndUpdate(new BlockPos(x, y + 2, z - 5),
            Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double dist = Math.sqrt(dx*dx + dz*dz);
                if (dist <= 6) {
                    if (dz >= -1 && dz <= 1) {
                        world.setBlockAndUpdate(new BlockPos(x + dx, y + 6, z + dz), Blocks.OAK_PLANKS.defaultBlockState());
                    } else {
                        world.setBlockAndUpdate(new BlockPos(x + dx, y + 6, z + dz), Blocks.OAK_SLAB.defaultBlockState());
                    }
                }
            }
        }

        for (int dx = -8; dx <= 8; dx++) {
            world.setBlockAndUpdate(new BlockPos(x + dx, y, z - 8), Blocks.OAK_FENCE.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x + dx, y, z + 8), Blocks.OAK_FENCE.defaultBlockState());
        }
        for (int dz = -8; dz <= 8; dz++) {
            world.setBlockAndUpdate(new BlockPos(x - 8, y, z + dz), Blocks.OAK_FENCE.defaultBlockState());
            world.setBlockAndUpdate(new BlockPos(x + 8, y, z + dz), Blocks.OAK_FENCE.defaultBlockState());
        }

        int[][] lanternPositions = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}, {-6, 0}, {6, 0}, {0, -6}, {0, 6}};
        for (int[] pos : lanternPositions) {
            world.setBlockAndUpdate(new BlockPos(x + pos[0], y + 4, z + pos[1]), Blocks.LANTERN.defaultBlockState());
        }

        world.setBlockAndUpdate(new BlockPos(x - 3, y, z - 6), Blocks.POPPY.defaultBlockState());
        world.setBlockAndUpdate(new BlockPos(x + 3, y, z - 6), Blocks.DANDELION.defaultBlockState());
        world.setBlockAndUpdate(new BlockPos(x - 3, y, z + 6), Blocks.POPPY.defaultBlockState());
        world.setBlockAndUpdate(new BlockPos(x + 3, y, z + 6), Blocks.DANDELION.defaultBlockState());
        world.setBlockAndUpdate(new BlockPos(x - 4, y, z - 6), Blocks.GRASS.defaultBlockState());
        world.setBlockAndUpdate(new BlockPos(x + 4, y, z - 6), Blocks.GRASS.defaultBlockState());

        for (int dz = -7; dz <= -5; dz++) {
            world.setBlockAndUpdate(new BlockPos(x, y, z + dz), Blocks.STONE.defaultBlockState());
        }

        LOGGER.info("Built beautiful house at " + center);
    }

    private static void spawnTraderAndGolems(ServerLevel world) {
        BlockPos surfacePos = findSurfacePos(world, 0, 0);
        BlockPos traderPos = new BlockPos(0, surfacePos.getY() + 1, 0);

        AABB searchBox = new AABB(-5000, world.getMinBuildHeight(), -5000, 5000, world.getMaxBuildHeight(), 5000);

        List<WanderingTrader> existingTraders = world.getEntitiesOfClass(
            WanderingTrader.class, searchBox,
            entity -> entity.hasCustomName() && "Comerciante".equals(entity.getName().getString())
        );

        if (existingTraders.isEmpty()) {
            WanderingTrader trader = new WanderingTrader(EntityType.WANDERING_TRADER, world);
            trader.moveTo(traderPos.getX() + 0.5, traderPos.getY(), traderPos.getZ() + 0.5, 0, 0);
            trader.setInvulnerable(true);
            trader.setGlowingTag(true);
            trader.setCustomName(Component.literal("Comerciante").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            trader.setCustomNameVisible(true);
            world.addFreshEntity(trader);
            LOGGER.info("Spawned trader at house with custom name");
        } else {
            LOGGER.info("Trader already exists in world, skipping spawn");
        }

        List<IronGolem> existingGolems = world.getEntitiesOfClass(
            IronGolem.class, searchBox,
            entity -> entity.hasCustomName() && "Guardian".equals(entity.getName().getString())
        );

        int golemsToSpawn = 2 - existingGolems.size();
        if (golemsToSpawn > 0) {
            for (int i = 0; i < golemsToSpawn; i++) {
                BlockPos pos = (existingGolems.isEmpty()) ?
                    new BlockPos(3, findSurfacePos(world, 3, 0).getY() + 1, 0) :
                    new BlockPos(-3, findSurfacePos(world, -3, 0).getY() + 1, 0);

                IronGolem golem = new IronGolem(EntityType.IRON_GOLEM, world);
                golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                golem.setInvulnerable(true);
                golem.setGlowingTag(true);
                golem.setCustomName(Component.literal("Guardian").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                golem.setCustomNameVisible(true);
                world.addFreshEntity(golem);
            }
            LOGGER.info("Spawned " + golemsToSpawn + " golem(s) with custom names");
        } else {
            LOGGER.info("Enough golems already exist in world, skipping spawn");
        }
    }

    private static void dismountTraderIfRiding(ServerLevel world) {
        AABB searchBox = new AABB(-100, -64, -100, 100, 320, 100);
        for (WanderingTrader trader : world.getEntitiesOfClass(WanderingTrader.class, searchBox,
                e -> e.hasCustomName() && "Comerciante".equals(e.getName().getString()))) {
            if (trader.isPassenger()) {
                trader.stopRiding();
            }
        }
    }

    private static void checkAndTeleportEntities(ServerLevel world) {
        BlockPos homePos = new BlockPos(0, findSurfacePos(world, 0, 0).getY() + 1, 0);
        Vec3 homeCenter = new Vec3(homePos.getX() + 0.5, homePos.getY(), homePos.getZ() + 0.5);
        AABB searchBox = new AABB(-5000, world.getMinBuildHeight(), -5000, 5000, world.getMaxBuildHeight(), 5000);

        for (WanderingTrader entity : world.getEntitiesOfClass(
            WanderingTrader.class, searchBox,
            e -> e.hasCustomName() && "Comerciante".equals(e.getName().getString())
        )) {
            if (entity.position().distanceTo(homeCenter) > 30) {
                LOGGER.info("Teleporting trader from {} (distance: {})", entity.blockPosition(), entity.position().distanceTo(homeCenter));
                entity.teleportTo(homeCenter.x, homeCenter.y, homeCenter.z);
            }
        }

        for (IronGolem entity : world.getEntitiesOfClass(
            IronGolem.class, searchBox,
            e -> e.hasCustomName() && "Guardian".equals(e.getName().getString())
        )) {
            if (entity.position().distanceTo(homeCenter) > 30) {
                LOGGER.info("Teleporting golem from {} (distance: {})", entity.blockPosition(), entity.position().distanceTo(homeCenter));
                entity.teleportTo(homeCenter.x, homeCenter.y, homeCenter.z);
            }
        }
    }
}
