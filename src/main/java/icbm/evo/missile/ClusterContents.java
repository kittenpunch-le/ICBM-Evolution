package icbm.evo.missile;

import icbm.evo.ICBMConfig;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.item.BombletItem;
import icbm.evo.item.CargoItem;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** What fits in a cluster missile and how it is thrown out. */
public final class ClusterContents {
    private static final int PER_LAYER = 10;
    private static final int MAX_STACK = 99;

    /** Contents as stacks. */
    public static List<ItemStack> get(ItemStack cluster) {
        return cluster.getOrDefault(ICBMComponents.CLUSTER, ItemContainerContents.EMPTY).nonEmptyStream().toList();
    }

    public static void set(ItemStack cluster, List<ItemStack> items) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack item : items) {
            int left = item.getCount();
            for (ItemStack stack : merged) {
                if (left > 0 && ItemStack.isSameItemSameComponents(stack, item)) {
                    int moved = Math.min(left, MAX_STACK - stack.getCount());
                    stack.grow(moved);
                    left -= moved;
                }
            }
            // A stack of more than 99 can be neither saved nor sent
            for (; left > 0; left -= MAX_STACK) {
                merged.add(item.copyWithCount(Math.min(left, MAX_STACK)));
            }
        }
        cluster.set(ICBMComponents.CLUSTER, ItemContainerContents.fromItems(merged));
    }

    public static boolean isAllowed(ItemStack stack) {
        return !stack.is(ICBMTags.CLUSTER_BANNED);
    }

    /** Space one item takes up. */
    public static int sizeOf(ItemStack stack) {
        if (stack.getItem() instanceof BombletItem) {
            Explosive explosive = ExplosiveItem.of(stack);
            return switch (explosive == null ? icbm.evo.explosive.Tier.ONE : explosive.getTier()) {
                case ONE -> 2;
                case TWO -> 5;
                case THREE -> 10;
                case FOUR -> 20;
            };
        }
        if (stack.getItem() instanceof MissileItem) {
            return stack.getItem() instanceof ExplosiveItem || stack.has(ICBMComponents.CLUSTER) ? 20 : 10;
        }
        return stack.getItem() instanceof CargoItem ? 2 : 1;
    }

    public static int totalSize(List<ItemStack> items) {
        return items.stream().mapToInt(s -> sizeOf(s) * s.getCount()).sum();
    }

    public static boolean fits(List<ItemStack> items) {
        return totalSize(items) <= ICBMConfig.CLUSTER_MAX_SIZE.get();
    }

    /** Throws everything out in rings around the heading, each ring a bit faster than the last. */
    public static void release(ServerLevel level, Vec3 at, Vec3 heading, List<ItemStack> items, @Nullable Entity owner) {
        RandomSource random = level.random;
        Vec3 side = Math.abs(heading.y) > 0.99 ? new Vec3(1, 0, 0) : heading.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(heading).normalize();
        int index = 0;
        for (ItemStack stack : items) {
            if (!isAllowed(stack)) {
                continue;
            }
            for (int i = 0; i < stack.getCount(); i++, index++) {
                int layer = index / PER_LAYER;
                double angle = (index % PER_LAYER * 36 + layer * 22.5) * Mth.DEG_TO_RAD;
                Vec3 out = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                Vec3 motion = out.add(0, 0.9, 0).scale(0.3 + 0.1 * layer)
                    .add(wobble(random), wobble(random), wobble(random));
                Vec3 pos = at.add(out.scale(0.25)).subtract(heading.scale(0.1 * layer));
                level.addFreshEntity(createProjectile(level, pos, motion, stack.copyWithCount(1), owner));
            }
        }
    }

    private static double wobble(RandomSource random) {
        return (random.nextDouble() - random.nextDouble()) * 0.1;
    }

    private static Entity createProjectile(ServerLevel level, Vec3 pos, Vec3 motion, ItemStack stack, @Nullable Entity owner) {
        Entity entity = null;
        if (stack.getItem() instanceof BombletItem bomblet) {
            entity = bomblet.createEntity(level, stack);
        } else if (stack.getItem() instanceof CargoItem cargo) {
            entity = cargo.createEntity(level, stack);
        } else if (stack.getItem() instanceof MissileItem missile) {
            var flying = missile.createMissile(level, stack);
            flying.setFlightLogic(new FlightLogic.Coast(0));
            flying.launch();
            entity = flying;
        } else if (stack.getItem() instanceof ProjectileItem item) {
            entity = item.asProjectile(level, BlockPos.containing(pos).getCenter(), stack, Direction.getNearest(motion));
        }
        if (entity == null) {
            ItemEntity dropped = new ItemEntity(level, pos.x, pos.y, pos.z, stack, motion.x, motion.y, motion.z);
            dropped.setDefaultPickUpDelay();
            return dropped;
        }
        entity.setPos(pos);
        entity.setDeltaMovement(motion);
        if (entity instanceof Projectile projectile) {
            projectile.setOwner(owner);
        }
        if (entity instanceof AbstractArrow arrow) {
            arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        }
        entity.setYRot((float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG));
        entity.setXRot((float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG));
        return entity;
    }

    private ClusterContents() {
    }
}
