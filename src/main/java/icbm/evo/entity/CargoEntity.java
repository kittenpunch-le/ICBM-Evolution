package icbm.evo.entity;

import icbm.evo.ICBMEvo;
import icbm.evo.item.HeldContents;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Something that lowers a passenger to the ground. */
public abstract class CargoEntity extends ICBMProjectile {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(CargoEntity.class, EntityDataSerializers.ITEM_STACK);

    private boolean deployed;
    private boolean dropsItem = true;

    protected CargoEntity(EntityType<? extends CargoEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STACK, ItemStack.EMPTY);
    }

    public void setStack(ItemStack stack) {
        entityData.set(STACK, stack.copyWithCount(1));
    }

    public ItemStack getStack() {
        return entityData.get(STACK);
    }

    public void setDropsItem(boolean dropsItem) {
        this.dropsItem = dropsItem;
    }

    protected boolean dropsItem() {
        return dropsItem;
    }

    @Override
    public void tick() {
        if (!deployed && level() instanceof ServerLevel level) {
            deployed = true;
            deploy(level);
        }
        super.tick();
    }

    private void deploy(ServerLevel level) {
        ItemStack held = HeldContents.get(getStack());
        if (held.isEmpty() || held.is(ICBMTags.CARGO_BANNED)) {
            return;
        }
        Entity cargo = createCargo(level, held);
        // It is on its way down now, only the empty holder can be picked up again
        ItemStack empty = getStack().copy();
        HeldContents.set(empty, ItemStack.EMPTY);
        setStack(empty);
        cargo.setPos(position());
        if (!level.addFreshEntity(cargo) || !cargo.startRiding(this, true)) {
            ICBMEvo.LOGGER.warn("Could not attach {} to {}", held, this);
        }
    }

    private Entity createCargo(ServerLevel level, ItemStack held) {
        if (held.getItem() instanceof SpawnEggItem egg) {
            Entity mob = egg.getType(held).create(level, EntityType.createDefaultStackConfig(level, held, null), blockPosition(), MobSpawnType.SPAWN_EGG, false, false);
            if (mob != null) {
                return mob;
            }
        } else if (held.getItem() instanceof BlockItem item && held.getComponentsPatch().isEmpty()) {
            FakePlayer player = FakePlayerFactory.getMinecraft(level);
            BlockState state = item.getBlock().getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, held.copy(),
                new BlockHitResult(position(), net.minecraft.core.Direction.UP, BlockPos.containing(position()), false)));
            if (state != null) {
                return FlyingBlockEntity.of(level, state);
            }
        }
        ItemEntity item = new ItemEntity(level, getX(), getY(), getZ(), held.copy());
        item.setDefaultPickUpDelay();
        return item;
    }

    protected void release() {
        ejectPassengers();
        discard();
    }

    @Override
    protected void expire() {
        release();
    }

    @Override
    protected boolean shouldExpire() {
        return super.shouldExpire() || deployed && !isVehicle() && tickCount > 5;
    }

    @Override
    protected void onImpact(HitResult hit) {
        release();
    }

    @Override
    protected boolean ignoresImpact(HitResult hit) {
        return hit instanceof EntityHitResult;
    }

    @Override
    protected float getImpactDamage(Entity target, float speed) {
        return 0;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        // Everything hangs just below the holder
        return new Vec3(0, entity instanceof LivingEntity ? -dimensions.height() : -dimensions.height() - 0.4, 0);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("stack", getStack().saveOptional(registryAccess()));
        tag.putBoolean("deployed", deployed);
        tag.putBoolean("drops_item", dropsItem);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStack(ItemStack.parseOptional(registryAccess(), tag.getCompound("stack")));
        deployed = tag.getBoolean("deployed");
        dropsItem = !tag.contains("drops_item") || tag.getBoolean("drops_item");
    }
}
