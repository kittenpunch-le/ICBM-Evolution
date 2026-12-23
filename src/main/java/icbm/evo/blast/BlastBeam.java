package icbm.evo.blast;

import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.Entity;
import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.entity.LightBeamEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A pillar of light that charges up, tears the ground open and then changes the land around it. */
public abstract class BlastBeam extends TickingBlast {
    private static final int CHARGE_TICKS = 100;

    private final int color;
    private LightBeamEntity beam;
    private boolean lifted;
    private int timer = CHARGE_TICKS;
    private BlockScan scan;
    private BlockQueue queue;

    protected BlastBeam(BlastContext context, double size, int color) {
        super(context, size);
        this.color = color;
    }

    @Override
    protected void onStart(boolean resumed) {
        if (!resumed) {
            ICBMSounds.play(level, x, y, z, ICBMSounds.BEAM_CHARGING, 4, 0.8F);
            level.explode(context.source() == null ? beamSource() : context.source(), x, y, z, 4, true, Level.ExplosionInteraction.TNT);
        }
        beam = new LightBeamEntity(ICBMEntities.LIGHT_BEAM.get(), level);
        beam.setPos(pos);
        beam.configure(color, 1, 2);
        beam.setTarget(0.2F);
        level.addFreshEntity(beam);
        if (!lifted) {
            scan = new BlockScan(blockPos, Math.max(5, radius / 10), this::canChange);
        }
    }

    /** Some claim mods ignore explosions without a source. */
    private Entity beamSource() {
        return new PrimedTnt(level, x, y, z, null);
    }

    private boolean canChange(BlockPos at) {
        if (!level.isInWorldBounds(at) || !level.isLoaded(at)) {
            return false;
        }
        BlockState state = level.getBlockState(at);
        return !state.isAir() && (state.liquid() || state.getDestroySpeed(level, at) >= 0) && Protection.canChange(level, at);
    }

    @Override
    protected boolean tick() {
        if (!lifted) {
            if (BlastBudget.run(scan::step)) {
                lifted = true;
                beam.setTarget(0.5F);
                for (long packed : scan.result()) {
                    FlyingBlockEntity.launch(level, BlockPos.of(packed), e -> e.setBlockGravity(FlyingBlockEntity.DEFAULT_GRAVITY - 0.01F));
                }
                scan = null;
            }
            return false;
        }
        if (timer > 0) {
            if (--timer == 0) {
                beam.setTarget(0.8F);
                scan = new BlockScan(blockPos, radius, this::canChange);
            }
            return false;
        }
        if (queue == null) {
            if (scan == null) {
                scan = new BlockScan(blockPos, radius, this::canChange);
            }
            if (BlastBudget.run(scan::step)) {
                beam.setTarget(1);
                long[] blocks = scan.result();
                BlockScan.sortByDistance(blocks, blockPos);
                queue = new BlockQueue(blocks, this::changeBlock);
            }
            return false;
        }
        return BlastBudget.run(queue::step);
    }

    private void changeBlock(BlockPos at) {
        double distance = Math.sqrt(at.distSqr(blockPos));
        changeBlock(at, level.getBlockState(at), distance, 1 - distance / radius);
    }

    /** @param closeness 1 in the centre, 0 at the edge */
    protected abstract void changeBlock(BlockPos at, BlockState state, double distance, double closeness);

    protected boolean isAffected(double distance, double closeness) {
        return distance <= Math.max(1, radius * 0.3) || random.nextDouble() < closeness;
    }

    @Override
    protected void onFinish() {
        ICBMSounds.play(level, x, y, z, ICBMSounds.POWER_DOWN, 4, 0.8F);
        beam.die();
    }

    @Override
    public void onCancel() {
        if (beam != null) {
            beam.die();
        }
    }

    protected void setTimeOfDay(int time) {
        if (ICBMConfig.ALLOW_DAY_NIGHT.get() && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            long days = level.getDayTime() / Level.TICKS_PER_DAY;
            level.setDayTime(days * Level.TICKS_PER_DAY + time);
        }
    }

    @Override
    public void save(CompoundTag tag) {
        super.save(tag);
        tag.putBoolean("lifted", lifted);
        tag.putInt("timer", timer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        lifted = tag.getBoolean("lifted");
        timer = tag.getInt("timer");
    }
}
