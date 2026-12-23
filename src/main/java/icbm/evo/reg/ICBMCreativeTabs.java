package icbm.evo.reg;

import icbm.evo.ICBMConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Creative tab for ICBM-Evo, ported from icbm.classic.client.ICBMCreativeTab (1.12).
 */
public final class ICBMCreativeTabs
{
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ICBMConstants.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("item_group.icbm_evo.main"))
                    .icon(() -> ICBMItems.EXPLOSIVE_MISSILE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        // Everything registered under this mod's namespace, in registration order.
                        ICBMItems.ITEMS.getEntries().forEach(entry -> output.accept(entry.get()));
                    })
                    .build());

    private ICBMCreativeTabs()
    {
    }
}