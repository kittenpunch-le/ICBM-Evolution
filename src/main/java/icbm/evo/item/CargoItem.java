package icbm.evo.item;

import icbm.evo.entity.CargoEntity;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** A parachute or balloon that lowers an item, block or mob. */
public class CargoItem extends Item {
    public enum Kind {PARACHUTE, BALLOON}

    private static final float THROW_SPEED = 0.5F;

    private final Kind kind;

    public CargoItem(Kind kind, Properties properties) {
        super(properties.stacksTo(16));
        this.kind = kind;
    }

    public ItemStack filledWith(ItemStack held) {
        ItemStack stack = new ItemStack(this);
        HeldContents.set(stack, held);
        return stack;
    }

    /** The cargo goes along with it once the entity is added to the level. */
    public CargoEntity createEntity(Level level, ItemStack stack) {
        CargoEntity entity = kind == Kind.PARACHUTE
            ? new icbm.evo.entity.ParachuteEntity(ICBMEntities.PARACHUTE.get(), level)
            : new icbm.evo.entity.BalloonEntity(ICBMEntities.BALLOON.get(), level);
        entity.setStack(stack);
        return entity;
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
        CargoEntity entity = createEntity(level, stack);
        entity.setOwner(thrower);
        entity.setPos(thrower.getEyePosition());
        entity.setDeltaMovement(thrower.getLookAngle().scale(THROW_SPEED));
        if (thrower instanceof Player player && player.isCreative()) {
            entity.setDropsItem(false);
        }
        level.addFreshEntity(entity);
        stack.consume(1, thrower);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemStack held = HeldContents.get(stack);
        if (held.isEmpty()) {
            lines.add(Component.translatable("projectile.icbm_evo.holder.empty"));
            return;
        }
        String type = held.getItem() instanceof SpawnEggItem ? "entity" : held.getItem() instanceof BlockItem ? "block" : "item";
        lines.add(Component.translatable(getDescriptionId() + ".info." + type).withStyle(ChatFormatting.GRAY));
        HeldContents.addTooltip(held, ICBMTags.CARGO_BANNED, context, lines, flag);
    }
}
