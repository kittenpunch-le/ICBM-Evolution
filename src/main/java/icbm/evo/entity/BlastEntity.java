package icbm.evo.entity;

import icbm.evo.ICBMEvo;
import icbm.evo.blast.TickingBlast;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.util.GpsData;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/** Invisible carrier that keeps a slow blast going, across world saves too. */
public class BlastEntity extends Entity {
    @Nullable
    private TickingBlast blast;
    @Nullable
    private CompoundTag saved;

    public BlastEntity(EntityType<? extends BlastEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public BlastEntity(TickingBlast blast) {
        this(ICBMEntities.BLAST.get(), blast.getContext().level());
        this.blast = blast;
        setPos(blast.getContext().pos());
    }

    @Nullable
    public TickingBlast getBlast() {
        return blast;
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (blast == null) {
            blast = restore(level);
            if (blast == null) {
                discard();
                return;
            }
        }
        try {
            if (blast.run()) {
                discard();
            }
        } catch (RuntimeException e) {
            ICBMEvo.LOGGER.error("Blast {} at {} failed and was stopped", blast.type.getSerializedName(), position(), e);
            discard();
        }
    }

    /** Stops the blast before it is done. */
    public void cancel() {
        if (blast != null) {
            blast.onCancel();
        }
        discard();
    }

    @Nullable
    private TickingBlast restore(ServerLevel level) {
        if (saved == null) {
            return null;
        }
        Explosive explosive = Explosive.byName(saved.getString("explosive"));
        if (explosive == null) {
            return null;
        }
        UUID owner = saved.hasUUID("owner") ? saved.getUUID("owner") : null;
        BlastContext context = BlastContext.at(level, position())
            .from(null, owner == null ? null : level.getEntity(owner))
            .scaled(saved.contains("scale") ? saved.getFloat("scale") : 1)
            .facing(Direction.byName(saved.getString("direction")))
            .targeting(GpsData.CODEC.parse(NbtOps.INSTANCE, saved.getCompound("target")).result().orElse(null));
        if (explosive.createBlast(context) instanceof TickingBlast ticking) {
            ticking.load(saved.getCompound("blast"));
            saved = null;
            return ticking;
        }
        return null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (blast == null) {
            if (saved != null) {
                tag.put("data", saved);
            }
            return;
        }
        BlastContext context = blast.getContext();
        CompoundTag data = new CompoundTag();
        data.putString("explosive", blast.type.getSerializedName());
        data.putFloat("scale", context.scale());
        if (context.direction() != null) {
            data.putString("direction", context.direction().getName());
        }
        if (context.target() != null) {
            GpsData.CODEC.encodeStart(NbtOps.INSTANCE, context.target()).ifSuccess(t -> data.put("target", t));
        }
        if (context.owner() != null) {
            data.putUUID("owner", context.owner().getUUID());
        }
        CompoundTag state = new CompoundTag();
        blast.save(state);
        data.put("blast", state);
        tag.put("data", data);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("data", Tag.TAG_COMPOUND)) {
            saved = tag.getCompound("data");
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }
}
