package icbm.evo.item;

import icbm.evo.entity.GrenadeEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

import java.util.List;

/** Hold longer to throw further. */
public class GrenadeItem extends Item implements ExplosiveItem {
    private static final int FULL_THROW_TICKS = 60;
    private static final DispenseItemBehavior DISPENSE = new DefaultDispenseItemBehavior() {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            GrenadeEntity grenade = new GrenadeEntity(ICBMEntities.GRENADE.get(), source.level());
            grenade.setStack(stack);
            grenade.setPos(source.center().add(facing.getStepX() * 0.7, facing.getStepY() * 0.7, facing.getStepZ() * 0.7));
            grenade.shoot(facing.getStepX(), facing.getStepY() + 0.1, facing.getStepZ(), 0.5F, 1);
            source.level().addFreshEntity(grenade);
            stack.shrink(1);
            return stack;
        }
    };

    private final Explosive explosive;

    public GrenadeItem(Explosive explosive, Properties properties) {
        super(properties.stacksTo(16));
        this.explosive = explosive;
        DispenserBlock.registerBehavior(this, DISPENSE);
    }

    @Override
    public Explosive getExplosive() {
        return explosive;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity thrower, int timeLeft) {
        if (level.isClientSide) {
            return;
        }
        int held = Math.min(FULL_THROW_TICKS, getUseDuration(stack, thrower) - timeLeft);
        level.addFreshEntity(GrenadeEntity.throwFrom(thrower, stack, held / (float) FULL_THROW_TICKS));
        level.playSound(null, thrower.getX(), thrower.getY(), thrower.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 0.5F, 0.4F / (level.random.nextFloat() * 0.4F + 0.8F));
        stack.consume(1, thrower);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ExplosiveTooltip.add(explosive, stack, lines);
    }
}
