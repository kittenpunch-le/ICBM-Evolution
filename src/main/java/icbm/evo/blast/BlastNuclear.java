package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.compat.MekanismRadiation;
import icbm.evo.explosive.BlastContext;
import icbm.evo.network.BlastEffectPayload;
import icbm.evo.reg.ICBMDataMaps;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Nuclear and thermobaric blasts. A nuke also leaves fallout behind and mutates animals and villagers. */
public class BlastNuclear extends TickingBlast {
    /** The sound starts with a tremor in the ground. The hit comes this many ticks later. */
    private static final int BUILD_UP = 21;

    private enum Phase {SCAN, DESTROY, FALLOUT_SCAN, FALLOUT, DONE}

    private final boolean nuclear;
    private final double energy;
    private final double damageRadius;
    private final double damagePower;
    private Phase phase = Phase.SCAN;
    private RayScan rays;
    private BlockScan fallout;
    private BlockQueue queue;

    public BlastNuclear(BlastContext context, boolean nuclear) {
        super(context, nuclear ? ICBMConfig.NUCLEAR_SIZE.get() : ICBMConfig.THERMOBARIC_SIZE.get());
        this.nuclear = nuclear;
        this.energy = nuclear ? ICBMConfig.NUCLEAR_ENERGY.get() : ICBMConfig.THERMOBARIC_ENERGY.get();
        this.damageRadius = (nuclear ? ICBMConfig.NUCLEAR_DAMAGE_RADIUS.get() : ICBMConfig.THERMOBARIC_DAMAGE_RADIUS.get()) * context.scale();
        this.damagePower = energy * (nuclear ? ICBMConfig.NUCLEAR_DAMAGE_MULTIPLIER.get() : ICBMConfig.THERMOBARIC_DAMAGE_MULTIPLIER.get());
    }

    @Override
    protected void onStart(boolean resumed) {
        if (!resumed) {
            ICBMSounds.play(level, x, y, z, ICBMSounds.EXPLOSION, 10, 1); // Another pitch would move the hit
        }
        if (phase == Phase.SCAN) {
            rays = new RayScan(this, radius, energy);
        } else {
            startFallout();
        }
    }

    @Override
    protected boolean tick() {
        if (age == BUILD_UP) {
            damageEntities(damageRadius, damagePower);
            BlastEffectPayload.send(level, BlastEffectPayload.Kind.MUSHROOM_CLOUD, pos, radius);
        }
        switch (phase) {
            case SCAN -> {
                if (BlastBudget.run(rays::step)) {
                    long[] blocks = rays.result();
                    rays = null;
                    BlockScan.sortByDistance(blocks, blockPos);
                    queue = new BlockQueue(blocks, at -> clearBlock(at, Block.UPDATE_ALL));
                    phase = Phase.DESTROY;
                }
            }
            case DESTROY -> {
                if (age >= BUILD_UP && BlastBudget.run(queue::step)) {
                    queue = null;
                    damageEntities(damageRadius, damagePower);
                    if (!nuclear) {
                        phase = Phase.DONE;
                        break;
                    }
                    for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area(ICBMConfig.NUCLEAR_MUTATION.get() * context.scale()))) {
                        if (!Protection.isSheltered(entity)) {
                            mutate(entity);
                        }
                    }
                    startFallout();
                }
            }
            case FALLOUT_SCAN -> {
                if (BlastBudget.run(fallout::step)) {
                    queue = new BlockQueue(fallout.result(), this::irradiate);
                    fallout = null;
                    phase = Phase.FALLOUT;
                }
            }
            case FALLOUT -> {
                if (BlastBudget.run(queue::step)) {
                    phase = Phase.DONE;
                }
            }
            case DONE -> {
            }
        }
        return phase == Phase.DONE;
    }

    private void startFallout() {
        if (MekanismRadiation.isUsed()) {
            MekanismRadiation.release(level, blockPos, ICBMConfig.NUCLEAR_MEKANISM_RADIATION.get() * context.scale());
            phase = Phase.DONE;
            return;
        }
        phase = Phase.FALLOUT_SCAN;
        fallout = new BlockScan(blockPos, ICBMConfig.NUCLEAR_ROT.get() * context.scale(), at -> {
            if (!level.isInWorldBounds(at) || !level.isLoaded(at)) {
                return false;
            }
            BlockState state = level.getBlockState(at);
            if (state.isAir()) {
                return false;
            }
            ICBMDataMaps.Swap swap = ICBMDataMaps.get(ICBMDataMaps.RADIATION, state);
            return swap != null && random.nextFloat() <= swap.chance();
        });
    }

    private void irradiate(BlockPos at) {
        ICBMDataMaps.Swap swap = ICBMDataMaps.get(ICBMDataMaps.RADIATION, level.getBlockState(at));
        if (swap != null && Protection.canChange(level, at)) {
            level.setBlock(at, swap.block(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    /** Pigs turn into zombified piglins and villagers into zombie villagers. Returns true if it did either. */
    public static boolean mutate(LivingEntity entity) {
        if (entity instanceof Pig pig) {
            return pig.convertTo(EntityType.ZOMBIFIED_PIGLIN, false) instanceof ZombifiedPiglin;
        }
        if (entity instanceof Villager villager) {
            ZombieVillager zombie = villager.convertTo(EntityType.ZOMBIE_VILLAGER, false);
            if (zombie == null) {
                return false;
            }
            zombie.setVillagerData(villager.getVillagerData());
            zombie.setVillagerXp(villager.getVillagerXp());
            return true;
        }
        return false;
    }

    @Override
    public void save(CompoundTag tag) {
        super.save(tag);
        tag.putBoolean("fallout", phase.ordinal() >= Phase.FALLOUT_SCAN.ordinal());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        phase = tag.getBoolean("fallout") ? Phase.FALLOUT_SCAN : Phase.SCAN;
    }
}
