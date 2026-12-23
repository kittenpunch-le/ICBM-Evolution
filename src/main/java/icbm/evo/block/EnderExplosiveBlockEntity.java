package icbm.evo.block;

import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.util.GpsData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Remembers where a placed ender explosive leads. */
public class EnderExplosiveBlockEntity extends BlockEntity {
    @Nullable
    private GpsData target;

    public EnderExplosiveBlockEntity(BlockPos pos, BlockState state) {
        super(ICBMBlockEntities.ENDER_EXPLOSIVES.get(), pos, state);
    }

    public void setTarget(@Nullable GpsData target) {
        this.target = target;
        setChanged();
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        target = input.get(ICBMComponents.GPS);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ICBMComponents.GPS, target);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("target");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (target != null) {
            GpsData.CODEC.encodeStart(NbtOps.INSTANCE, target).ifSuccess(t -> tag.put("target", t));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = tag.contains("target") ? GpsData.CODEC.parse(NbtOps.INSTANCE, tag.get("target")).result().orElse(null) : null;
    }
}
