package icbm.evo.entity;

import net.minecraft.world.Containers;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.neoforged.neoforge.capabilities.Capabilities;
import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/** A block torn loose by a blast. Turns back into a block, or its item, when it lands. */
public class FlyingBlockEntity extends ICBMProjectile implements IEntityWithComplexSpawn {
    private static final int LAUNCH_GRACE_TICKS = 5;

    private BlockState state = Blocks.STONE.defaultBlockState();
    @Nullable
    private CompoundTag blockEntityData;
    private float gravity = DEFAULT_GRAVITY;
    private float yawSpin, pitchSpin;

    public FlyingBlockEntity(EntityType<? extends FlyingBlockEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        inGroundLifetime = 20;
    }

    public static boolean canLaunch(Level level, BlockPos pos, BlockState state) {
        return ICBMConfig.FLYING_BLOCKS.get() && !state.isAir() && !state.liquid() && !state.is(BlockTags.FIRE)
            && !state.is(ICBMTags.NEVER_FLYING) && state.getDestroySpeed(level, pos) >= 0;
    }

    /** Replaces the block with a flying one. Returns null, and leaves the world alone, if that block may not fly. */
    @Nullable
    public static FlyingBlockEntity launch(ServerLevel level, BlockPos pos, @Nullable Consumer<FlyingBlockEntity> setup) {
        BlockState state = level.getBlockState(pos);
        if (!canLaunch(level, pos, state) || !Protection.canChange(level, pos)) {
            return null;
        }
        FlyingBlockEntity entity = new FlyingBlockEntity(ICBMEntities.FLYING_BLOCK.get(), level);
        entity.state = state;
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile != null && !(tile instanceof Clearable) && hasItems(level, pos, state, tile)) {
            // It cannot be emptied, so its contents would both fly off and spill
            return null;
        }
        if (tile != null) {
            if (tile instanceof RandomizableContainer loot) {
                // Otherwise the loot would be rolled here and again after landing
                loot.unpackLootTable(null);
            }
            entity.blockEntityData = tile.saveWithFullMetadata(level.registryAccess());
            // The contents travel with the entity, so nothing may spill here
            Clearable.tryClear(tile);
        }
        entity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (setup != null) {
            setup.accept(entity);
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        level.addFreshEntity(entity);
        return entity;
    }

