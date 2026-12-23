package icbm.evo.client;

import icbm.evo.ICBMConstants;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-side entity renderer registration.
 *
 * <p>Every registered entity type MUST have a renderer: in 1.21.1 the client dereferences
 * the renderer map without a null check when culling entities for render
 * ({@code EntityRenderDispatcher.shouldRender}), so an entity type without a renderer
 * crashes the client as soon as it spawns. Throwable projectiles render as their item
 * (via {@link ItemSupplier#getItem()} on the entity); the phase-1 stub entities — which
 * are never spawned yet — get the vanilla {@link NoopRenderer} so they are invisible but
 * render-safe.</p>
 */
@EventBusSubscriber(modid = ICBMConstants.MODID, value = Dist.CLIENT)
public final class ICBMClientEvents
{
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event)
    {
        // --- thrown projectiles, rendered as their item ---
        event.registerEntityRenderer(ICBMEntities.GRENADE.get(), ctx -> new ThrownItemRenderer<>(ctx));
        event.registerEntityRenderer(ICBMEntities.MISSILE_EXPLOSIVE.get(), ctx -> new ThrownItemRenderer<>(ctx));
        event.registerEntityRenderer(ICBMEntities.MISSILE_GENERIC.get(), ctx -> new ThrownItemRenderer<>(ctx));
        event.registerEntityRenderer(ICBMEntities.MISSILE_SAM.get(), ctx -> new ThrownItemRenderer<>(ctx));
        event.registerEntityRenderer(ICBMEntities.MISSILE_HELD_ITEM.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.8F, false));
        event.registerEntityRenderer(ICBMEntities.BOMB_DROPLET.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.5F, false));

        // --- phase-1 stub entities: never spawned yet, but registered — keep them render-safe ---
        event.registerEntityRenderer(ICBMEntities.BLOCK_GRAVITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.BLOCK_FRAGMENT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.BLOCK_EXPLOSIVE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.EXPLOSION.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.BEAM.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.BOMB_CART.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.MISSILE_SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.REDMATTER.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.SMOKE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.PARACHUTE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ICBMEntities.BALLOON.get(), NoopRenderer::new);
    }

    private ICBMClientEvents()
    {
    }
}