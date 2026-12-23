package icbm.evo;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import icbm.evo.reg.ICBMDamages;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMCreativeTabs;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Main mod class for the ICBM-Evo project (ICBM-Classic ported to 1.21.1).
 * Skeleton phase: verifies the build/dev environment loads correctly.
 */
@Mod(ICBMConstants.MODID)
public class ICBMEvo
{
    private static final Logger LOGGER = LogUtils.getLogger();

    public ICBMEvo(IEventBus modEventBus, ModContainer modContainer)
    {
        LOGGER.info("[ICBM] Constructor — mod {} initializing", ICBMConstants.MODID);

        modEventBus.addListener(this::commonSetup);

        // Deferred registers (content identity)
        ICBMBlocks.BLOCKS.register(modEventBus);
        ICBMItems.ITEMS.register(modEventBus);
        ICBMEntities.ENTITY_TYPES.register(modEventBus);
        ICBMCreativeTabs.TABS.register(modEventBus);
        ICBMDamages.DAMAGE_TYPES.register(modEventBus);
        ICBMBlockEntities.BLOCK_ENTITIES.register(modEventBus);

        // NOTE: NeoForge.EVENT_BUS.register(this) will be added back once this
        // class has @SubscribeEvent handlers (explosions, entity events, etc.).
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        LOGGER.info("[ICBM] Common setup complete — port skeleton is alive on {}.", ICBMConstants.MC_VERSION);
    }
}