package icbm.evo.content.block;

import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Block entity for the EMP tower — the 1.21.1 port of icbm.classic's TileEMPTower, simplified
 * to a redstone-triggered EMP burst. On a rising redstone edge it emits a shockwave that
 * confuses and slows living entities within range, on a cooldown.
 */
public class TileEMPTower extends BlockEntity
{
    private static final int EMP_RADIUS = 16;
    private static final int COOLDOWN = 60;

    private int cooldown;
    private boolean wasPowered;

    public TileEMPTower(BlockPos pos, BlockState state)
    {
        super(ICBMBlockEntities.EMP_TOWER.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TileEMPTower be)
    {
        if (!(level instanceof ServerLevel serverLevel))
        {
            return;
        }
        if (be.cooldown > 0)
        {
            be.cooldown--;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered && !be.wasPowered && be.cooldown <= 0)
        {
            be.empBurst(serverLevel, pos);
            be.cooldown = COOLDOWN;
        }
        be.wasPowered = powered;
    }

    private void empBurst(ServerLevel level, BlockPos pos)
    {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 200,
                EMP_RADIUS * 0.5, EMP_RADIUS * 0.5, EMP_RADIUS * 0.5, 0.1);
        level.playSound(null, x, y, z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 3.0F, 0.5F);

        AABB area = new AABB(x, y, z, x, y, z).inflate(EMP_RADIUS);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area))
        {
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        }
        setChanged();
    }
}