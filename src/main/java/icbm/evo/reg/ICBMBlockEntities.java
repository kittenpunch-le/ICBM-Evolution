package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import icbm.evo.block.EnderExplosiveBlockEntity;
import icbm.evo.explosive.Explosive;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ICBMBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ICBMEvo.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnderExplosiveBlockEntity>> ENDER_EXPLOSIVES =
        register("ender_explosives", EnderExplosiveBlockEntity::new, ICBMBlocks.EXPLOSIVES.get(Explosive.ENDER));

    private static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block> block) {
        return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(factory, block.get()).build(null));
    }

    private ICBMBlockEntities() {
    }
}
