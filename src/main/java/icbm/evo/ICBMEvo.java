package icbm.evo;

import com.mojang.logging.LogUtils;
import icbm.evo.command.ICBMCommands;
import icbm.evo.compat.ComputerSupport;
import icbm.evo.crafting.ICBMRecipes;
import icbm.evo.network.ICBMNetwork;
import icbm.evo.reg.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(ICBMEvo.MOD_ID)
public class ICBMEvo {
    public static final String MOD_ID = "icbm_evo";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ICBMEvo(IEventBus modBus, ModContainer container) {
        ICBMSounds.SOUNDS.register(modBus);
        ICBMComponents.COMPONENTS.register(modBus);
        ICBMParticles.PARTICLES.register(modBus);
        ICBMBlocks.BLOCKS.register(modBus);
        ICBMItems.ITEMS.register(modBus);
        ICBMBlockEntities.BLOCK_ENTITIES.register(modBus);
        ICBMEntities.ENTITIES.register(modBus);
        ICBMTabs.TABS.register(modBus);
        ICBMMenus.MENUS.register(modBus);
        ICBMRecipes.SERIALIZERS.register(modBus);
        ICBMLoot.FUNCTIONS.register(modBus);
        ICBMLoot.CONDITIONS.register(modBus);
        modBus.addListener(ICBMNetwork::register);
        modBus.addListener(ICBMDataMaps::register);
        modBus.addListener(ICBMBlockEntities::registerCapabilities);

        if (ModList.get().isLoaded("computercraft")) {
            ComputerSupport.register();
        }

        NeoForge.EVENT_BUS.addListener(ICBMCommands::register);

        container.registerConfig(ModConfig.Type.COMMON, ICBMConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ICBMConfig.CLIENT_SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
