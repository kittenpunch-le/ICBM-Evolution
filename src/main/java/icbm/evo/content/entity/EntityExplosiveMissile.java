package icbm.evo.content.entity;

import icbm.evo.reg.ICBMItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Basic explosive missile — the 1.21.1 port of icbm.classic's EntityExplosiveMissile.
 * Behaves as a generic configurable missile; the launching item sets the warhead.
 */
public class EntityExplosiveMissile extends EntityMissileActionable
{
    public EntityExplosiveMissile(EntityType<? extends ThrowableProjectile> type, Level level)
    {
        super(type, level);
    }

    public EntityExplosiveMissile(EntityType<? extends ThrowableProjectile> type, LivingEntity shooter, Level level)
    {
        super(type, shooter, level);
    }

    @Override
    public ItemStack getItem()
    {
        return ICBMItems.EXPLOSIVE_MISSILE.get().getDefaultInstance();
    }
}