    private static boolean hasItems(ServerLevel level, BlockPos pos, BlockState state, BlockEntity tile) {
        for (Direction side : Direction.values()) {
            if (level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, tile, side) != null) {
                return true;
            }
        }
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, tile, null) != null;
    }

    /** A loose block that did not come out of the world. */
    public static FlyingBlockEntity of(Level level, BlockState state) {
        FlyingBlockEntity entity = new FlyingBlockEntity(ICBMEntities.FLYING_BLOCK.get(), level);
        entity.state = state;
        return entity;
    }

    public BlockState getBlockState() {
        return state;
    }

    public void setBlockGravity(float gravity) {
        this.gravity = gravity;
    }

    public void setSpin(float yaw, float pitch) {
        this.yawSpin = yaw;
        this.pitchSpin = pitch;
    }

    public void setAirLifetime(int ticks) {
        this.inAirLifetime = ticks;
    }

    @Override
    protected double getDefaultGravity() {
        return gravity;
    }

    @Override
    public void tick() {
        if (isPassenger()) {
            baseTick();
            return;
        }
        super.tick();
        if (yawSpin > 0) {
            setYRot(getYRot() + yawSpin);
            yawSpin -= 2;
        }
        if (pitchSpin > 0) {
            setXRot(getXRot() + pitchSpin);
            pitchSpin -= 2;
        }
    }

    @Override
    protected boolean shouldAlignWithMotion() {
        return false;
    }

    /** A block sits in its own cell when it takes off, which is not a landing. */
    @Override
    protected void checkInGround() {
        if (ticksInAir >= LAUNCH_GRACE_TICKS) {
            super.checkInGround();
        }
    }

    @Override
    protected boolean ignoresImpact(HitResult hit) {
        return noPhysics || ticksInAir < LAUNCH_GRACE_TICKS;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof FlyingBlockEntity) && !(entity instanceof RedmatterEntity) && super.canHitEntity(entity);
    }

    @Override
    protected boolean shouldExpire() {
        return super.shouldExpire() || getY() > level().getMaxBuildHeight() + 80;
    }

    @Override
    protected void expire() {
        land(new BlockHitResult(position(), Direction.UP, blockPosition().below(), false));
    }

    @Override
    protected void onImpactEntity(EntityHitResult hit) {
        dropAsItem();
    }

    @Override
    protected void onImpactBlock(BlockHitResult hit) {
        land(hit);
    }

    private void land(BlockHitResult hit) {
        discard();
        if (level() instanceof ServerLevel level && !tryPlace(level, hit)) {
            dropAsItem();
        }
    }

    private boolean tryPlace(ServerLevel level, BlockHitResult hit) {
        BlockPos at = level.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        if (!level.isInWorldBounds(at) || !level.getBlockState(at).canBeReplaced() || !mayInteract(level, at) || !Protection.canChange(level, at)) {
            return false;
        }
        ItemStack stack = new ItemStack(state.getBlock());
        // Blocks without data are placed through their item, so torches, beds and such follow their own rules
        if (blockEntityData == null && stack.getItem() instanceof BlockItem item) {
            FakePlayer player = FakePlayerFactory.getMinecraft(level);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            boolean placed = item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return placed;
        }
        if (!state.canSurvive(level, at) || !level.setBlock(at, state, Block.UPDATE_ALL)) {
            return false;
        }
        if (blockEntityData != null) {
            BlockEntity tile = level.getBlockEntity(at);
            if (tile != null) {
                tile.loadWithComponents(blockEntityData, level.registryAccess());
                tile.setChanged();
            }
        }
        SoundType sound = state.getSoundType(level, at, this);
        level.playSound(null, at, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
        return true;
    }

    private void dropAsItem() {
        if (level() instanceof ServerLevel level && level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            BlockEntity tile = blockEntityData == null ? null : BlockEntity.loadStatic(blockPosition(), state, blockEntityData, level.registryAccess());
            if (tile instanceof Container container) {
                // First, because shulker boxes and such would drop with the same items inside
                Containers.dropContents(level, blockPosition(), container);
                container.clearContent();
            }
            Block.getDrops(state, level, blockPosition(), tile).forEach(this::spawnAtLocation);
        }
    }

    @Override
    protected DamageSource getImpactDamageSource(Entity target) {
        return level().damageSources().fallingBlock(this);
    }

    @Override
    protected float getImpactDamage(Entity target, float speed) {
        return Mth.ceil(speed * ICBMConfig.FLYING_BLOCK_DAMAGE.get());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(Block.getId(state));
        buffer.writeFloat(yawSpin);
        buffer.writeFloat(pitchSpin);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        state = Block.stateById(buffer.readVarInt());
        yawSpin = buffer.readFloat();
        pitchSpin = buffer.readFloat();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("block", NbtUtils.writeBlockState(state));
        tag.putFloat("gravity", gravity);
        tag.putInt("air_lifetime", inAirLifetime);
        tag.putBoolean("no_physics", noPhysics);
        if (blockEntityData != null) {
            tag.put("block_entity", blockEntityData);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        state = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("block"));
        gravity = tag.contains("gravity") ? tag.getFloat("gravity") : DEFAULT_GRAVITY;
        inAirLifetime = tag.contains("air_lifetime") ? tag.getInt("air_lifetime") : inAirLifetime;
        noPhysics = tag.getBoolean("no_physics");
        blockEntityData = tag.contains("block_entity") ? tag.getCompound("block_entity") : null;
    }
}
