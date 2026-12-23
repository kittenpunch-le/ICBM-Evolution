package icbm.evo.compat;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.GenericPeripheral;
import dan200.computercraft.api.peripheral.PeripheralType;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.MissileEntity;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.Setting;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LaunchOrder;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import icbm.evo.machine.launcher.LaunchStatus;
import icbm.evo.machine.launcher.ScreenStatus;
import icbm.evo.radio.RadioDevice;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lets the computers of ComputerCraft use the machines. Only loaded when ComputerCraft is there.
 * It already knows how to read power and slots, so only what is special about each machine is here.
 */
public final class ComputerSupport {
    public static void register() {
        ComputerCraftAPI.registerGenericSource(new LauncherScreenMethods());
        ComputerCraftAPI.registerGenericSource(new CruiseLauncherMethods());
        ComputerCraftAPI.registerGenericSource(new RadarMethods());
        ComputerCraftAPI.registerGenericSource(new EmpTowerMethods());
    }

    private abstract static class Methods implements GenericPeripheral {
        private final String name;

        private Methods(String name) {
            this.name = name;
        }

        @Override
        public String id() {
            return ICBMEvo.id(name).toString();
        }

        @Override
        public PeripheralType getType() {
            return PeripheralType.ofType("icbm_" + name);
        }
    }

