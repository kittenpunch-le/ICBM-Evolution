package icbm.evo.gametest;

import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.PlayerSeatEntity;
import icbm.evo.entity.SamMissileEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.MachineEnergy;
import icbm.evo.machine.MachineMenu;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.Setting;
import icbm.evo.machine.block.LauncherBaseBlock;
import icbm.evo.machine.block.LauncherConnectorBlock;
import icbm.evo.machine.block.LauncherFrameBlock;
import icbm.evo.machine.block.RadarStationBlock;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LaunchOrder;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import icbm.evo.machine.launcher.LaunchStatus;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.MissileItem;
import icbm.evo.radio.RadioMessage;
import icbm.evo.radio.RadioNetwork;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(ICBMEvo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineTests {
    private static <T> T place(TestSite site, int x, int y, int z, BlockState state, Class<T> type) {
        BlockPos pos = site.origin.offset(x, y, z);
        // Looks around like a block placed by hand
        site.level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(state, site.level, pos));
        return type.cast(site.level.getBlockEntity(pos));
    }

    private static <T> T place(TestSite site, int x, int y, int z, Block block, Class<T> type) {
        return place(site, x, y, z, block.defaultBlockState(), type);
    }

    private static void charge(MachineBlockEntity machine) {
        ((MachineEnergy) machine.getEnergy()).set(Integer.MAX_VALUE);
    }

    private static ItemStack missile(Explosive explosive) {
        return ICBMItems.MISSILES.get(explosive).toStack();
    }

    /** Pad, connector, frame and screen, with a missile and power put in through the frame. */
    @GameTest(template = "room", timeoutTicks = 1500)
    public static void siloFires(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 6).ground(6, 2, Blocks.STONE);
        site.fill(60, -6, -12, 84, -1, 12, Blocks.DIRT);
        LauncherBaseBlockEntity pad = place(site, 0, 0, 0, ICBMBlocks.LAUNCHER_BASE.get(), LauncherBaseBlockEntity.class);
        place(site, 1, 0, 0, ICBMBlocks.LAUNCHER_CONNECTOR.get(), Object.class);
        place(site, 2, 0, 0, ICBMBlocks.LAUNCHER_FRAME.get(), Object.class);
        place(site, 2, 1, 0, ICBMBlocks.LAUNCHER_FRAME.get(), Object.class);
        LauncherScreenBlockEntity screen = place(site, 2, 2, 0, ICBMBlocks.LAUNCHER_SCREEN.get(), LauncherScreenBlockEntity.class);

        BlockPos frame = site.origin.offset(2, 0, 0);
        helper.assertTrue(site.level.getBlockState(frame).getValue(LauncherFrameBlock.PART) == LauncherFrameBlock.Part.BOTTOM, "Frame is not the bottom");
        BlockState connector = site.level.getBlockState(site.origin.offset(1, 0, 0));
        helper.assertTrue(connector.getValue(PipeBlock.WEST) && connector.getValue(PipeBlock.EAST) && !connector.getValue(PipeBlock.UP), "Connector shows " + connector);
        helper.assertTrue(connector.getBlock() instanceof LauncherConnectorBlock, "Connector");

        IItemHandler items = site.level.getCapability(Capabilities.ItemHandler.BLOCK, frame, null);
        IEnergyStorage energy = site.level.getCapability(Capabilities.EnergyStorage.BLOCK, frame, null);
        helper.assertTrue(items.insertItem(0, missile(Explosive.CONDENSED), false).isEmpty(), "Missile not taken");
        screen.setTarget(site.center().add(72, -0.5, 0));
        helper.assertFalse(screen.getScreenStatus().ready(), "Ready without power");
        helper.assertFalse(screen.launch(null, null), "Fired without power");
        helper.assertTrue(energy.receiveEnergy(5000, false) == ICBMConfig.LAUNCHER_COST.get(), "Power");

        Pig pig = EntityType.PIG.create(site.level);
        pig.setPos(site.center());
        site.level.addFreshEntity(pig);
        MissileEntity[] fired = {null};
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(screen.getScreenStatus().ready(), "Screen says " + screen.getScreenStatus().text().getString());
            helper.assertTrue(screen.getInaccuracy() > 2 && screen.getInaccuracy() < 3, "Inaccuracy " + screen.getInaccuracy());
            PlayerSeatEntity seat = site.entities(PlayerSeatEntity.class, 5).getFirst();
            helper.assertTrue(pig.startRiding(seat, true), "Seat is taken");
            BlockPos lever = site.origin.offset(3, 2, 0);
            site.level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.EAST).setValue(LeverBlock.POWERED, true));
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(pad.getMissile().isEmpty() && pad.getEnergy().getEnergyStored() == 0, "Not launched by redstone");
            fired[0] = site.entities(MissileEntity.class, 10).getFirst();
            helper.assertTrue(pig.getVehicle() == fired[0], "Pig missed its flight");
            pig.stopRiding();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(fired[0] != null && fired[0].isRemoved(), "Still flying");
            helper.assertTrue(site.count(84, Blocks.DIRT) < 25 * 25 * 6, "Nothing hit");
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void networkSplitsAndMerges(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        for (int x = 0; x < 2; x++) {
            place(site, x * 4, 0, 0, ICBMBlocks.LAUNCHER_BASE.get(), Object.class);
        }
        for (int x = 1; x < 4; x++) {
            place(site, x, 0, 0, ICBMBlocks.LAUNCHER_CONNECTOR.get(), Object.class);
        }
        LauncherScreenBlockEntity screen = place(site, 1, 1, 0, ICBMBlocks.LAUNCHER_SCREEN.get(), LauncherScreenBlockEntity.class);
        helper.assertTrue(screen.getLink().get().getLaunchers().size() == 2, "Not joined");
        IItemHandler items = site.level.getCapability(Capabilities.ItemHandler.BLOCK, site.origin.offset(3, 0, 0), null);
        helper.assertTrue(items.getSlots() == 4, "Slots " + items.getSlots());
        site.level.destroyBlock(site.origin.offset(2, 0, 0), false);
        helper.assertTrue(screen.getLink().get().getLaunchers().size() == 1 && items.getSlots() == 2, "Not split");
        place(site, 2, 0, 0, ICBMBlocks.LAUNCHER_CONNECTOR.get(), Object.class);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(screen.getLink().get().getLaunchers().size() == 2, "Not joined again");
            site.done();
        });
    }

    /** All six directions, with a firing delay on one of them. */
    @GameTest(template = "room", timeoutTicks = 400)
    public static void padsFireInAllDirections(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 8);
        List<LauncherBaseBlockEntity> pads = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            LauncherBaseBlockEntity pad = place(site, direction.ordinal() * 20 - 50, 0, 0, ICBMBlocks.LAUNCHER_BASE.get().defaultBlockState().setValue(LauncherBaseBlock.FACING, direction), LauncherBaseBlockEntity.class);
            charge(pad);
            pad.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
            if (direction == Direction.UP) {
                pad.change(Setting.FIRING_DELAY, "20", null);
            }
            pads.add(pad);
        }
        pads.forEach(p -> helper.assertFalse(p.launch(icbm.evo.machine.launcher.LaunchOrder.at(site.center().add(0, 0, 100), null)).blocking(), "Refused"));
        helper.assertTrue(site.entities(MissileEntity.class, 80).size() == 5, "Fired " + site.entities(MissileEntity.class, 80).size());
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(site.entities(MissileEntity.class, 80).size() == 6, "Delayed one did not fire");
            pads.forEach(p -> helper.assertTrue(p.getMissile().isEmpty(), "Missile left"));
        });
        helper.runAfterDelay(150, () -> {
            List<MissileEntity> missiles = site.entities(MissileEntity.class, 400);
            helper.assertTrue(missiles.size() == 6, "Only " + missiles.size() + " left the pads");
            missiles.forEach(m -> helper.assertTrue(m.getZ() > site.center().z + 5, "Not on its way: " + m.position().subtract(site.center())));
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 600)
    public static void cruiseLauncherAimsAndFires(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 4).fill(30, -4, 30, 36, 8, 36, Blocks.DIRT);
        CruiseLauncherBlockEntity launcher = place(site, 0, 0, 0, ICBMBlocks.CRUISE_LAUNCHER.get(), CruiseLauncherBlockEntity.class);
        charge(launcher);
        launcher.getInventory().setStackInSlot(0, missile(Explosive.CONDENSED));
        launcher.getRadio().setChannel("test");
        LaunchOrder order = LaunchOrder.at(site.center().add(33, 2, 33), null);
        site.level.setBlockAndUpdate(site.origin.above(3), Blocks.STONE.defaultBlockState());
        helper.assertTrue(launcher.check(order) == LaunchStatus.NO_SPACE, "Would fire into the ceiling");
        site.level.removeBlock(site.origin.above(3), false);
        helper.assertTrue(launcher.check(order) != LaunchStatus.NO_SPACE, "Still blocked");
        List<String> replies = new ArrayList<>();
        helper.runAfterDelay(2, () -> {
            RadioNetwork.send(site.level, RadioMessage.trigger("other", null, c -> replies.add(c.getString())));
            helper.assertTrue(replies.isEmpty(), "Hears other channels");
            RadioNetwork.send(site.level, RadioMessage.triggerAt("test", site.center().add(33, 2, 33), null, c -> replies.add(c.getString())));
            helper.assertTrue(replies.size() == 1, "Replies: " + replies);
        });
        helper.runAfterDelay(7, () -> helper.assertTrue(site.entities(MissileEntity.class, 60).isEmpty(), "Fired before it turned"));
        helper.succeedWhen(() -> {
            helper.assertTrue(site.isAir(30, 2, 30), "Not hit");
            helper.assertTrue(launcher.getMissile().isEmpty() && launcher.getEnergy().getEnergyStored() == 0, "Nothing used up");
            site.done();
        });
    }

    /** A missile comes in, the radar sees it, warns by redstone and has a silo shoot it down. */
    @GameTest(template = "room", timeoutTicks = 800)
    public static void radarDefendsBase(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 8);
        RadarStationBlockEntity radar = place(site, 0, 0, 0, ICBMBlocks.RADAR_STATION.get(), RadarStationBlockEntity.class);
        site.level.setBlockAndUpdate(site.origin.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
        CruiseLauncherBlockEntity launcher = place(site, 0, 0, 12, ICBMBlocks.CRUISE_LAUNCHER.get(), CruiseLauncherBlockEntity.class);
        charge(launcher);
        launcher.getInventory().setStackInSlot(0, ICBMItems.SAM_MISSILE.toStack());
        launcher.getRadio().setChannel("sam");
        radar.getRadio().setChannel("sam");
        MissileEntity threat = ((MissileItem) missile(Explosive.CONDENSED).getItem()).createMissile(site.level, missile(Explosive.CONDENSED));
        threat.setPos(site.center().add(95, 40, 0));
        threat.setTarget(site.center());
        threat.setFlightLogic(new FlightLogic.Coast(1000));
        threat.setDeltaMovement(new Vec3(-0.4, -0.15, 0));
        threat.launch();
        site.level.addFreshEntity(threat);
        boolean[] seen = {false, false};
        helper.onEachTick(() -> {
            if (radar.getBlockState().getValue(RadarStationBlock.STATUS) == RadarStationBlock.Status.DANGER) {
                seen[0] = true;
            }
            seen[1] |= !site.entities(SamMissileEntity.class, 100).isEmpty();
        });
        helper.runAfterDelay(5, () -> helper.assertTrue(radar.getBlockState().getValue(RadarStationBlock.STATUS) == RadarStationBlock.Status.OFF, "Works without power"));
        long start = helper.getTick();
        helper.onEachTick(() -> {
            if (helper.getTick() >= start + 6) {
                charge(radar);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0] && seen[1], "Radar " + seen[0] + ", SAM " + seen[1]);
            helper.assertTrue(threat.isRemoved() && threat.position().distanceTo(site.center()) > 20, "Threat at " + threat.position().subtract(site.center()));
            helper.assertTrue(radar.getBlockState().getValue(RadarStationBlock.STATUS) == RadarStationBlock.Status.ON, "Radar did not calm down");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void radarPowersRedstone(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3);
        RadarStationBlockEntity radar = place(site, 0, 0, 0, ICBMBlocks.RADAR_STATION.get(), RadarStationBlockEntity.class);
        site.level.setBlockAndUpdate(site.origin.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
        charge(radar);
        MissileEntity threat = ((MissileItem) missile(Explosive.CONDENSED).getItem()).createMissile(site.level, missile(Explosive.CONDENSED));
        threat.setPos(site.center().add(30, 5, 0));
        threat.setFlightLogic(new FlightLogic.Coast(1000));
        threat.setDeltaMovement(new Vec3(-0.1, 0, 0));
        threat.launch();
        site.level.addFreshEntity(threat);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(site.level.getBlockState(site.origin.north()).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "Lamp is off");
            radar.change(Setting.TOGGLE_REDSTONE, "", null);
        });
        helper.runAfterDelay(18, () -> {
            helper.assertFalse(site.level.getBlockState(site.origin.north()).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), "Lamp is on");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 400)
    public static void empTowerFires(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 5);
        EmpTowerBlockEntity tower = place(site, 0, 0, 0, ICBMBlocks.EMP_TOWER.get(), EmpTowerBlockEntity.class);
        place(site, 0, 1, 0, ICBMBlocks.EMP_TOWER_EXTENDER.get(), Object.class);
        place(site, 0, 2, 0, ICBMBlocks.EMP_TOWER_EXTENDER.get(), Object.class);
        LauncherBaseBlockEntity near = place(site, 20, 0, 0, ICBMBlocks.LAUNCHER_BASE.get(), LauncherBaseBlockEntity.class);
        LauncherBaseBlockEntity far = place(site, 50, 0, 0, ICBMBlocks.LAUNCHER_BASE.get(), LauncherBaseBlockEntity.class);
        tower.change(Setting.RANGE, "30", null);
        helper.assertTrue(EmpTowerBlockEntity.findBelow(site.level, site.origin.above(2)) == tower, "Extender lost its tower");
        helper.assertFalse(tower.fire(null), "Fires without power");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(tower.getMaxRange() == ICBMConfig.EMP_TOWER_RANGE.get() + 2 * ICBMConfig.EMP_TOWER_BONUS.get(), "Range " + tower.getMaxRange());
            charge(tower);
            charge(near);
            charge(far);
            RadioNetwork.send(site.level, RadioMessage.trigger(tower.getRadio().getChannel(), null, c -> {
            }));
            helper.assertTrue(near.getEnergy().getEnergyStored() == 0 && far.getEnergy().getEnergyStored() > 0, "Wrong things drained");
            helper.assertFalse(tower.isReady(), "No cooldown");
            helper.assertTrue(tower.getEnergy().receiveEnergy(100, true) == 0, "Charges while cooling");
        });
        helper.runAfterDelay(10 + ICBMConfig.EMP_TOWER_COOLDOWN.get() + 5, () -> {
            helper.assertTrue(tower.getEnergy().receiveEnergy(100, true) == 100, "Never cools down");
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void batteryAndMenuWork(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        LauncherBaseBlockEntity pad = place(site, 0, 0, 0, ICBMBlocks.LAUNCHER_BASE.get(), LauncherBaseBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(site.center().add(1, 0, 0));
        player.getInventory().setItem(0, ICBMItems.BATTERY.get().charged());
        player.getInventory().setItem(1, missile(Explosive.NUCLEAR));
        player.getInventory().setItem(2, new ItemStack(Blocks.STONE));
        MachineMenu menu = new MachineMenu(1, player.getInventory(), pad, pad.getInventory());
        helper.assertTrue(menu.stillValid(player), "Menu closes");
        for (int slot = 0; slot < 3; slot++) {
            menu.quickMoveStack(player, 2 + 27 + slot);
        }
        helper.assertTrue(pad.getMissile().is(ICBMItems.MISSILES.get(Explosive.NUCLEAR).get()), "Missile not moved");
        helper.assertTrue(player.getInventory().countItem(Blocks.STONE.asItem()) == 1, "Stone is gone");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(pad.getEnergy().getEnergyStored() == ICBMConfig.LAUNCHER_CAPACITY.get(), "Not charged: " + pad.getEnergy().getEnergyStored());
            // Survives saving
            LauncherBaseBlockEntity copy = new LauncherBaseBlockEntity(pad.getBlockPos(), pad.getBlockState());
            copy.loadWithComponents(pad.saveWithoutMetadata(site.level.registryAccess()), site.level.registryAccess());
            helper.assertTrue(copy.getMissile().is(pad.getMissile().getItem()) && copy.getEnergy().getEnergyStored() == pad.getEnergy().getEnergyStored(), "Lost on reload");
            site.level.destroyBlock(site.origin, true);
            helper.assertTrue(site.entities(ItemEntity.class, 5).size() == 3, "Dropped " + site.entities(ItemEntity.class, 5));
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void badInputIsIgnored(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        LauncherScreenBlockEntity screen = place(site, 0, 0, 0, ICBMBlocks.LAUNCHER_SCREEN.get(), LauncherScreenBlockEntity.class);
        for (String bad : List.of("", "1,2", "a,b,c", "NaN,1,2", "1e300,0,0", "Infinity,0,0")) {
            screen.change(Setting.TARGET, bad, null);
            helper.assertTrue(screen.getTarget() == null, "Took " + bad);
        }
        screen.change(Setting.TARGET, " 1.5, -2,3 ", null);
        helper.assertTrue(new Vec3(1.5, -2, 3).equals(screen.getTarget()), "Got " + screen.getTarget());
        site.done();
    }
}
