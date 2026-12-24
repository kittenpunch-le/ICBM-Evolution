package icbm.evo.blast;

import icbm.evo.util.Protection;
import icbm.evo.ICBMConfig;
import icbm.evo.explosive.BlastContext;
import icbm.evo.network.BlastEffectPayload;
import icbm.evo.reg.ICBMDataMaps;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import javax.annotation.Nullable;
import java.util.List;

/** Drains power from machines and items, charges creepers and knocks missiles out of the sky. */
public class BlastEmp extends Blast {
    private static final int MAX_ITEM_DEPTH = 4;

    public BlastEmp(BlastContext context, double size) {
        super(context, size);
    }

    @Override
    protected float minRadius() {
        return 1;
    }

    @Override
    public void detonate() {
        if (ICBMConfig.EMP_TILES.get()) {
            hitBlocks();
        }
        if (ICBMConfig.EMP_ENTITIES.get()) {
            hitEntities();
        }
        BlastEffectPayload.send(level, BlastEffectPayload.Kind.EMP, pos, radius);
        ICBMSounds.play(level, x, y, z, ICBMSounds.EMP, 4, random.nextFloat() * 0.1F + 0.95F);
    }

    private void hitBlocks() {
        int size = (int) radius;
        BlockPos min = blockPos.offset(-size, -size, -size), max = blockPos.offset(size, size, size);
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity tile : List.copyOf(chunk.getBlockEntities().values())) {
                    BlockPos at = tile.getBlockPos();
                    if (at.getX() >= min.getX() && at.getX() <= max.getX() && at.getY() >= min.getY() && at.getY() <= max.getY()
                        && at.getZ() >= min.getZ() && at.getZ() <= max.getZ()) {
                        if (!Protection.isClaimed(level, at)) {
                            hitTile(tile, at);
                        }
                    }
                }
            }
        }
        // Only bother looking at every block when a pack asks for swaps
        if (!net.minecraft.core.registries.BuiltInRegistries.BLOCK.getDataMap(ICBMDataMaps.EMP).isEmpty()) {
            for (BlockPos at : BlockPos.betweenClosed(min, max)) {
                if (!level.isLoaded(at)) {
                    continue;
                }
                BlockState state = level.getBlockState(at);
                ICBMDataMaps.Swap swap = state.isAir() ? null : ICBMDataMaps.get(ICBMDataMaps.EMP, state);
                if (swap != null && random.nextFloat() <= swap.chance() && Protection.canChange(level, at)) {
                    level.setBlockAndUpdate(at.immutable(), swap.block());
                }
            }
        }
    }

    private void hitTile(BlockEntity tile, BlockPos at) {
        boolean items = true;
        if (tile instanceof EmpReceiver receiver) {
            receiver.onEmp(this, Vec3.atCenterOf(at));
            items = receiver.empReachesItems();
        } else if (ICBMConfig.EMP_DRAIN_TILES.get()) {
            drain(level.getCapability(Capabilities.EnergyStorage.BLOCK, at, null));
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                drain(level.getCapability(Capabilities.EnergyStorage.BLOCK, at, side));
            }
        }
        if (items && ICBMConfig.EMP_TILE_INVENTORY.get()) {
            hitInventory(level.getCapability(Capabilities.ItemHandler.BLOCK, at, null), 0);
        }
    }

    private void hitEntities() {
        for (Entity entity : level.getEntities(context.source(), area(radius), e -> e.isAlive() && !Protection.isSheltered(e))) {
            boolean items = true;
            if (entity instanceof EmpReceiver receiver) {
                receiver.onEmp(this, entity.position());
                items = receiver.empReachesItems();
            } else if (entity instanceof Creeper creeper) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null && ICBMConfig.EMP_CREEPERS.get() && !creeper.isPowered()) {
                    bolt.moveTo(creeper.position());
                    bolt.setVisualOnly(true);
                    float health = creeper.getHealth();
                    creeper.thunderHit(level, bolt);
                    creeper.setHealth(health);
                    creeper.clearFire();
                }
            } else if (entity instanceof ItemEntity item) {
                if (ICBMConfig.EMP_GROUND_ITEMS.get()) {
                    ItemStack stack = item.getItem().copy();
                    hitItem(stack, 0);
                    item.setItem(stack);
                }
                continue;
            } else if (ICBMConfig.EMP_DRAIN_ENTITIES.get()) {
                drain(entity.getCapability(Capabilities.EnergyStorage.ENTITY, null));
            }
            if (items && ICBMConfig.EMP_ENTITY_INVENTORY.get()) {
                hitInventory(entity.getCapability(Capabilities.ItemHandler.ENTITY), 0);
                if (entity instanceof Player player) {
                    player.getInventory().setChanged();
                }
            }
        }
    }

    private void hitInventory(@Nullable IItemHandler inventory, int depth) {
        if (!(inventory instanceof IItemHandlerModifiable slots) || depth > MAX_ITEM_DEPTH) {
            return;
        }
        for (int i = 0; i < slots.getSlots(); i++) {
            ItemStack old = slots.getStackInSlot(i);
            if (!old.isEmpty()) {
                ItemStack stack = old.copy();
                hitItem(stack, depth);
                if (!ItemStack.matches(old, stack)) {
                    slots.setStackInSlot(i, stack);
                }
            }
        }
    }

    private void hitItem(ItemStack stack, int depth) {
        if (ICBMConfig.EMP_DRAIN_ITEMS.get()) {
            drain(stack.getCapability(Capabilities.EnergyStorage.ITEM));
        }
        if (ICBMConfig.EMP_ITEM_INVENTORY.get()) {
            hitInventory(stack.getCapability(Capabilities.ItemHandler.ITEM), depth + 1);
        }
    }

    private static void drain(@Nullable IEnergyStorage storage) {
        if (storage == null) {
            return;
        }
        // Storage may limit how much leaves at once
        for (int i = 0; i < 1000 && storage.extractEnergy(Integer.MAX_VALUE, false) > 0; i++) {
        }
    }
}