    private static Map<String, Object> describe(ScreenStatus status) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ready", status.ready());
        result.put("message", status.text().getString());
        return result;
    }

    private static Map<String, Double> describe(Vec3 pos) {
        Map<String, Double> result = new LinkedHashMap<>();
        result.put("x", pos.x);
        result.put("y", pos.y);
        result.put("z", pos.z);
        return result;
    }

    private static Vec3 readTarget(double x, double y, double z) throws LuaException {
        Vec3 target = Setting.parsePosition(x + "," + y + "," + z);
        if (target == null) {
            throw new LuaException("Not a valid position");
        }
        return target;
    }

    private static String getChannel(MachineBlockEntity machine) {
        return ((RadioDevice) machine).getRadio().getChannel();
    }

    private static void setChannel(MachineBlockEntity machine, String channel) {
        machine.change(Setting.CHANNEL, channel, null);
    }

    /** Fires every launcher that the screen is connected to. */
    public static final class LauncherScreenMethods extends Methods {
        private LauncherScreenMethods() {
            super("launcher_screen");
        }

        @LuaFunction(mainThread = true)
        public Map<String, Double> getTarget(LauncherScreenBlockEntity screen) {
            return screen.getTarget() == null ? null : describe(screen.getTarget());
        }

        @LuaFunction(mainThread = true)
        public void setTarget(LauncherScreenBlockEntity screen, double x, double y, double z) throws LuaException {
            screen.setTarget(readTarget(x, y, z));
        }

        @LuaFunction(mainThread = true)
        public Map<String, Object> getStatus(LauncherScreenBlockEntity screen) {
            return describe(screen.getScreenStatus());
        }

        @LuaFunction(mainThread = true)
        public int getLauncherCount(LauncherScreenBlockEntity screen) {
            return screen.getLink().get().getLaunchers().size();
        }

        /** Returns true if at least one missile is on its way. */
        @LuaFunction(mainThread = true)
        public boolean launch(LauncherScreenBlockEntity screen) {
            return screen.launch(null, null);
        }

        @LuaFunction(value = "getChannel", mainThread = true)
        public String readChannel(LauncherScreenBlockEntity screen) {
            return ComputerSupport.getChannel(screen);
        }

        @LuaFunction(value = "setChannel", mainThread = true)
        public void writeChannel(LauncherScreenBlockEntity screen, String channel) {
            ComputerSupport.setChannel(screen, channel);
        }
    }

    public static final class CruiseLauncherMethods extends Methods {
        private CruiseLauncherMethods() {
            super("cruise_launcher");
        }

        private static ScreenStatus check(CruiseLauncherBlockEntity launcher) {
            return ScreenStatus.of(launcher.check(LaunchOrder.at(launcher.getTarget(), null)));
        }

        @LuaFunction(mainThread = true)
        public Map<String, Double> getTarget(CruiseLauncherBlockEntity launcher) {
            return launcher.getTarget() == null ? null : describe(launcher.getTarget());
        }

        @LuaFunction(mainThread = true)
        public void setTarget(CruiseLauncherBlockEntity launcher, double x, double y, double z) throws LuaException {
            launcher.setTarget(readTarget(x, y, z));
        }

        @LuaFunction(mainThread = true)
        public Map<String, Object> getStatus(CruiseLauncherBlockEntity launcher) {
            return describe(check(launcher));
        }

        /** Returns true if the missile is on its way, or will be as soon as the launcher has turned. */
        @LuaFunction(mainThread = true)
        public boolean launch(CruiseLauncherBlockEntity launcher) {
            LaunchStatus status = launcher.launch(LaunchOrder.at(launcher.getTarget(), null));
            return !status.blocking();
        }

        @LuaFunction(value = "getChannel", mainThread = true)
        public String readChannel(CruiseLauncherBlockEntity launcher) {
            return ComputerSupport.getChannel(launcher);
        }

        @LuaFunction(value = "setChannel", mainThread = true)
        public void writeChannel(CruiseLauncherBlockEntity launcher, String channel) {
            ComputerSupport.setChannel(launcher, channel);
        }
    }

    public static final class RadarMethods extends Methods {
        private RadarMethods() {
            super("radar");
        }

        private static void add(List<Map<String, Object>> result, List<MissileEntity> missiles, boolean incoming) {
            for (MissileEntity missile : missiles) {
                Map<String, Object> entry = new LinkedHashMap<>(describe(missile.position()));
                entry.put("name", missile.getName().getString());
                entry.put("speed", missile.getDeltaMovement().length() * 20);
                entry.put("incoming", incoming);
                result.add(entry);
            }
        }

        /** Every missile in sight with position, name, speed in blocks per second, and whether it is a threat. */
        @LuaFunction(mainThread = true)
        public List<Map<String, Object>> getMissiles(RadarStationBlockEntity radar) {
            List<Map<String, Object>> result = new ArrayList<>();
            add(result, radar.getIncoming(), true);
            add(result, radar.getDetected(), false);
            return result;
        }

        @LuaFunction(mainThread = true)
        public int getRange(RadarStationBlockEntity radar) {
            return radar.getDetectionRange();
        }

        @LuaFunction(mainThread = true)
        public void setRange(RadarStationBlockEntity radar, int range) {
            radar.change(Setting.RANGE, String.valueOf(range), null);
        }

        @LuaFunction(mainThread = true)
        public int getTriggerRange(RadarStationBlockEntity radar) {
            return radar.getTriggerRange();
        }

        @LuaFunction(mainThread = true)
        public void setTriggerRange(RadarStationBlockEntity radar, int range) {
            radar.change(Setting.TRIGGER_RANGE, String.valueOf(range), null);
        }

        @LuaFunction(value = "getChannel", mainThread = true)
        public String readChannel(RadarStationBlockEntity radar) {
            return ComputerSupport.getChannel(radar);
        }

        @LuaFunction(value = "setChannel", mainThread = true)
        public void writeChannel(RadarStationBlockEntity radar, String channel) {
            ComputerSupport.setChannel(radar, channel);
        }
    }

    public static final class EmpTowerMethods extends Methods {
        private EmpTowerMethods() {
            super("emp_tower");
        }

        @LuaFunction(mainThread = true)
        public boolean isReady(EmpTowerBlockEntity tower) {
            return tower.isReady();
        }

        /** From 0 to 1. */
        @LuaFunction(mainThread = true)
        public double getCharge(EmpTowerBlockEntity tower) {
            return tower.getCharge();
        }

        @LuaFunction(mainThread = true)
        public int getRange(EmpTowerBlockEntity tower) {
            return tower.getRange();
        }

        @LuaFunction(mainThread = true)
        public int getMaxRange(EmpTowerBlockEntity tower) {
            return tower.getMaxRange();
        }

        @LuaFunction(mainThread = true)
        public void setRange(EmpTowerBlockEntity tower, int range) {
            tower.change(Setting.RANGE, String.valueOf(range), null);
        }

        /** Returns false if it was not ready. */
        @LuaFunction(mainThread = true)
        public boolean fire(EmpTowerBlockEntity tower) {
            return tower.fire(null);
        }

        @LuaFunction(value = "getChannel", mainThread = true)
        public String readChannel(EmpTowerBlockEntity tower) {
            return ComputerSupport.getChannel(tower);
        }

        @LuaFunction(value = "setChannel", mainThread = true)
        public void writeChannel(EmpTowerBlockEntity tower, String channel) {
            ComputerSupport.setChannel(tower, channel);
        }
    }

    private ComputerSupport() {
    }
}
