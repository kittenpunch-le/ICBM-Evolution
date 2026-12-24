package icbm.evo.gametest;

import icbm.evo.ICBMEvo;
import icbm.evo.blast.BlastShrapnel;
import icbm.evo.entity.BombCartEntity;
import icbm.evo.entity.BombletEntity;
import icbm.evo.entity.CargoEntity;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.entity.FragmentEntity;
import icbm.evo.entity.GrenadeEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.PrimedExplosiveEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.MachineEnergy;
import icbm.evo.machine.Setting;
import icbm.evo.machine.block.HorizontalMachineBlock;
import icbm.evo.machine.block.LauncherBaseBlock;
import icbm.evo.machine.block.RadarStationBlock;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LaunchOrder;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import icbm.evo.item.HeldContents;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.MissileItem;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMItems;
import icbm.evo.reg.ICBMTabs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Takes pictures of everything the mod draws, to look at after a change. Runs when the environment variable ICBM_SHOTS is set:
 * the client makes a flat world, goes through all scenes, saves the pictures to runs/client/screenshots and quits.
 */
@EventBusSubscriber(modid = ICBMEvo.MOD_ID, value = Dist.CLIENT)
public final class ClientShots {
    private record Step(int delay, Runnable action) {
    }

    private static final boolean ENABLED = System.getenv("ICBM_SHOTS") != null;
    private static final String FILTER = System.getenv().getOrDefault("ICBM_SHOTS", "");
    private static final int GROUND = -60;
    /** The chapter in atm10/config. */
    private static final long CHAPTER = 0x360B0252487F7191L;

