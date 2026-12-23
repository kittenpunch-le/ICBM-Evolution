package icbm.evo.content.block;

import org.jetbrains.annotations.Nullable;

import icbm.evo.blast.WarheadType;
import icbm.evo.content.entity.EntityMissileActionable;
import icbm.evo.content.item.MissileItem;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;

/**
 * Block entity for the missile launcher base — the 1.21.1 port of icbm.classic's
 * TileLauncherBase, simplified to a single self-contained launcher (no multiblock
 * network). Holds one loaded missile and a target; fires on a redstone edge or a
 * sneak right-click, spawning the Phase-2 missile entity aimed at the target.
 */
public class TileLauncherBase extends BlockEntity
{
    private ItemStack missile = ItemStack.EMPTY;
    @Nullable
    private BlockPos target;
    private int cooldown;
    private boolean wasPowered;

    public TileLauncherBase(BlockPos pos, BlockState state)
    {
        super(ICBMBlockEntities.LAUNCHER_BASE.get(), pos, state);
    }

    /** Server ticker: decrements cooldown and fires on a rising redstone edge. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileLauncherBase be)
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
        if (powered && !be.wasPowered)
        {
            be.fire(null);
        }
        be.wasPowered = powered;
    }

    public boolean isEmpty()
    {
        return missile.isEmpty();
    }

    public ItemStack getMissile()
    {
        return missile;
    }

    @Nullable
    public BlockPos getTarget()
    {
        return target;
    }

    public void setTarget(@Nullable BlockPos target)
    {
        this.target = target;
        setChanged();
    }

    /** Loads a missile item (only {@link MissileItem} accepted). Returns false if occupied or wrong item. */
    public boolean loadMissile(ItemStack stack)
    {
        if (!(stack.getItem() instanceof MissileItem) || !missile.isEmpty())
        {
            return false;
        }
        this.missile = stack.copyWithCount(1);
        setChanged();
        return true;
    }

    /**
     * Fires the loaded missile at the stored target. Consumes the missile and applies a
     * short cooldown. Returns true if a missile was launched.
     */
    public boolean fire(@Nullable Player player)
    {
        if (!(level instanceof ServerLevel serverLevel) || missile.isEmpty() || target == null || cooldown > 0)
        {
            return false;
        }

        EntityMissileActionable m = createMissile(serverLevel, missile);
        if (m == null)
        {
            return false;
        }

        double mx = worldPosition.getX() + 0.5;
        double my = worldPosition.getY() + 1.2;
        double mz = worldPosition.getZ() + 0.5;
        m.setPos(mx, my, mz);

        double speed = missile.getItem() instanceof MissileItem mi ? mi.getSpeed() : 1.2;
        m.shoot(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, (float) speed, 0.0F);
        if (player != null)
        {
            m.setOwner(player);
        }
        serverLevel.addFreshEntity(m);

        serverLevel.playSound(null, mx, my, mz, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 2.0F, 0.6F);
        this.missile = ItemStack.EMPTY;
        this.cooldown = 40;
        setChanged();
        return true;
    }

    /** Builds a configured missile entity from the loaded stack (falls back to a condensed explosive missile). */
    @Nullable
    private static EntityMissileActionable createMissile(ServerLevel level, ItemStack stack)
    {
        Item item = stack.getItem();
        if (item instanceof MissileItem mi)
        {
            EntityType<? extends EntityMissileActionable> type = mi.getMissileType();
            EntityMissileActionable m = type != null ? type.create(level) : null;
            if (m != null)
            {
                m.setWarhead(mi.getWarhead());
                m.setBlastSize(mi.getBlastSize());
                m.setFlightMode(mi.getFlightMode());
                m.setFuel(mi.getFuel());
                m.setSpeed(mi.getSpeed());
            }
            return m;
        }

        EntityMissileActionable m = ICBMEntities.MISSILE_EXPLOSIVE.get().create(level);
        if (m != null)
        {
            m.setWarhead(WarheadType.CONDENSED);
            m.setBlastSize(1.0F);
            m.setFlightMode(EntityMissileActionable.FlightMode.DIRECT);
            m.setFuel(100);
            m.setSpeed(1.2);
        }
        return m;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (!missile.isEmpty())
        {
            tag.put("Missile", missile.save(registries));
        }
        if (target != null)
        {
            tag.putInt("TargetX", target.getX());
            tag.putInt("TargetY", target.getY());
            tag.putInt("TargetZ", target.getZ());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        if (tag.contains("Missile"))
        {
            this.missile = ItemStack.parseOptional(registries, tag.getCompound("Missile"));
        }
        if (tag.contains("TargetX") && tag.contains("TargetY") && tag.contains("TargetZ"))
        {
            this.target = new BlockPos(tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ"));
        }
    }
}