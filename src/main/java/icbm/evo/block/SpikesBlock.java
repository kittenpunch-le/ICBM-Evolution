package icbm.evo.block;

import com.mojang.serialization.MapCodec;
import icbm.evo.ICBMConfig;
import icbm.evo.reg.ICBMDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

import javax.annotation.Nullable;

/** Hurts whatever walks through. */
public class SpikesBlock extends Block {
    public enum Kind {PLAIN, POISON, FIRE}

    private static final int EFFECT_SECONDS = 7;

    private final Kind kind;

    public SpikesBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new SpikesBlock(kind, p));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }
        double damage = switch (kind) {
            case PLAIN -> ICBMConfig.SPIKE_DAMAGE.get();
            case POISON -> ICBMConfig.SPIKE_POISON_DAMAGE.get();
            case FIRE -> ICBMConfig.SPIKE_FIRE_DAMAGE.get();
        };
        if (damage > 0) {
            living.hurt(ICBMDamage.of(level, ICBMDamage.SPIKES), (float) damage);
        }
        if (kind == Kind.POISON) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, EFFECT_SECONDS * 20));
        } else if (kind == Kind.FIRE) {
            living.igniteForSeconds(EFFECT_SECONDS);
        }
    }

    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return PathType.DAMAGE_OTHER;
    }
}