    private static final List<Step> STEPS = new ArrayList<>();
    private static boolean started;
    private static int next, wait;
    /** Every scene gets its own place. */
    private static int scene;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!started) {
            if (minecraft.screen != null && minecraft.getOverlay() == null) {
                started = true;
                minecraft.options.renderDistance().set(8);
                minecraft.options.pauseOnLostFocus = false;
                minecraft.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                minecraft.createWorldOpenFlows().createFreshLevel("shots" + System.currentTimeMillis(),
                    new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(FILTER.startsWith("save") ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
                addScenes();
            }
            return;
        }
        if (minecraft.level == null || minecraft.player == null || minecraft.getOverlay() != null || next >= STEPS.size()) {
            return;
        }
        if (++wait >= STEPS.get(next).delay) {
            wait = 0;
            STEPS.get(next++).action.run();
        }
    }

    private static ServerPlayer player() {
        return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().getFirst();
    }

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void onServer(int delay, Consumer<ServerLevel> action) {
        then(delay, () -> Minecraft.getInstance().getSingleplayerServer().execute(() -> action.accept(player().serverLevel())));
    }

    private static void shot(int delay, String name) {
        then(delay, () -> Screenshot.grab(Minecraft.getInstance().gameDirectory, name + ".png", Minecraft.getInstance().getMainRenderTarget(), c -> ICBMEvo.LOGGER.info("Took {}", name)));
    }

    /** Builds a scene around a fresh spot and looks at it from some distance. */
    private static void scene(String name, Vec3 camera, Vec3 lookAt, int delay, Consumer<BlockPos> build) {
        if (!name.contains(FILTER)) {
            return;
        }
        BlockPos origin = new BlockPos(++scene * 600, GROUND, 0);
        onServer(5, level -> {
            Vec3 from = Vec3.atBottomCenterOf(origin).add(camera), path = Vec3.atBottomCenterOf(origin).add(lookAt).subtract(from);
            ServerPlayer player = player();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(level, from.x, from.y - player.getEyeHeight(), from.z,
                (float) Math.toDegrees(Math.atan2(-path.x, path.z)), (float) -Math.toDegrees(Math.atan2(path.y, path.horizontalDistance())));
        });
        then(1, () -> Minecraft.getInstance().options.hideGui = true);
        onServer(40, level -> build.accept(origin));
        shot(delay, name);
    }

    private static ServerLevel level() {
        return player().serverLevel();
    }

    private static <T> T place(BlockPos pos, BlockState state, Class<T> type) {
        level().setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(state, level(), pos));
        if (level().getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.getEnergy() instanceof MachineEnergy energy) {
            energy.set(Integer.MAX_VALUE);
        }
        return type.cast(level().getBlockEntity(pos));
    }

    private static <T extends Entity> T add(T entity, Vec3 pos) {
        entity.setPos(pos);
        entity.setNoGravity(true);
        level().addFreshEntity(entity);
        return entity;
    }

    private static ItemStack missile(Explosive explosive) {
        return ICBMItems.MISSILES.get(explosive).toStack();
    }

    private static MissileEntity fly(ItemStack stack, Vec3 pos, Vec3 motion) {
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(level(), stack);
        missile.setFlightLogic(new FlightLogic.Coast(1000));
        missile.setDeltaMovement(motion);
        missile.faceTowards(motion);
        missile.launch();
        return add(missile, pos);
    }

    private static void listTravel(ServerLevel level, String when) {
        listEntities(level, when);
        ServerPlayer player = player();
        LauncherBaseBlockEntity pad = level.getBlockEntity(SAVED) instanceof LauncherBaseBlockEntity base ? base : null;
        ICBMEvo.LOGGER.info("SAVECHECK {}: player at {} on {}, {} far flights, pad {}", when, player.position(), player.getVehicle(), icbm.evo.missile.MissileTracker.get(level).size(),
            pad == null ? null : pad.saveWithoutMetadata(level.registryAccess()));
        for (Entity entity : level.getAllEntities()) {
            if (EntityType.getKey(entity.getType()).getNamespace().equals(ICBMEvo.MOD_ID)) {
                ICBMEvo.LOGGER.info("SAVECHECK   {} at {} moving {} carrying {}", entity, entity.position(), entity.getDeltaMovement(), entity.getPassengers());
            }
        }
    }

    /** The same with a riding player, missiles that fly outside of the world, a countdown, carts and cargo. */
    private static void addTravelSaveCheck() {
        onServer(5, level -> {
            player().teleportTo(level, SAVED.getX(), SAVED.getY() + 3, SAVED.getZ() + 6, 180, 20);
            player().getAbilities().flying = true;
            player().onUpdateAbilities();
        });
        onServer(60, level -> {
            LauncherBaseBlockEntity pad = place(SAVED, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            pad.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
            pad.change(Setting.FIRING_DELAY, "200", null);
            pad.launch(LaunchOrder.at(Vec3.atCenterOf(SAVED).add(300, -40, 0), null));
            MissileEntity far = fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(SAVED).add(20, 20, 0), new Vec3(0, 0.1, 0));
            icbm.evo.missile.MissileTracker.get(level).add(far, new Vec3(3000, 64, 0));
            BombCartEntity cart = add(new BombCartEntity(ICBMEntities.BOMB_CART.get(), level), Vec3.atCenterOf(SAVED).add(4, 5, 0));
            cart.setStack(ICBMItems.CARTS.get(Explosive.ENDER).toStack());
            CargoEntity cargo = add(new icbm.evo.entity.ParachuteEntity(ICBMEntities.PARACHUTE.get(), level), Vec3.atCenterOf(SAVED).add(-4, 10, 0));
            Entity pig = EntityType.PIG.create(level);
            pig.setPos(cargo.position());
            level.addFreshEntity(pig);
            pig.startRiding(cargo, true);
            MissileEntity ridden = fly(missile(Explosive.CONDENSED), player().position().add(0, 10, 0), new Vec3(0, 0.05, 0.02));
            player().startRiding(ridden, true);
        });
        onServer(20, level -> listTravel(level, "travel before"));
        reopen(10);
        onServer(3, level -> listTravel(level, "travel after"));
        reopen(20);
        onServer(3, level -> listTravel(level, "travel again"));
        if ("jade".contains(FILTER) && ModList.get().isLoaded("jade")) {
            for (int i = 0; i < 2; i++) {
                int index = i;
                BlockPos at = new BlockPos(-900 - i * 50, GROUND, 0);
                onServer(5, level -> player().teleportTo(level, at.getX() + 0.5, GROUND, at.getZ() + 3.5, 180, 25));
                then(1, () -> {
                    Minecraft.getInstance().setScreen(null);
                    Minecraft.getInstance().options.hideGui = false;
                });
                onServer(40, level -> {
                    if (index == 0) {
                        CruiseLauncherBlockEntity cruise = place(at, ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
                        cruise.setTarget(new Vec3(100, 64, 100));
                    } else {
                        place(at, ICBMBlocks.RADAR_STATION.get().defaultBlockState(), Object.class);
                        fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(at).add(60, 30, -30), new Vec3(-0.01, 0, 0));
                    }
                });
                shot(40, "jade" + i);
            }
        }
        // Needs the files of atm10/config in the config folder of the client
        if ("quests".contains(FILTER) && ModList.get().isLoaded("ftbquests")) {
            then(40, () -> openQuests(CHAPTER));
            shot(20, "quests");
        }
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static final BlockPos SAVED = new BlockPos(8, 120, 8);
    private static final java.util.Map<BlockPos, String> TILES = new java.util.TreeMap<>();

    private static void reopen(int delay) {
        then(delay, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            String name = minecraft.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
            long start = System.currentTimeMillis();
            minecraft.level.disconnect();
            minecraft.disconnect(new TitleScreen());
            ICBMEvo.LOGGER.info("SAVECHECK left {} in {} ms", name, System.currentTimeMillis() - start);
            minecraft.createWorldOpenFlows().openWorld(name, () -> ICBMEvo.LOGGER.error("SAVECHECK world did not open"));
        });
    }

    private static void listEntities(ServerLevel level, String when) {
        java.util.Map<String, Integer> found = new java.util.TreeMap<>();
        for (Entity entity : level.getAllEntities()) {
            String id = EntityType.getKey(entity.getType()).toString();
            if (id.startsWith(ICBMEvo.MOD_ID)) {
                found.merge(id.substring(9), 1, Integer::sum);
            }
        }
        ICBMEvo.LOGGER.info("SAVECHECK {}: {}", when, found);
    }

    /** Leaves a world with machines, missiles and blasts of all kinds in the middle of what they do, and opens it again. */
    private static void addSaveCheck() {
        if (FILTER.equals("save2")) {
            addTravelSaveCheck();
            return;
        }
        onServer(5, level -> {
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            player().getAbilities().flying = true;
            player().onUpdateAbilities();
            player().teleportTo(level, SAVED.getX(), SAVED.getY() + 3, SAVED.getZ() + 6, 180, 20);
        });
        onServer(60, level -> {
            List<net.minecraft.world.level.block.Block> machines = new ArrayList<>(ICBMBlocks.BLOCKS.getEntries().stream().map(b -> (Block) b.get()).toList());
            int i = 0;
            for (Block block : machines) {
                BlockPos pos = SAVED.offset(i % 8 * 2 - 8, 0, -i / 8 * 2);
                i++;
                Object tile = place(pos, block.defaultBlockState(), Object.class);
                if (tile instanceof MachineBlockEntity machine) {
                    ItemStack missile = missile(Explosive.NUCLEAR);
                    if (machine.getInventory().isItemValid(0, missile)) {
                        machine.getInventory().setStackInSlot(0, missile);
                    }
                    if (machine instanceof LauncherScreenBlockEntity screen) {
                        screen.setTarget(new Vec3(1, 2, 3));
                    } else if (machine instanceof CruiseLauncherBlockEntity cruise) {
                        cruise.setTarget(new Vec3(100, 100, 3));
                    }
                }
            }
        });
        onServer(60, level -> {
            for (BlockPos pos : BlockPos.betweenClosed(SAVED.offset(-10, 0, -30), SAVED.offset(10, 0, 2))) {
                if (level.getBlockEntity(pos) != null) {
                    TILES.put(pos.immutable(), level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess()).toString());
                }
            }
            ICBMEvo.LOGGER.info("SAVECHECK {} block entities", TILES.size());
        });
        reopen(5);
        onServer(3, level -> TILES.forEach((pos, old) -> {
            String now = level.getBlockEntity(pos) == null ? "nothing" : level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess()).toString();
            if (!now.equals(old)) {
                ICBMEvo.LOGGER.warn("SAVECHECK {} changed\n  from {}\n  to   {}", pos, old, now);
            }
        }));
        onServer(20, level -> {
            for (int i = 0; i < 6; i++) {
                fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(SAVED).add(i * 3, 40, 0), new Vec3(0, 0.05, 0));
            }
            for (BlastShrapnel.Kind kind : BlastShrapnel.Kind.values()) {
                add(FragmentEntity.create(level, kind), Vec3.atCenterOf(SAVED).add(kind.ordinal(), 30, 0));
            }
            add(FlyingBlockEntity.of(level, Blocks.CHEST.defaultBlockState()), Vec3.atCenterOf(SAVED).add(-5, 30, 0));
            int i = 0;
            for (Explosive explosive : Explosive.values()) {
                if (explosive != Explosive.REDMATTER && explosive != Explosive.ANTIMATTER && explosive != Explosive.ENDER) {
                    BlockPos at = SAVED.offset(i % 5 * 25 - 50, -SAVED.getY() + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, SAVED.getX() + i % 5 * 25 - 50, SAVED.getZ() + i / 5 * 25 - 50), i / 5 * 25 - 50);
                    explosive.detonate(BlastContext.at(level, Vec3.atCenterOf(at)));
                    i++;
                }
            }
        });
        onServer(15, level -> listEntities(level, "blasts before"));
        reopen(10);
        onServer(3, level -> listEntities(level, "blasts after"));
        onServer(100, level -> listEntities(level, "blasts later"));
        onServer(5, level -> Explosive.REDMATTER.detonate(BlastContext.at(level, new Vec3(60, 64, 60))));
        onServer(100, level -> listEntities(level, "red matter before"));
        reopen(10);
        onServer(3, level -> listEntities(level, "red matter after"));
        onServer(20, level -> Explosive.ANTIMATTER.detonate(BlastContext.at(level, new Vec3(0, 60, 0))));
        onServer(25, level -> listEntities(level, "antimatter before"));
        reopen(10);
        onServer(3, level -> listEntities(level, "antimatter after"));
        reopen(200);
        onServer(20, level -> listEntities(level, "end"));
        if ("jade".contains(FILTER) && ModList.get().isLoaded("jade")) {
            for (int i = 0; i < 2; i++) {
                int index = i;
                BlockPos at = new BlockPos(-900 - i * 50, GROUND, 0);
                onServer(5, level -> player().teleportTo(level, at.getX() + 0.5, GROUND, at.getZ() + 3.5, 180, 25));
                then(1, () -> {
                    Minecraft.getInstance().setScreen(null);
                    Minecraft.getInstance().options.hideGui = false;
                });
                onServer(40, level -> {
                    if (index == 0) {
                        CruiseLauncherBlockEntity cruise = place(at, ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
                        cruise.setTarget(new Vec3(100, 64, 100));
                    } else {
                        place(at, ICBMBlocks.RADAR_STATION.get().defaultBlockState(), Object.class);
                        fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(at).add(60, 30, -30), new Vec3(-0.01, 0, 0));
                    }
                });
                shot(40, "jade" + i);
            }
        }
        // Needs the files of atm10/config in the config folder of the client
        if ("quests".contains(FILTER) && ModList.get().isLoaded("ftbquests")) {
            then(40, () -> openQuests(CHAPTER));
            shot(20, "quests");
        }
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static void addScenes() {
        onServer(60, level -> level.setDayTime(6000));
        if (FILTER.startsWith("save")) {
            addSaveCheck();
            return;
        }

        scene("machines", new Vec3(5, 4, 10), new Vec3(6, 1, 0), 60, o -> {
            LauncherBaseBlockEntity pad = place(o, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            pad.getInventory().setStackInSlot(0, missile(Explosive.NUCLEAR));
            place(o.east(), ICBMBlocks.LAUNCHER_CONNECTOR.get().defaultBlockState(), Object.class);
            for (int y = 0; y < 3; y++) {
                place(o.offset(2, y, 0), ICBMBlocks.LAUNCHER_FRAME.get().defaultBlockState(), Object.class);
            }
            place(o.offset(2, 3, 0), ICBMBlocks.LAUNCHER_SCREEN.get().defaultBlockState(), Object.class);
            CruiseLauncherBlockEntity cruise = place(o.offset(5, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
            cruise.getInventory().setStackInSlot(0, ICBMItems.SAM_MISSILE.toStack());
            cruise.setTarget(Vec3.atCenterOf(o).add(100, 60, 60));
            place(o.offset(8, 0, 0), ICBMBlocks.RADAR_STATION.get().defaultBlockState(), Object.class);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                place(o.offset(6, 0, 4).relative(side, 2), ICBMBlocks.RADAR_STATION.get().defaultBlockState().setValue(HorizontalMachineBlock.FACING, side), Object.class);
            }
            place(o.offset(11, 0, 0), ICBMBlocks.EMP_TOWER.get().defaultBlockState(), Object.class);
            place(o.offset(11, 1, 0), ICBMBlocks.EMP_TOWER_EXTENDER.get().defaultBlockState(), Object.class);
            place(o.offset(11, 2, 0), ICBMBlocks.EMP_TOWER_EXTENDER.get().defaultBlockState(), Object.class);
            place(o.offset(13, 0, 0), ICBMBlocks.EMP_TOWER_EXTENDER.get().defaultBlockState(), Object.class);
        });
        scene("silo", new Vec3(2.5, 2.2, 5.5), new Vec3(1.8, 2.2, 0), 40, o -> {
            LauncherBaseBlockEntity pad = place(o, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            pad.getInventory().setStackInSlot(0, missile(Explosive.NUCLEAR));
            place(o.east(), ICBMBlocks.LAUNCHER_CONNECTOR.get().defaultBlockState(), Object.class);
            place(o.east(2), ICBMBlocks.LAUNCHER_SCREEN.get().defaultBlockState(), Object.class);
            for (int y = 0; y < 4; y++) {
                level().setBlockAndUpdate(o.offset(-1, y, -1), ICBMBlocks.LAUNCHER_FRAME.get().defaultBlockState());
                level().setBlockAndUpdate(o.offset(4, y, 0), ICBMBlocks.LAUNCHER_FRAME.get().defaultBlockState());
            }
        });
        scene("connector", new Vec3(1.5, 2, 4), new Vec3(1.5, 0.5, 0), 20, o -> {
            level().setDayTime(18000);
            level().setBlockAndUpdate(o.west(), ICBMBlocks.LAUNCHER_CONNECTOR.get().defaultBlockState());
            place(o.east(), ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            level().setBlockAndUpdate(o.east(2), ICBMBlocks.LAUNCHER_CONNECTOR.get().defaultBlockState());
            level().setBlockAndUpdate(o.east(3), ICBMBlocks.LAUNCHER_CONNECTOR.get().defaultBlockState());
            place(o.east(4), ICBMBlocks.LAUNCHER_SCREEN.get().defaultBlockState(), Object.class);
        });
        scene("stations", new Vec3(4, 2, 5.5), new Vec3(4, 1.4, 0), 60, o -> {
            int x = 0;
            for (RadarStationBlock.Status status : RadarStationBlock.Status.values()) {
                // Real ones would turn off without power
                CompoundTag tag = new CompoundTag();
                tag.putString("id", "minecraft:block_display");
                tag.put("block_state", NbtUtils.writeBlockState(ICBMBlocks.RADAR_STATION.get().defaultBlockState().setValue(HorizontalMachineBlock.FACING, Direction.NORTH).setValue(RadarStationBlock.STATUS, status)));
                BlockPos pos = o.offset(x++, 0, 1);
                level().addFreshEntity(EntityType.loadEntityRecursive(tag, level(), entity -> {
                    entity.setPos(Vec3.atLowerCornerOf(pos));
                    return entity;
                }));
            }
            EmpTowerBlockEntity tower = place(o.offset(5, 0, 0), ICBMBlocks.EMP_TOWER.get().defaultBlockState(), EmpTowerBlockEntity.class);
            tower.getEnergy().receiveEnergy(Integer.MAX_VALUE, false);
            for (int y = 1; y < 3; y++) {
                place(o.offset(5, y, 0), ICBMBlocks.EMP_TOWER_EXTENDER.get().defaultBlockState(), Object.class);
            }
            place(o.offset(2, 1, -2), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
            CruiseLauncherBlockEntity cruise = place(o.offset(8, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
            cruise.getInventory().setStackInSlot(0, ICBMItems.SAM_MISSILE.toStack());
            cruise.setTarget(Vec3.atCenterOf(o).add(100, 60, 60));
        });
        scene("sam", new Vec3(3, 3, 5), new Vec3(2, 2, 0), 80, o -> {
            LauncherBaseBlockEntity pad = place(o, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            pad.getInventory().setStackInSlot(0, ICBMItems.SAM_MISSILE.toStack());
            CruiseLauncherBlockEntity cruise = place(o.offset(3, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
            cruise.getInventory().setStackInSlot(0, ICBMItems.SAM_MISSILE.toStack());
            cruise.setTarget(Vec3.atCenterOf(o).add(100, 25, 30));
        });
        scene("cruises", new Vec3(6, 3.8, 6.8), new Vec3(6, 2, 0), 80, o -> {
            int x = 0;
            for (Explosive explosive : List.of(Explosive.CONDENSED, Explosive.SONIC, Explosive.NUCLEAR, Explosive.ANTIMATTER, Explosive.REDMATTER)) {
                CruiseLauncherBlockEntity cruise = place(o.offset(x, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
                cruise.getInventory().setStackInSlot(0, missile(explosive));
                cruise.setTarget(Vec3.atCenterOf(o).add(x + 100, x * 7 + 3, 40));
                x += 3;
            }
        });
        scene("tierone", new Vec3(4, 2.4, 4.2), new Vec3(4, 1.8, 0), 60, o -> {
            int x = 0;
            for (Explosive explosive : List.of(Explosive.SHRAPNEL, Explosive.INCENDIARY, Explosive.DEBILITATION, Explosive.CHEMICAL, Explosive.ANVIL)) {
                LauncherBaseBlockEntity pad = place(o.offset(x, 0, 0), ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
                pad.getInventory().setStackInSlot(0, missile(explosive));
                x += 2;
            }
        });
        scene("tieronemore", new Vec3(3, 2.4, 4.2), new Vec3(3, 1.8, 0), 60, o -> {
            int x = 0;
            for (Explosive explosive : List.of(Explosive.REPULSIVE, Explosive.ATTRACTIVE, Explosive.COLORS, Explosive.SMOKE)) {
                LauncherBaseBlockEntity pad = place(o.offset(x, 0, 0), ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
                pad.getInventory().setStackInSlot(0, missile(explosive));
                x += 2;
            }
        });
        scene("tierfour", new Vec3(1, 2.4, 4.2), new Vec3(1, 1.8, 0), 60, o -> {
            int x = 0;
            for (Explosive explosive : List.of(Explosive.ANTIMATTER, Explosive.REDMATTER)) {
                LauncherBaseBlockEntity pad = place(o.offset(x, 0, 0), ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
                pad.getInventory().setStackInSlot(0, missile(explosive));
                x += 2;
            }
        });
        scene("tiertwo", new Vec3(4, 2.4, 5.5), new Vec3(4, 1.8, 0), 60, o -> {
            int x = 0;
            for (Explosive explosive : List.of(Explosive.FRAGMENTATION, Explosive.BREACHING, Explosive.CONTAGIOUS, Explosive.SONIC, Explosive.THERMOBARIC)) {
                LauncherBaseBlockEntity pad = place(o.offset(x, 0, 0), ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
                pad.getInventory().setStackInSlot(0, missile(explosive));
                x += 2;
            }
            CruiseLauncherBlockEntity cruise = place(o.offset(11, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
            cruise.getInventory().setStackInSlot(0, missile(Explosive.SONIC));
            cruise.setTarget(Vec3.atCenterOf(o).add(100, 60, 60));
        });
        scene("tierthree", new Vec3(5, 2.4, 5.5), new Vec3(5, 1.8, 0), 60, o -> {
            int x = 0;
            for (Explosive explosive : List.of(Explosive.NUCLEAR, Explosive.EMP, Explosive.EXOTHERMIC, Explosive.ENDOTHERMIC, Explosive.ANTIGRAVITATIONAL, Explosive.ENDER)) {
                LauncherBaseBlockEntity pad = place(o.offset(x, 0, 0), ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
                pad.getInventory().setStackInSlot(0, missile(explosive));
                x += 2;
            }
        });
        scene("rocket", new Vec3(1.5, 2.2, 4), new Vec3(1.8, 1.6, 0), 60, o -> {
            LauncherBaseBlockEntity pad = place(o, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            pad.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
            CruiseLauncherBlockEntity cruise = place(o.offset(3, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
            cruise.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
            cruise.setTarget(Vec3.atCenterOf(o).add(100, 60, 60));
        });
        scene("flight", new Vec3(0, 12, 10), new Vec3(0, 11.5, 0), 14, o -> {
            Vec3 c = Vec3.atBottomCenterOf(o);
            fly(missile(Explosive.CONDENSED), c.add(-8, 9, 3), new Vec3(0.3, 0.2, 0));
            fly(missile(Explosive.CONDENSED), c.add(0, 8, -2), new Vec3(0, 0.3, 0));
            fly(missile(Explosive.CONDENSED), c.add(6, 14, 0), new Vec3(0.05, -0.15, -0.3));
        });
        scene("pads", new Vec3(-1, 4, 9), new Vec3(-1, 3, 0), 40, o -> {
            int x = -10;
            for (Direction direction : Direction.values()) {
                BlockPos pos = o.offset(x += 3, 3, 0);
                LauncherBaseBlockEntity pad = place(pos, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState().setValue(LauncherBaseBlock.FACING, direction), LauncherBaseBlockEntity.class);
                ItemStack holder = ICBMItems.HELD_ITEM_MISSILE.toStack();
                HeldContents.set(holder, new ItemStack(Items.DIAMOND_PICKAXE));
                pad.getInventory().setStackInSlot(0, direction == Direction.UP ? holder : missile(Explosive.EMP));
            }
        });
        scene("cruise", new Vec3(0, 4, 8), new Vec3(0, 2, 0), 60, o -> {
            Vec3[] targets = {new Vec3(0, 2, 100), new Vec3(100, 2, 0), new Vec3(0, 100, 1), new Vec3(-100, 60, 0)};
            for (int i = 0; i < targets.length; i++) {
                CruiseLauncherBlockEntity cruise = place(o.offset(i * 4 - 6, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
                cruise.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
                cruise.setTarget(Vec3.atCenterOf(o).add(targets[i]));
            }
        });
        scene("building", new Vec3(5.5, 3, 7), new Vec3(5.5, 1, 0), 20, o -> {
            List<Block> blocks = List.of(ICBMBlocks.CONCRETE.get(), ICBMBlocks.CONCRETE_COMPACT.get(), ICBMBlocks.CONCRETE_REINFORCED.get(), ICBMBlocks.REINFORCED_GLASS.get());
            for (int i = 0; i < blocks.size(); i++) {
                for (int j = 0; j < 9; j++) {
                    level().setBlockAndUpdate(o.offset(i * 3 + j % 3, j / 3, 0), blocks.get(i).defaultBlockState());
                }
            }
        });
        scene("decoration", new Vec3(3, 2, 4), new Vec3(3, 0.5, 0), 20, o -> {
            List<Block> blocks = List.of(ICBMBlocks.RADIOACTIVE_DIRT.get(), ICBMBlocks.RADIOACTIVE_STONE.get(), ICBMBlocks.SPIKES.get(), ICBMBlocks.SPIKES_POISON.get(), ICBMBlocks.SPIKES_FIRE.get(),
                ICBMBlocks.GLASS_PRESSURE_PLATE.get());
            for (int i = 0; i < blocks.size(); i++) {
                level().setBlockAndUpdate(o.offset(i, 0, 0), blocks.get(i).defaultBlockState());
                level().setBlockAndUpdate(o.offset(i, 1, -1), ICBMBlocks.CONCRETE.get().defaultBlockState());
            }
            level().setBlockAndUpdate(o.offset(4, 1, 0), ICBMBlocks.GLASS_BUTTON.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        });
        scene("explosives", new Vec3(6, 4, 10), new Vec3(5.5, 3, 0), 20, o -> {
            int i = 0;
            for (Explosive explosive : Explosive.values()) {
                level().setBlockAndUpdate(o.offset(i % 6 * 2, (3 - i / 6) * 2, i / 6 * 2 - 3), ICBMBlocks.EXPLOSIVES.get(explosive).get().defaultBlockState());
                i++;
            }
        });
        scene("entities", new Vec3(0, 4, 7), new Vec3(0, 3, 0), 12, o -> {
            Vec3 c = Vec3.atBottomCenterOf(o).add(-8, 1, 0);
            add(new PrimedExplosiveEntity(level(), c, ICBMItems.EXPLOSIVES.get(Explosive.CONDENSED).toStack(), Direction.UP, 200, null), c).setDeltaMovement(Vec3.ZERO);
            GrenadeEntity grenade = add(new GrenadeEntity(ICBMEntities.GRENADE.get(), level()), c.add(2, 0, 0));
            grenade.setStack(ICBMItems.GRENADES.get(Explosive.CONDENSED).toStack());
            BombletEntity bomblet = add(new BombletEntity(ICBMEntities.BOMBLET.get(), level()), c.add(3.5, 3, 0));
            bomblet.setStack(ICBMItems.BOMBLETS.get(Explosive.CONDENSED).toStack());
            BombCartEntity cart = add(new BombCartEntity(ICBMEntities.BOMB_CART.get(), level()), c.add(5, 0, 0));
            cart.setStack(ICBMItems.CARTS.get(Explosive.NUCLEAR).toStack());
            FlyingBlockEntity block = FlyingBlockEntity.of(level(), Blocks.CRAFTING_TABLE.defaultBlockState());
            add(block, c.add(7, 3, 0));
            for (BlastShrapnel.Kind kind : BlastShrapnel.Kind.values()) {
                FragmentEntity fragment = FragmentEntity.create(level(), kind);
                add(fragment, c.add(9 + kind.ordinal() * 1.5, 3, 0));
            }
            for (int i = 0; i < 4; i++) {
                CargoEntity cargo = i % 2 == 0 ? new icbm.evo.entity.ParachuteEntity(ICBMEntities.PARACHUTE.get(), level()) : new icbm.evo.entity.BalloonEntity(ICBMEntities.BALLOON.get(), level());
                add(cargo, c.add(2 + i * 3, 4, -3));
                Entity load = i < 2 ? EntityType.PIG.create(level()) : new ItemEntity(level(), 0, 0, 0, new ItemStack(Items.DIAMOND));
                load.setPos(cargo.position());
                level().addFreshEntity(load);
                load.startRiding(cargo, true);
            }
        });
        scene("chicken", new Vec3(1.2, 2.2, 2.4), new Vec3(0, 1.6, 0), 12, o -> {
            MissileEntity ridden = fly(missile(Explosive.SMOKE), Vec3.atBottomCenterOf(o).add(0, 0.6, 0), new Vec3(0.001, 0, 0.002));
            Entity chicken = EntityType.CHICKEN.create(level());
            chicken.setPos(ridden.position());
            level().addFreshEntity(chicken);
            chicken.startRiding(ridden, true);
        });
        scene("bomblets", new Vec3(0, 2.6, 5), new Vec3(0, 2.1, 0), 5, o -> {
            int i = 0;
            for (Explosive explosive : Explosive.values()) {
                BombletEntity bomblet = add(new BombletEntity(ICBMEntities.BOMBLET.get(), level()), Vec3.atBottomCenterOf(o).add(i % 8 - 3.5, 3.4 - i / 8 * 1.3, 0));
                bomblet.setStack(ICBMItems.BOMBLETS.get(explosive).toStack());
                i++;
            }
        });
        scene("balloon", new Vec3(4, 3.5, 4), new Vec3(1.5, 3.2, 0), 10, o -> {
            for (int i = 0; i < 2; i++) {
                CargoEntity cargo = add(new icbm.evo.entity.BalloonEntity(ICBMEntities.BALLOON.get(), level()), Vec3.atBottomCenterOf(o).add(i * 3, 2, 0));
                Entity load = i == 0 ? EntityType.PIG.create(level()) : new ItemEntity(level(), 0, 0, 0, new ItemStack(Items.DIAMOND));
                load.setPos(cargo.position());
                level().addFreshEntity(load);
                load.startRiding(cargo, true);
            }
        });
        if ("handheld".contains(FILTER)) {
            for (net.minecraft.world.level.ItemLike item : List.of(ICBMItems.ROCKET_LAUNCHER, ICBMItems.BALLISTIC_LAUNCHER, ICBMItems.BOMBLETS.get(Explosive.NUCLEAR))) {
                String name = "hand_" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
                onServer(5, level -> {
                    player().teleportTo(level, -600, GROUND, 0, 180, 0);
                    player().getInventory().setItem(0, new ItemStack(item));
                });
                then(20, () -> {
                    Minecraft.getInstance().player.getInventory().selected = 0;
                    Minecraft.getInstance().options.hideGui = false;
                });
                shot(20, name);
                then(1, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
                shot(10, name + "_outside");
                then(1, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            }
        }
        scene("missiles", new Vec3(0, 12, 14), new Vec3(0, 10, 0), 14, o -> {
            Vec3 c = Vec3.atBottomCenterOf(o);
            fly(missile(Explosive.CONDENSED), c.add(-14, 6, 0), new Vec3(0.3, 0.2, 0));
            fly(ICBMItems.SAM_MISSILE.toStack(), c.add(-4, 4, 0), new Vec3(0, 0.5, 0));
            MissileEntity ridden = fly(missile(Explosive.SMOKE), c.add(6, 16, 4), new Vec3(0, -0.1, 0.2));
            Entity chicken = EntityType.CHICKEN.create(level());
            chicken.setPos(ridden.position());
            level().addFreshEntity(chicken);
            chicken.startRiding(ridden, true);
            fly(missile(Explosive.NUCLEAR), c.add(14, 14, 0), new Vec3(-0.2, -0.3, 0));
        });
        scene("launch", new Vec3(0, 5, 9), new Vec3(0, 3, 0), 25, o -> {
            LauncherBaseBlockEntity pad = place(o, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), LauncherBaseBlockEntity.class);
            pad.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
            pad.launch(LaunchOrder.at(Vec3.atCenterOf(o).add(80, 0, 0), null));
        });
        if ("launch".contains(FILTER)) {
            shot(35, "launch2");
        }
        blast("nuclear", Explosive.NUCLEAR, new Vec3(0, 40, 90), new Vec3(0, 22, 0), 50);
        blast("emp", Explosive.EMP, new Vec3(0, 30, 60), Vec3.ZERO, 8);
        blast("redmatter", Explosive.REDMATTER, new Vec3(0, 6, 12), new Vec3(0, -1, 0), 110);
        blast("chemical", Explosive.CHEMICAL, new Vec3(0, 12, 24), new Vec3(0, 2, 0), 40);
        blast("colors", Explosive.COLORS, new Vec3(0, 12, 24), new Vec3(0, 2, 0), 40);
        blast("exothermic", Explosive.EXOTHERMIC, new Vec3(0, 20, 50), new Vec3(0, 12, 0), 60);
        blast("ender", Explosive.ENDER, new Vec3(0, 12, 24), new Vec3(0, 2, 0), 30);
        blast("antigravity", Explosive.ANTIGRAVITATIONAL, new Vec3(0, 12, 24), new Vec3(0, 6, 0), 50);

        if ("gui".contains(FILTER)) {
            BlockPos at = new BlockPos(-600, GROUND, 0);
            onServer(5, level -> player().teleportTo(level, at.getX() + 0.5, GROUND, at.getZ() + 3.5, 180, 20));
            onServer(40, level -> {
                BlockState[] states = {ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState(), ICBMBlocks.LAUNCHER_SCREEN.get().defaultBlockState(), ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(),
                    ICBMBlocks.RADAR_STATION.get().defaultBlockState(), ICBMBlocks.EMP_TOWER.get().defaultBlockState()};
                for (int i = 0; i < states.length; i++) {
                    place(at.offset(i - 2 , 0, i % 2), states[i], Object.class);
                }
                ((LauncherScreenBlockEntity) level.getBlockEntity(at.offset(-1, 0, 1))).setTarget(new Vec3(-700, -60, 12));
                ((MachineBlockEntity) level.getBlockEntity(at.offset(-2, 0, 0))).getInventory().setStackInSlot(0, missile(Explosive.NUCLEAR));
                ((MachineBlockEntity) level.getBlockEntity(at.offset(2, 0, 0))).change(Setting.RANGE, "50", null);
                fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(at).add(60, 30, -30), new Vec3(-0.01, 0, 0));
                fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(at).add(-30, 30, 20), new Vec3(0.01, 0, 0));
            });
            for (int i = 0; i < 5; i++) {
                int index = i;
                onServer(8, level -> {
                    if (level.getBlockEntity(at.offset(index - 2, 0, index % 2)) instanceof MachineBlockEntity machine) {
                        if (machine.getEnergy() instanceof MachineEnergy energy) {
                            energy.set(Integer.MAX_VALUE);
                        }
                        machine.open(player());
                    }
                });
                shot(12, "gui" + i);
            }
            then(2, () -> player().closeContainer());
            then(5, () -> {
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.setScreen(new CreativeModeInventoryScreen(minecraft.player, minecraft.player.connection.enabledFeatures(), true));
            });
            then(3, () -> {
                // There is no public way to pick a tab
                if (Minecraft.getInstance().screen instanceof CreativeModeInventoryScreen screen) {
                    try {
                        var select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                        select.setAccessible(true);
                        select.invoke(screen, ICBMTabs.TABS.getEntries().iterator().next().get());
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
            });
            for (int i = 0; i < 4; i++) {
                shot(5, "tab" + i);
                then(1, () -> {
                    for (int row = 0; row < 5; row++) {
                        Minecraft.getInstance().screen.mouseScrolled(0, 0, 0, -1);
                    }
                });
            }
        }
        if ("jei".contains(FILTER)) {
            then(5, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
            then(5, () -> JeiShots.open(ICBMItems.PARACHUTE.toStack(), true));
            shot(5, "jei0");
            then(5, () -> JeiShots.open(ICBMItems.CLUSTER_MISSILE.toStack(), true));
            shot(5, "jei1");
            then(5, () -> JeiShots.open(ICBMItems.EXPLOSIVES.get(Explosive.NUCLEAR).toStack(), false));
            shot(5, "jei2");
        }
        if ("jade".contains(FILTER) && ModList.get().isLoaded("jade")) {
            for (int i = 0; i < 2; i++) {
                int index = i;
                BlockPos at = new BlockPos(-900 - i * 50, GROUND, 0);
                onServer(5, level -> player().teleportTo(level, at.getX() + 0.5, GROUND, at.getZ() + 3.5, 180, 25));
                then(1, () -> {
                    Minecraft.getInstance().setScreen(null);
                    Minecraft.getInstance().options.hideGui = false;
                });
                onServer(40, level -> {
                    if (index == 0) {
                        CruiseLauncherBlockEntity cruise = place(at, ICBMBlocks.CRUISE_LAUNCHER.get().defaultBlockState(), CruiseLauncherBlockEntity.class);
                        cruise.setTarget(new Vec3(100, 64, 100));
                    } else {
                        place(at, ICBMBlocks.RADAR_STATION.get().defaultBlockState(), Object.class);
                        fly(missile(Explosive.CONDENSED), Vec3.atCenterOf(at).add(60, 30, -30), new Vec3(-0.01, 0, 0));
                    }
                });
                shot(40, "jade" + i);
            }
        }
        // Needs the files of atm10/config in the config folder of the client
        if ("quests".contains(FILTER) && ModList.get().isLoaded("ftbquests")) {
            then(40, () -> openQuests(CHAPTER));
            shot(20, "quests");
        }
        then(20, () -> Minecraft.getInstance().stop());
    }

    private static void openQuests(long id) {
        try {
            Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile").getMethod("openBookToQuestObject", long.class).invoke(null, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void blast(String name, Explosive explosive, Vec3 camera, Vec3 lookAt, int delay) {
        scene(name, camera, lookAt, delay, o -> explosive.detonate(BlastContext.at(level(), Vec3.atBottomCenterOf(o).add(0, 1, 0))));
    }

    private ClientShots() {
    }
}
