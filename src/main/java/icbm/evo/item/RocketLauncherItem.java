package icbm.evo.item;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.ClusterMissileEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.MissileItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Fires the first missile in the player's inventory, straight ahead or in an arc. Sneak to ride it. */
public class RocketLauncherItem extends Item {
    private static final int COOLDOWN = 20;
    private static final double AIM_RANGE = 500;
    private static final double MIN_ARC_RANGE = 20;
    private static final double CLUSTER_HEIGHT = 20;
    private static final double LEASH_RANGE = 7;

    private final boolean ballistic;

    public RocketLauncherItem(boolean ballistic, Properties properties) {
        super(properties.stacksTo(1));
        this.ballistic = ballistic;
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

    private static ItemStack findMissile(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (MissileItem.isMissile(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        if (level.isClientSide || !(shooter instanceof Player player)) {
            return;
        }
        ItemStack ammo = findMissile(player);
        if (!(ammo.getItem() instanceof MissileItem item)) {
            player.displayClientMessage(Component.translatable("info.icbm_evo.launcher.error.missile.none"), true);
            return;
        }
        MissileEntity missile = item.createMissile(level, ammo);
        missile.aimFrom(player, ICBMConfig.MISSILE_DIRECT_SPEED.get());
        BlockHitResult hit = LaserDetonatorItem.trace(player, AIM_RANGE);
        Vec3 target = hit == null ? null : hit.getLocation();
        if (ballistic) {
            if (target == null) {
                player.displayClientMessage(Component.translatable("item.icbm_evo.rocket_launcher.error.targeting"), true);
                return;
            }
            if (target.distanceTo(player.position()) < MIN_ARC_RANGE) {
                player.displayClientMessage(Component.translatable("item.icbm_evo.rocket_launcher.error.distance.min", MIN_ARC_RANGE), true);
                return;
            }
            if (missile instanceof ClusterMissileEntity) {
                target = target.add(0, CLUSTER_HEIGHT, 0);
            }
            missile.setFlightLogic(new FlightLogic.Move(player.getLookAngle(), 3, 0.2).then(new FlightLogic.Arc()));
        } else {
            missile.setFlightLogic(new FlightLogic.Coast(ICBMConfig.MISSILE_HANDHELD_FUEL.get()));
        }
        missile.setTarget(target);
        missile.launch();
        if (!level.addFreshEntity(missile)) {
            player.displayClientMessage(Component.translatable("item.icbm_evo.rocket_launcher.error.spawning"), true);
            return;
        }
        if (player.isShiftKeyDown()) {
            player.setShiftKeyDown(false);
            player.startRiding(missile, true);
        } else if (player.getOffhandItem().is(Items.LEAD)) {
            level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LEASH_RANGE), m -> m.getLeashHolder() == player)
                .stream().findFirst().ifPresent(mob -> mob.startRiding(missile, true));
        }
        ammo.consume(1, player);
        player.getCooldowns().addCooldown(this, COOLDOWN);
    }
}
