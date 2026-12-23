package icbm.evo.item;

import icbm.evo.entity.BombCartEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import javax.annotation.Nullable;
import java.util.List;

public class BombCartItem extends Item implements ExplosiveItem {
    private static final DispenseItemBehavior DISPENSE = new DefaultDispenseItemBehavior() {
        private final DefaultDispenseItemBehavior drop = new DefaultDispenseItemBehavior();

        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            ServerLevel level = source.level();
            BlockPos pos = source.pos().relative(facing);
            double height;
            if (level.getBlockState(pos).is(BlockTags.RAILS)) {
                height = isSlope(level, pos) ? 0.6 : 0.1;
            } else if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(BlockTags.RAILS)) {
                height = facing != Direction.DOWN && isSlope(level, pos.below()) ? -0.4 : -0.9;
            } else {
                return drop.dispense(source, stack);
            }
            spawn(level, source.center().x + facing.getStepX() * 1.125, pos.getY() + height,
                source.center().z + facing.getStepZ() * 1.125, stack, null);
            stack.shrink(1);
            return stack;
        }
    };

    private final Explosive explosive;

    public BombCartItem(Explosive explosive, Properties properties) {
        super(properties.stacksTo(3));
        this.explosive = explosive;
        DispenserBlock.registerBehavior(this, DISPENSE);
    }

    @Override
    public Explosive getExplosive() {
        return explosive;
    }

    private static boolean isSlope(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BaseRailBlock rail && rail.getRailDirection(state, level, pos, null).isAscending();
    }

    private static void spawn(ServerLevel level, double x, double y, double z, ItemStack stack, @Nullable Player player) {
        BombCartEntity cart = new BombCartEntity(ICBMEntities.BOMB_CART.get(), level);
        cart.setPos(x, y, z);
        cart.xo = x;
        cart.yo = y;
        cart.zo = z;
        cart.setStack(stack);
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            cart.setCustomName(stack.getHoverName());
        }
        level.addFreshEntity(cart);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, cart.blockPosition());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).is(BlockTags.RAILS)) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        if (level instanceof ServerLevel server) {
            spawn(server, pos.getX() + 0.5, pos.getY() + 0.0625 + (isSlope(level, pos) ? 0.5 : 0), pos.getZ() + 0.5, stack, context.getPlayer());
        }
        stack.shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ExplosiveTooltip.add(explosive, stack, lines);
    }
}
