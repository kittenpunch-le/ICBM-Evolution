package icbm.evo.content.item;

import icbm.evo.blast.WarheadType;
import icbm.evo.content.entity.EntityGrenade;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Throws a grenade — the 1.21.1 port of icbm.classic's ItemGrenade.
 * The grenade arcs under gravity and detonates its warhead when the fuse runs out.
 */
public class GrenadeItem extends Item
{
    private final WarheadType warhead;
    private final float blastSize;
    private final int fuse;

    public GrenadeItem(WarheadType warhead, float blastSize, int fuse, Properties properties)
    {
        super(properties);
        this.warhead = warhead;
        this.blastSize = blastSize;
        this.fuse = fuse;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));

        if (!level.isClientSide())
        {
            EntityGrenade grenade = ICBMEntities.GRENADE.get().create(level);
            if (grenade != null)
            {
                grenade.setWarhead(warhead);
                grenade.setBlastSize(blastSize);
                grenade.setFuse(fuse);
                grenade.setOwner(player);
                grenade.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                grenade.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 0.7F, 1.0F);
                level.addFreshEntity(grenade);
            }
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}