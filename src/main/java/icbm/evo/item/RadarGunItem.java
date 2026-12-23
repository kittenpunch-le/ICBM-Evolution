package icbm.evo.item;

import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.explosive.Explosive;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.util.GpsData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Remembers a position. Use it on a launcher to hand the position over. */
public class RadarGunItem extends Item {
    public static final int RANGE = 200;

    public RadarGunItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /**
     * Hands a position stored on the stack to a machine.
     * Returns false if the stack is not something that can hold a position.
     */
    public static boolean transfer(ItemStack stack, Player player, Consumer<GpsData> target) {
        if (!(stack.getItem() instanceof RadarGunItem)) {
            return false;
        }
        GpsData gps = stack.get(ICBMComponents.GPS);
        if (gps == null) {
            player.displayClientMessage(Component.translatable("info.icbm_evo.gps.set.empty"), true);
        } else {
            target.accept(gps);
            player.displayClientMessage(Component.translatable("info.icbm_evo.gps.set", gps.describe()), true);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (player.isSecondaryUseActive()) {
                clear(stack, player);
            } else {
                BlockHitResult hit = LaserDetonatorItem.trace(player, RANGE);
                if (hit == null) {
                    player.displayClientMessage(Component.translatable("item.icbm_evo.laser_detonator.laser.missed", RANGE), true);
                } else {
                    store(stack, level, hit.getLocation(), player);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!context.getLevel().isClientSide) {
            if (player.isSecondaryUseActive()) {
                clear(context.getItemInHand(), player);
            } else {
                store(context.getItemInHand(), context.getLevel(), context.getClickLocation(), player);
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** Sets the destination of an ender explosive that is part of an entity. Returns true if there was something to set. */
    public static boolean transferTo(ItemStack target, Player player, InteractionHand hand, Consumer<ItemStack> changed) {
        ItemStack gun = player.getItemInHand(hand);
        if (!(gun.getItem() instanceof RadarGunItem) || ExplosiveItem.of(target) != Explosive.ENDER) {
            return false;
        }
        if (!player.level().isClientSide) {
            transfer(gun, player, gps -> {
                ItemStack copy = target.copy();
                copy.set(ICBMComponents.GPS, gps);
                changed.accept(copy);
            });
        }
        return true;
    }

    private static void store(ItemStack stack, Level level, Vec3 pos, Player player) {
        stack.set(ICBMComponents.GPS, GpsData.of(level, pos));
        player.displayClientMessage(Component.translatable("info.icbm_evo.gps.saved"), true);
    }

    private static void clear(ItemStack stack, Player player) {
        stack.remove(ICBMComponents.GPS);
        player.displayClientMessage(Component.translatable("info.icbm_evo.gps.cleared"), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GpsData gps = stack.get(ICBMComponents.GPS);
        lines.add((gps == null ? Component.translatable("info.icbm_evo.gps.empty") : gps.describe().copy()).withStyle(ChatFormatting.GRAY));
    }
}
