package icbm.evo.entity;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.item.HeldContents;
import icbm.evo.missile.HeldActionMode;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Delivers an item and uses it on whatever it hits, the way a player would. */
public class HeldItemMissileEntity extends MissileEntity {
    public HeldItemMissileEntity(EntityType<? extends HeldItemMissileEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public float getMaxHealth() {
        return ICBMConfig.MISSILE_HEALTH[1].get();
    }

    public ItemStack getHeldItem() {
        return HeldContents.get(getStack());
    }

    public void setHeldItem(ItemStack held) {
        ItemStack stack = getStack().copy();
        HeldContents.set(stack, held);
        float health = getHealth();
        setStack(stack);
        restoreHealth(health);
    }

    private HeldActionMode getMode() {
        return getStack().getOrDefault(ICBMComponents.HELD_MODE, HeldActionMode.PRIMARY_FIRST);
    }

    private interface Action {
        void run(FakePlayer player);
    }

    @Override
    protected void onImpactBlock(BlockHitResult hit) {
        if (!Protection.canChange(level(), hit.getBlockPos())) {
            return;
        }
        use(hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal())),
            player -> strikeBlock(player, hit.getBlockPos()),
            player -> useOnBlock(player, hit));
    }

    @Override
    protected void onImpactEntity(EntityHitResult hit) {
        if (hit.getEntity() instanceof LivingEntity target && !Protection.isSheltered(target)) {
            float speed = (float) getDeltaMovement().length();
            use(hit.getLocation(), player -> strikeEntity(player, target, speed), player -> useOnEntity(player, target));
        }
    }

    private void use(Vec3 at, Action primary, Action secondary) {
        ItemStack held = getHeldItem();
        if (!(level() instanceof ServerLevel level) || held.isEmpty() || held.is(ICBMTags.HELD_ITEM_BANNED) || Protection.isClaimed(level, BlockPos.containing(at)) || Protection.isClaimed(level, blockPosition())) {
            return;
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setPos(at.x, at.y, at.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, held.copy());
        try {
            HeldActionMode mode = getMode();
            (mode.startsWithPrimary() ? primary : secondary).run(player);
            if (mode.triesBoth() && !player.getMainHandItem().isEmpty()) {
                (mode.startsWithPrimary() ? secondary : primary).run(player);
            }
        } catch (RuntimeException e) {
            ICBMEvo.LOGGER.error("Item {} failed when used by a missile", held, e);
        } finally {
            setHeldItem(player.getMainHandItem());
            // Buckets and such hand back extra items when the stack was larger than one
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (ItemStack extra : player.getInventory().items) {
                if (!extra.isEmpty()) {
                    spawnAtLocation(extra.copy());
                }
            }
            player.getInventory().clearContent();
        }
    }

    private void strikeBlock(FakePlayer player, BlockPos pos) {
        ItemStack held = player.getMainHandItem();
        BlockState state = level().getBlockState(pos);
        float hardness = state.getDestroySpeed(level(), pos);
        // Only proper tools dig, a cookie does not
        if (state.isAir() || hardness < 0 || !held.isCorrectToolForDrops(state) && held.getDestroySpeed(state) <= 1) {
            return;
        }
        double power = held.getDestroySpeed(state) * getDeltaMovement().length() * ICBMConfig.HELD_ITEM_BLOCK_DAMAGE.get();
        if (hardness <= power) {
            player.gameMode.destroyBlock(pos);
        }
    }

    private void useOnBlock(FakePlayer player, BlockHitResult hit) {
        ItemStack held = player.getMainHandItem();
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        if (!held.onItemUseFirst(context).consumesAction()) {
            held.useOn(context);
        }
    }

    private void strikeEntity(FakePlayer player, LivingEntity target, float speed) {
        ServerLevel level = (ServerLevel) level();
        ItemStack held = player.getMainHandItem();
        double[] damage = {0};
        held.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) {
                damage[0] += modifier.amount();
            }
        });
        if (damage[0] <= 0) {
            return;
        }
        LivingEntity attacker = getOwner() instanceof LivingEntity owner ? owner : player;
        DamageSource source = damageSources().mobProjectile(this, attacker);
        float total = EnchantmentHelper.modifyDamage(level, held, target, source, (float) damage[0] + 1) * speed;
        if (target.hurt(source, total)) {
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, held);
            if (held.hurtEnemy(target, player)) {
                held.postHurtEnemy(target, player);
            }
        }
    }

    private void useOnEntity(ServerPlayer player, LivingEntity target) {
        player.interactOn(target, InteractionHand.MAIN_HAND);
    }

    @Override
    protected float getImpactDamage(Entity target, float speed) {
        return 0;
    }

    @Override
    protected void onImpact(HitResult hit) {
        detonate(hit.getLocation());
    }

    /** Carries nothing that explodes, so it just drops where it is, item and all. */
    @Override
    public void detonate(Vec3 at) {
        if (!level().isClientSide && !isRemoved()) {
            ejectPassengers();
            spawnAtLocation(getStack().copy());
            discard();
        }
    }
}
