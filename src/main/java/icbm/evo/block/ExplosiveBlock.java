package icbm.evo.block;

import com.mojang.serialization.MapCodec;
import icbm.evo.entity.PrimedExplosiveEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.item.RadarGunItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;

/** Lights like TNT. Faces away from the block it was placed on. */
public class ExplosiveBlock extends DirectionalBlock implements EntityBlock {
    private final Explosive explosive;

    public ExplosiveBlock(Explosive explosive, Properties properties) {
        super(properties);
        this.explosive = explosive;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return simpleCodec(p -> new ExplosiveBlock(explosive, p));
    }

    public Explosive getExplosive() {
        return explosive;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** Only ender explosives have something to remember. */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return explosive == Explosive.ENDER ? new EnderExplosiveBlockEntity(pos, state) : null;
    }

    // ---- lighting it

    /** Lights the fuse and removes the block. */
    public void ignite(Level level, BlockPos pos, @Nullable Entity cause) {
        if (level.isClientSide || !level.getBlockState(pos).is(this)) {
            return;
        }
        ItemStack stack = getStack(level, pos);
        Direction facing = level.getBlockState(pos).getValue(FACING);
        level.removeBlock(pos, false);
        prime((ServerLevel) level, pos, stack, facing, explosive.getFuse().block(), cause);
    }

    private void prime(ServerLevel level, BlockPos pos, ItemStack stack, Direction facing, int fuse, @Nullable Entity cause) {
        if (fuse <= 0 && explosive.getFuse().block() <= 0 && explosive != Explosive.CONDENSED) {
            // No fuse at all, so there is no time to fall or turn
            ExplosiveItem.detonate(stack, BlastContext.at(level, pos.getCenter()).from(null, cause).facing(facing.getOpposite()));
            return;
        }
        PrimedExplosiveEntity primed = new PrimedExplosiveEntity(level, pos.getBottomCenter(), stack, facing, fuse, cause);
        level.addFreshEntity(primed);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
        level.gameEvent(cause, GameEvent.PRIME_FUSE, pos);
    }

    private ItemStack getStack(LevelReader level, BlockPos pos) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof EnderExplosiveBlockEntity tile) {
            stack.applyComponents(tile.collectComponents());
        }
        return stack;
    }

    private static boolean isNextToFire(Level level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState state = level.getBlockState(pos.relative(side));
            if (state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!oldState.is(this)) {
            // The block entity gets its data after this, so wait a tick
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (level.hasNeighborSignal(pos) || isNextToFire(level, pos)) {
            ignite(level, pos, null);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (level.hasNeighborSignal(pos)) {
            ignite(level, pos, null);
        }
    }

    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
        ignite(level, pos, igniter);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
            ignite(level, pos, player);
            if (stack.is(Items.FLINT_AND_STEEL)) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            } else {
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof RadarGunItem && level.getBlockEntity(pos) instanceof EnderExplosiveBlockEntity tile) {
            if (!level.isClientSide) {
                RadarGunItem.transfer(stack, player, tile::setTarget);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide && projectile.isOnFire() && projectile.mayInteract(level, hit.getBlockPos())) {
            ignite(level, hit.getBlockPos(), projectile.getOwner());
        }
    }

    /** Runs before the block is gone, so the target of an ender explosive is still there. */
    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel server) {
            ItemStack stack = getStack(level, pos);
            super.onBlockExploded(state, level, pos, explosion);
            int fuse = explosive.getFuse().block();
            // Chains go off one after another instead of all at once
            int shortened = fuse <= 0 ? 0 : level.random.nextInt(Math.max(1, fuse / 4)) + fuse / 8;
            prime(server, pos, stack, state.getValue(FACING), shortened, explosion.getIndirectSourceEntity());
        } else {
            super.onBlockExploded(state, level, pos, explosion);
        }
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return getStack(level, pos);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 100;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 15;
    }
}
