package icbm.evo.content.item;

import java.util.List;

import icbm.evo.content.entity.EntityMissileActionable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Detonates in-flight missiles — the 1.21.1 port of icbm.classic's laser / remote detonators.
 * Right-clicking detonates the nearest missile within range (or every missile in range when
 * {@code all} is set, as for the remote detonator). The device is reusable and not consumed.
 */
public class DetonatorItem extends Item
{
    private final double range;
    private final boolean all;

    public DetonatorItem(double range, boolean all, Properties properties)
    {
        super(properties);
        this.range = range;
        this.all = all;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide())
        {
            AABB area = new AABB(
                    player.getX() - range, player.getY() - range, player.getZ() - range,
                    player.getX() + range, player.getY() + range, player.getZ() + range);
            List<EntityMissileActionable> missiles = level.getEntitiesOfClass(
                    EntityMissileActionable.class, area, EntityMissileActionable::isAlive);

            boolean fired = false;
            if (all)
            {
                for (EntityMissileActionable missile : missiles)
                {
                    missile.detonate();
                    fired = true;
                }
            }
            else
            {
                EntityMissileActionable nearest = null;
                double best = Double.MAX_VALUE;
                for (EntityMissileActionable missile : missiles)
                {
                    double d = missile.distanceToSqr(player);
                    if (d < best)
                    {
                        best = d;
                        nearest = missile;
                    }
                }
                if (nearest != null)
                {
                    nearest.detonate();
                    fired = true;
                }
            }

            if (fired)
            {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.5F, 1.3F);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}