package icbm.evo.content.item;

import java.util.function.Supplier;

import icbm.evo.blast.WarheadType;
import icbm.evo.content.entity.EntityMissileActionable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Launches a configurable missile — the 1.21.1 port of icbm.classic's ItemMissile.
 * Right-clicking spawns the missile entity aimed along the player's look vector; the
 * warhead, blast size, flight mode and fuel are fixed per item instance.
 */
public class MissileItem extends Item
{
    private final WarheadType warhead;
    private final Supplier<EntityType<? extends EntityMissileActionable>> missileType;
    private final float blastSize;
    private final EntityMissileActionable.FlightMode flightMode;
    private final int fuel;
    private final double speed;

    public MissileItem(WarheadType warhead, Supplier<EntityType<? extends EntityMissileActionable>> missileType,
                       float blastSize, EntityMissileActionable.FlightMode flightMode, int fuel, double speed,
                       Properties properties)
    {
        super(properties);
        this.warhead = warhead;
        this.missileType = missileType;
        this.blastSize = blastSize;
        this.flightMode = flightMode;
        this.fuel = fuel;
        this.speed = speed;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 1.0F,
                0.8F / (level.getRandom().nextFloat() * 0.4F + 0.8F));

        if (!level.isClientSide())
        {
            EntityType<? extends EntityMissileActionable> type = missileType.get();
            EntityMissileActionable missile = type != null ? type.create(level) : null;
            if (missile != null)
            {
                missile.setWarhead(warhead);
                missile.setBlastSize(blastSize);
                missile.setFlightMode(flightMode);
                missile.setFuel(fuel);
                missile.setSpeed(speed);
                missile.setOwner(player);
                missile.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                missile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, (float) speed, 0.0F);
                level.addFreshEntity(missile);
            }
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    // ---- config accessors (used by the launcher block to re-fire the loaded missile) ----

    public WarheadType getWarhead()
    {
        return warhead;
    }

    public EntityType<? extends EntityMissileActionable> getMissileType()
    {
        return missileType.get();
    }

    public float getBlastSize()
    {
        return blastSize;
    }

    public EntityMissileActionable.FlightMode getFlightMode()
    {
        return flightMode;
    }

    public int getFuel()
    {
        return fuel;
    }

    public double getSpeed()
    {
        return speed;
    }
}