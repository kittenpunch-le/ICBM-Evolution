package icbm.evo.content.block;

import icbm.evo.content.entity.EntityMissileActionable;
import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Block entity for the radar station — the 1.21.1 port of icbm.classic's TileRadarStation,
 * simplified to passive missile tracking. Periodically scans for live missiles in a 128-block
 * sphere, stores the count and emits feedback particles while a contact is held.
 */
public class TileRadarStation extends BlockEntity
{
    private static final int SCAN_RANGE = 128;
    private static final int SCAN_PERIOD = 40;

    private int missileCount;
    private int scanCooldown;

    public TileRadarStation(BlockPos pos, BlockState state)
    {
        super(ICBMBlockEntities.RADAR_STATION.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TileRadarStation be)
    {
        if (!(level instanceof ServerLevel serverLevel))
        {
            return;
        }
        if (be.scanCooldown > 0)
        {
            be.scanCooldown--;
            return;
        }
        be.scanCooldown = SCAN_PERIOD;

        AABB area = new AABB(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5).inflate(SCAN_RANGE);
        int count = serverLevel.getEntitiesOfClass(EntityMissileActionable.class, area, EntityMissileActionable::isAlive).size();

        if (count != be.missileCount)
        {
            be.missileCount = count;
            be.setChanged();
        }
        if (count > 0)
        {
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.01);
        }
    }

    public int getMissileCount()
    {
        return missileCount;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.putInt("MissileCount", missileCount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        this.missileCount = tag.getInt("MissileCount");
    }
}