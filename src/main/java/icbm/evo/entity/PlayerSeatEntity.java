package icbm.evo.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Seat on a missile that is still waiting in its launcher. Belongs to the launcher and vanishes with it. */
public class PlayerSeatEntity extends Entity {
    /** Implemented by launchers that hold a seat. */
    public interface Host {
        boolean ownsSeat(PlayerSeatEntity seat);
    }

    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(PlayerSeatEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Direction> SIDE = SynchedEntityData.defineId(PlayerSeatEntity.class, EntityDataSerializers.DIRECTION);
    private static final double THICKNESS = 0.5;
    private static final double LENGTH = 2.5;

    @Nullable
    private BlockPos host;

    public PlayerSeatEntity(EntityType<? extends PlayerSeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        blocksBuilding = false;
    }

    /** Ties the seat to its launcher. The facing is the way the missile points, the side is where on it the rider sits. */
    public void setHost(BlockPos host, Direction facing, Direction side) {
        this.host = host;
        entityData.set(SIDE, side);
        entityData.set(FACING, facing);
        setBoundingBox(makeBoundingBox());
    }

    public Direction getFacing() {
        return entityData.get(FACING);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FACING.equals(key)) {
            setBoundingBox(makeBoundingBox());
        }
    }

    /** Reaches along the missile, so it can be clicked anywhere. */
    @Override
    protected AABB makeBoundingBox() {
        // The super constructor asks for the box before there is any data
        Direction facing = entityData == null ? Direction.UP : getFacing();
        double half = THICKNESS / 2;
        AABB box = new AABB(getX() - half, getY() - (facing.getAxis().isVertical() ? 0 : half), getZ() - half,
            getX() + half, getY() + (facing.getAxis().isVertical() ? 0 : half), getZ() + half);
        return box.expandTowards(Vec3.atLowerCornerOf(facing.getNormal()).scale(LENGTH));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % 5 == 0) {
            BlockEntity tile = host == null ? null : level().getBlockEntity(host);
            if (!(tile instanceof Host seatHost) || !seatHost.ownsSeat(this)) {
                ejectPassengers();
                discard();
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || isVehicle()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.isCreative() && stack.is(Items.MINECART)) {
            // Gives mobs something to sit in for the trip
            if (level() instanceof ServerLevel level) {
                AbstractMinecart cart = AbstractMinecart.createMinecart(level, getX(), getY(), getZ(), AbstractMinecart.Type.RIDEABLE, stack, player);
                level.addFreshEntity(cart);
                cart.startRiding(this, true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide && !player.startRiding(this)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions dimensions, float scale) {
        Direction facing = getFacing();
        Vec3 seat = Vec3.atLowerCornerOf(entityData.get(SIDE).getNormal()).scale(0.2).add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.5));
        if (facing == Direction.DOWN) {
            return seat.add(0, -0.5, 0);
        }
        return facing == Direction.UP ? seat : seat.add(facing.getStepX() * 0.25, -0.6, facing.getStepZ() * 0.25);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return position().add(0, 1, 0);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    /** The launcher makes a new one when it loads. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FACING, Direction.UP);
        builder.define(SIDE, Direction.NORTH);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
