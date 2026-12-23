package icbm.evo.compat;

import icbm.evo.ICBMEvo;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.block.EmpTowerBlock;
import icbm.evo.machine.block.MachineBlock;
import icbm.evo.machine.launcher.LauncherNetwork;
import icbm.evo.machine.launcher.ScreenStatus;
import icbm.evo.radio.RadioDevice;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.util.GpsData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Shows in Jade's tooltip what a machine is doing. Jade itself adds power and contents. Only loaded when Jade is there. */
@WailaPlugin
public class JadeSupport implements IWailaPlugin {
    private static final ResourceLocation MACHINE = ICBMEvo.id("machine");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(new Data(), BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new Tooltip(), MachineBlock.class);
        // Only there to run a blast or to draw something
        registration.hideTarget(ICBMEntities.BLAST.get());
        registration.hideTarget(ICBMEntities.LIGHT_BEAM.get());
        registration.hideTarget(ICBMEntities.SMOKE.get());
    }

    private static class Data implements IServerDataProvider<BlockAccessor> {
        @Override
        public ResourceLocation getUid() {
            return MACHINE;
        }

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return accessor.getBlock() instanceof MachineBlock;
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            BlockEntity tile = accessor.getBlockEntity();
            if (accessor.getBlock() instanceof EmpTowerBlock) {
                tile = tile instanceof EmpTowerBlockEntity ? tile : EmpTowerBlockEntity.findBelow(accessor.getLevel(), accessor.getPosition());
            }
            if (!(tile instanceof MachineBlockEntity machine)) {
                return;
            }
            CompoundTag status = machine.saveStatus(accessor.getLevel().registryAccess());
            CompoundTag data = new CompoundTag();
            data.putInt("input", status.getInt("status_input"));
            if (status.contains("status_text")) {
                data.put("status_text", status.get("status_text"));
                data.putBoolean("status_ready", status.getBoolean("status_ready"));
            }
            if (machine instanceof ScreenStatus.Targeted targeted && targeted.getTarget() instanceof Vec3 target) {
                data.putString("target", GpsData.format(target.x) + ", " + GpsData.format(target.y) + ", " + GpsData.format(target.z));
            }
            if (machine instanceof LauncherNetwork.Part part) {
                data.putInt("launchers", part.getLink().get().getLaunchers().size());
            }
            if (machine instanceof EmpTowerBlockEntity tower) {
                data.putInt("range", tower.getRange());
            } else if (machine instanceof RadarStationBlockEntity radar) {
                data.putInt("range", radar.getDetectionRange());
                data.putInt("incoming", radar.getIncoming().size());
                data.putInt("detected", radar.getDetected().size());
            }
            if (machine instanceof RadioDevice device && !device.getRadio().isDisabled()) {
                data.putString("channel", device.getRadio().getChannel());
            }
            tag.put(MACHINE.toString(), data);
        }
    }

    private static class Tooltip implements IBlockComponentProvider {
        @Override
        public ResourceLocation getUid() {
            return MACHINE;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!accessor.getServerData().contains(MACHINE.toString())) {
                return;
            }
            CompoundTag data = accessor.getServerData().getCompound(MACHINE.toString());
            if (data.contains("status_text")) {
                ScreenStatus status = ScreenStatus.load(data, accessor.getLevel().registryAccess());
                for (String line : status.text().getString().split("\n")) {
                    if (!line.isBlank()) {
                        tooltip.add(Component.literal(line.strip()).withStyle(status.ready() ? ChatFormatting.GREEN : ChatFormatting.RED));
                    }
                }
            }
            if (data.contains("incoming")) {
                int incoming = data.getInt("incoming"), detected = data.getInt("detected");
                tooltip.add(Component.translatable("jade.icbm_evo.missiles", incoming + detected, incoming).withStyle(incoming > 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
            }
            if (data.getInt("input") > 0) {
                tooltip.add(Component.translatable("jade.icbm_evo.input", data.getInt("input")));
            }
            if (data.contains("target")) {
                tooltip.add(Component.translatable("jade.icbm_evo.target", data.getString("target")));
            }
            if (data.getInt("launchers") > 1) {
                tooltip.add(Component.translatable("jade.icbm_evo.launchers", data.getInt("launchers")));
            }
            if (data.contains("range")) {
                tooltip.add(Component.translatable("jade.icbm_evo.range", data.getInt("range")));
            }
            if (accessor.getPlayer().isShiftKeyDown() && data.contains("channel")) {
                tooltip.add(Component.translatable("jade.icbm_evo.channel", data.getString("channel")));
            }
        }
    }
}
