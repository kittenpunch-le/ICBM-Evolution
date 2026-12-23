package icbm.evo.block;

import com.mojang.serialization.MapCodec;
import icbm.evo.ICBMConfig;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMSounds;
import icbm.evo.util.ProtectiveArmor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Hurts living things nearby until it decays into an ordinary block. */
public class RadioactiveBlock extends Block {
    private final Block decaysTo;

    public RadioactiveBlock(Block decaysTo, Properties properties) {
        super(properties.randomTicks());
        this.decaysTo = decaysTo;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new RadioactiveBlock(decaysTo, p));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!level.isClientSide) {
            schedule(level, pos);
        }
    }

    private void schedule(Level level, BlockPos pos) {
        if (!ICBMConfig.RADIOACTIVE_RANDOM_ONLY.get() && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, level.random.nextInt(ICBMConfig.RADIOACTIVE_DELAY.get()) + 1);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean decayed = random.nextFloat() < ICBMConfig.RADIOACTIVE_DECAY_CHANCE.get();
        irradiate(level, pos, random);
        if (decayed) {
            level.setBlockAndUpdate(pos, decaysTo.defaultBlockState());
        } else {
            schedule(level, pos);
        }
    }

    private static void irradiate(ServerLevel level, BlockPos pos, RandomSource random) {
        int range = ICBMConfig.RADIOACTIVE_RANGE.get();
        double chance = ICBMConfig.RADIOACTIVE_EFFECT_CHANCE.get();
        if (range <= 0 || chance <= 0) {
            return;
        }
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(range))) {
            // Already hurt this moment. With thousands of blocks around, most checks end here
            if (entity.invulnerableTime > entity.invulnerableDuration / 2 || random.nextFloat() >= chance) {
                continue;
            }
            float protection = ProtectiveArmor.getRating(entity);
            if (protection < ICBMConfig.PROTECTION_RADIATION.get() || protection < random.nextFloat()) {
                entity.hurt(ICBMDamage.of(level, ICBMDamage.RADIOACTIVE), ICBMConfig.RADIOACTIVE_DAMAGE.get().floatValue());
                if (ICBMConfig.RADIOACTIVE_WITHER.get() > 0) {
                    entity.addEffect(new MobEffectInstance(MobEffects.WITHER, ICBMConfig.RADIOACTIVE_WITHER.get()));
                }
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) == 0) {
            level.playLocalSound(pos, ICBMSounds.RADIOACTIVE_TICK.get(), SoundSource.BLOCKS, 1 + random.nextFloat() * 0.5F, 1 + random.nextFloat() * 0.2F, true);
        }
    }
}
