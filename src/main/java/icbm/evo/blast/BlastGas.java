package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.network.GasPayload;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMSounds;
import icbm.evo.util.ProtectiveArmor;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Holder;

/** A cloud that flows around walls and affects whoever stands in it. */
public class BlastGas extends TickingBlast {
    public enum Kind {
        COLORS(-1), DEBILITATION(0xFFFFFF), CHEMICAL(0xCCCC00), CONTAGIOUS(0x4DCC00);

        final int color;

        Kind(int color) {
            this.color = color;
        }
    }

    private static final int INTERVAL = 5;

    private final Kind kind;
    private final int duration;
    private final LongOpenHashSet cloud = new LongOpenHashSet();
    private LongArrayFIFOQueue edge = new LongArrayFIFOQueue();
    private final Int2IntOpenHashMap exposure = new Int2IntOpenHashMap();
    private int lastRadius;

    public BlastGas(BlastContext context, Kind kind) {
        super(context, switch (kind) {
            case COLORS -> ICBMConfig.COLORS_SIZE.get();
            case DEBILITATION -> ICBMConfig.DEBILITATION_SIZE.get();
            case CHEMICAL -> ICBMConfig.CHEMICAL_SIZE.get();
            case CONTAGIOUS -> ICBMConfig.CONTAGIOUS_SIZE.get();
        });
        this.kind = kind;
        this.duration = switch (kind) {
            case COLORS, DEBILITATION -> 600;
            case CHEMICAL -> ICBMConfig.CHEMICAL_DURATION.get();
            case CONTAGIOUS -> ICBMConfig.CONTAGIOUS_DURATION.get();
        };
    }

    @Override
    protected void onStart(boolean resumed) {
        cloud.add(blockPos.asLong());
        edge.enqueue(blockPos.asLong());
        if (!resumed) {
            ICBMSounds.play(level, x, y, z, ICBMSounds.DEBILITATION, 4, random.nextFloat() * 0.1F + 0.95F);
        }
    }

    @Override
    protected boolean tick() {
        if (age % INTERVAL == 0) {
            spread();
            if (kind != Kind.COLORS) {
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area(radius), this::isExposed)) {
                    float protection = ProtectiveArmor.getRating(entity);
                    if (protection < requiredProtection() || protection < random.nextFloat()) {
                        affect(entity, exposure.addTo(entity.getId(), 1) + 1);
                    }
                }
            }
        }
        return age > duration;
    }

    private double requiredProtection() {
        return switch (kind) {
            case CHEMICAL -> ICBMConfig.PROTECTION_CHEMICAL.get();
            case CONTAGIOUS -> ICBMConfig.PROTECTION_VIRAL.get();
            default -> ICBMConfig.PROTECTION_DEBILITATION.get();
        };
    }

    private boolean isExposed(LivingEntity entity) {
        return entity.isAlive() && !isUntouchable(entity) && !Protection.isSheltered(entity)
            && (cloud.contains(entity.blockPosition().asLong()) || cloud.contains(BlockPos.containing(entity.getEyePosition()).asLong()));
    }

    private void affect(LivingEntity entity, int hits) {
        switch (kind) {
            case DEBILITATION -> {
                addEffect(entity, MobEffects.POISON, 18, 0);
                addEffect(entity, MobEffects.DIG_SLOWDOWN, 60, 0);
                addEffect(entity, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
            }
            case CHEMICAL -> {
                addEffect(entity, MobEffects.POISON, 30, 0);
                addEffect(entity, MobEffects.CONFUSION, 30, 0);
                addSickness(entity, 0);
                if (hits > ICBMConfig.CHEMICAL_BUILDUP.get()) {
                    entity.hurt(ICBMDamage.of(level, ICBMDamage.CHEMICAL, context.source(), context.owner()),
                        (float) Math.max(ICBMConfig.CHEMICAL_MIN_DAMAGE.get(), hits * ICBMConfig.CHEMICAL_SCALE.get()));
                }
            }
            case CONTAGIOUS -> {
                addEffect(entity, MobEffects.POISON, 45, 3);
                addEffect(entity, MobEffects.BLINDNESS, 15, 3);
                addSickness(entity, 3);
                if (!BlastNuclear.mutate(entity) && hits > ICBMConfig.CONTAGIOUS_BUILDUP.get()) {
                    entity.hurt(ICBMDamage.of(level, ICBMDamage.CONTAGIOUS, context.source(), context.owner()),
                        (float) Math.max(ICBMConfig.CONTAGIOUS_MIN_DAMAGE.get(), hits * ICBMConfig.CONTAGIOUS_SCALE.get()));
                }
            }
            case COLORS -> {
            }
        }
    }

    private static void addSickness(LivingEntity entity, int amplifier) {
        addEffect(entity, MobEffects.HUNGER, 30, amplifier);
        addEffect(entity, MobEffects.WEAKNESS, 35, amplifier);
        addEffect(entity, MobEffects.DIG_SLOWDOWN, 60, amplifier);
    }

    /** Milk does not cure these, only the antidote does. */
    private static void addEffect(LivingEntity entity, Holder<MobEffect> effect, int seconds, int amplifier) {
        MobEffectInstance instance = new MobEffectInstance(effect, seconds * 20, amplifier);
        instance.getCures().clear();
        entity.addEffect(instance);
    }

    private void spread() {
        int size = (int) Math.floor(Math.ceil(radius) * Math.min(1, 2.0 * age / duration + 0.1));
        if (size == lastRadius) {
            return;
        }
        lastRadius = size;
        if (edge.isEmpty()) {
            for (long packed : cloud) {
                if (random.nextBoolean()) {
                    edge.enqueue(packed);
                }
            }
        }
        LongArrayList added = new LongArrayList();
        LongArrayFIFOQueue next = new LongArrayFIFOQueue();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        while (!edge.isEmpty()) {
            long from = edge.dequeueLong();
            boolean blocked = false;
            for (Direction direction : Direction.values()) {
                cursor.set(from).move(direction);
                long packed = cursor.asLong();
                if (cloud.contains(packed)) {
                    continue;
                }
                if (cursor.distSqr(blockPos) > (double) size * size) {
                    blocked = true;
                    continue;
                }
                if (level.isLoaded(cursor) && canFlowInto(cursor, direction)) {
                    cloud.add(packed);
                    added.add(packed);
                    edge.enqueue(packed);
                }
            }
            if (blocked) {
                next.enqueue(from);
            }
        }
        edge = next;
        if (!added.isEmpty()) {
            GasPayload.send(level, pos, added, kind.color, Math.max(20, duration - age));
        }
    }

    private boolean canFlowInto(BlockPos at, Direction direction) {
        VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
        if (shape.isEmpty()) {
            return true;
        }
        AABB box = shape.bounds();
        boolean fullX = box.minX <= 0 && box.maxX >= 1;
        boolean fullY = box.minY <= 0 && box.maxY >= 1;
        boolean fullZ = box.minZ <= 0 && box.maxZ >= 1;
        return !switch (direction.getAxis()) {
            case X -> fullY && fullZ;
            case Y -> fullX && fullZ;
            case Z -> fullX && fullY;
        };
    }
}
