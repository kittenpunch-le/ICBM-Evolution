package icbm.evo.content.block;

import com.mojang.serialization.MapCodec;
import icbm.evo.content.item.MissileItem;
import icbm.evo.reg.ICBMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The missile launcher base block — provides {@link TileLauncherBase} and the simplified
 * player interaction: right-click a missile to load it, empty-hand right-click to set the
 * target at the look raycast, sneak right-click (or a redstone edge) to fire.
 */
public class BlockLauncherBase extends BaseEntityBlock
{
    public static final MapCodec<BlockLauncherBase> CODEC = simpleCodec(BlockLauncherBase::new);

    public BlockLauncherBase(Properties properties)
    {
        super(properties);
    }

    @Override
    public MapCodec<BlockLauncherBase> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new TileLauncherBase(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType)
    {
        return level.isClientSide() ? null
                : createTickerHelper(blockEntityType, ICBMBlockEntities.LAUNCHER_BASE.get(), TileLauncherBase::tick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult)
    {
        if (level.isClientSide())
        {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof TileLauncherBase launcher))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // Right-clicking with a missile loads it into the launcher.
        if (stack.getItem() instanceof MissileItem)
        {
            if (launcher.loadMissile(stack))
            {
                stack.consume(1, player);
                level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.BLOCKS, 0.6F, 1.2F);
                return ItemInteractionResult.SUCCESS;
            }
            return ItemInteractionResult.FAIL;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult)
    {
        if (level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof TileLauncherBase launcher))
        {
            return InteractionResult.PASS;
        }
        // Empty hand: sneak = fire, otherwise set the target from the look raycast.
        if (player.isShiftKeyDown())
        {
            launcher.fire(player);
            return InteractionResult.SUCCESS;
        }
        BlockPos target = raycastTarget(level, player);
        if (target != null)
        {
            launcher.setTarget(target);
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.UI_BUTTON_CLICK, SoundSource.BLOCKS, 0.4F, 1.5F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Steps along the player's look vector to find the first solid block within 256 blocks. */
    private static BlockPos raycastTarget(Level level, Player player)
    {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (int i = 1; i <= 256; i++)
        {
            BlockPos bp = BlockPos.containing(eye.x + look.x * i, eye.y + look.y * i, eye.z + look.z * i);
            if (!level.getBlockState(bp).isAir())
            {
                return bp;
            }
        }
        return null;
    }
}