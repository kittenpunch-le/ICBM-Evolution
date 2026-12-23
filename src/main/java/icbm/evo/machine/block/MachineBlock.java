package icbm.evo.machine.block;

import com.mojang.serialization.MapCodec;
import icbm.evo.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.function.BiFunction;

/** A block with a machine in it: opens its screen, runs it and drops what it holds. */
public abstract class MachineBlock extends BaseEntityBlock {
    private final BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory;

    protected MachineBlock(Properties properties, BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory) {
        super(properties);
        this.factory = factory;
    }

    /** Blocks are never read from data, so there is nothing to describe. */
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Nullable
    protected MachineBlockEntity getMachine(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity machine ? machine : null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, p, s, tile) -> {
            if (tile instanceof MachineBlockEntity machine) {
                if (l instanceof ServerLevel serverLevel) {
                    machine.serverTick(serverLevel);
                } else {
                    machine.clientTick();
                }
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        MachineBlockEntity machine = getMachine(level, pos);
        if (machine == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!machine.use(player, hand, stack) && player instanceof ServerPlayer serverPlayer) {
            machine.open(serverPlayer);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && getMachine(level, pos) instanceof MachineBlockEntity machine && machine.getBlockPos().equals(pos)) {
            for (int slot = 0; slot < machine.getInventory().getSlots(); slot++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), machine.getInventory().getStackInSlot(slot));
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
