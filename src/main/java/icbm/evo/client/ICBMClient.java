package icbm.evo.client;

import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.client.effect.CloudParticle;
import icbm.evo.client.render.BlockEntityRenderers;
import icbm.evo.client.render.BlockLikeRenderer;
import icbm.evo.client.render.ExtraModels;
import icbm.evo.client.render.FragmentRenderer;
import icbm.evo.client.render.LightBeamRenderer;
import icbm.evo.client.render.MissileRenderer;
import icbm.evo.client.render.RedmatterRenderer;
import icbm.evo.client.render.SpaceHelmetLayer;
import icbm.evo.client.render.StackRenderer;
import icbm.evo.client.screen.MachineScreen;
import icbm.evo.item.RadarGunItem;
import icbm.evo.machine.MachineMenu;
import icbm.evo.reg.ICBMBlockEntities;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.reg.ICBMItems;
import icbm.evo.reg.ICBMMenus;
import icbm.evo.reg.ICBMParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Everything that only exists on the client. */
@Mod(value = ICBMEvo.MOD_ID, dist = Dist.CLIENT)
public class ICBMClient {
    public ICBMClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ICBMClient::registerScreens);
        modBus.addListener(ICBMClient::registerParticles);
        modBus.addListener(ICBMClient::registerRenderers);
        modBus.addListener(ICBMClient::registerLayers);
        modBus.addListener(ICBMClient::addLayers);
        modBus.addListener(ExtraModels::register);
        NeoForge.EVENT_BUS.addListener(ICBMClient::addTooltip);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.<MachineMenu, MachineScreen<?>>register(ICBMMenus.MACHINE.get(), MachineScreen::create);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ICBMParticles.SMOKE.get(), CloudParticle.Provider::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ICBMEntities.EXPLOSIVE_MISSILE.get(), MissileRenderer::new);
        event.registerEntityRenderer(ICBMEntities.SAM_MISSILE.get(), MissileRenderer::new);
        event.registerEntityRenderer(ICBMEntities.CLUSTER_MISSILE.get(), MissileRenderer::new);
        event.registerEntityRenderer(ICBMEntities.HELD_ITEM_MISSILE.get(), MissileRenderer::new);
        event.registerEntityRenderer(ICBMEntities.GRENADE.get(), StackRenderer.Grenade::new);
        event.registerEntityRenderer(ICBMEntities.BOMBLET.get(), StackRenderer.Bomblet::new);
        event.registerEntityRenderer(ICBMEntities.PARACHUTE.get(), StackRenderer.Parachute::new);
        event.registerEntityRenderer(ICBMEntities.BALLOON.get(), StackRenderer.Balloon::new);
        event.registerEntityRenderer(ICBMEntities.PRIMED_EXPLOSIVE.get(), BlockLikeRenderer.Primed::new);
        event.registerEntityRenderer(ICBMEntities.BOMB_CART.get(), BlockLikeRenderer.BombCart::new);
        event.registerEntityRenderer(ICBMEntities.FLYING_BLOCK.get(), BlockLikeRenderer.FlyingBlock::new);
        event.registerEntityRenderer(ICBMEntities.FRAGMENT.get(), FragmentRenderer::new);
        event.registerEntityRenderer(ICBMEntities.LIGHT_BEAM.get(), LightBeamRenderer::new);
        event.registerEntityRenderer(ICBMEntities.REDMATTER.get(), RedmatterRenderer::new);
        event.registerEntityRenderer(ICBMEntities.BLAST.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.SMOKE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.MISSILE_SEAT.get(), NoopRenderer::new);

        event.registerBlockEntityRenderer(ICBMBlockEntities.LAUNCHER_BASE.get(), BlockEntityRenderers.LauncherBase::new);
        event.registerBlockEntityRenderer(ICBMBlockEntities.CRUISE_LAUNCHER.get(), BlockEntityRenderers.CruiseLauncher::new);
        event.registerBlockEntityRenderer(ICBMBlockEntities.EMP_TOWER.get(), BlockEntityRenderers.Coil::new);
        event.registerBlockEntityRenderer(ICBMBlockEntities.EMP_TOWER_EXTENDER.get(), BlockEntityRenderers.Coil::new);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BlockEntityRenderers.CruiseLauncher.LAYER, BlockEntityRenderers.CruiseLauncher::createLayer);
        event.registerLayerDefinition(SpaceHelmetLayer.LAYER, SpaceHelmetLayer::createLayer);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        if (event.getRenderer(EntityType.CHICKEN) instanceof ChickenRenderer renderer) {
            renderer.addLayer(new SpaceHelmetLayer(renderer, event.getEntityModels()));
        }
    }

    /** Short explanations for items that have one. */
    private static void addTooltip(ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(ICBMEvo.MOD_ID)) {
            return;
        }
        String key = item.getDescriptionId() + ".info";
        if (!I18n.exists(key)) {
            return;
        }
        Object value = item == ICBMItems.RADAR_GUN.get() ? RadarGunItem.RANGE : ICBMConfig.EMP_TOWER_BONUS.get();
        int line = 1;
        for (String text : I18n.get(key, value).split("\n")) {
            event.getToolTip().add(Math.min(line++, event.getToolTip().size()), Component.literal(text).withStyle(ChatFormatting.GRAY));
        }
    }
}
