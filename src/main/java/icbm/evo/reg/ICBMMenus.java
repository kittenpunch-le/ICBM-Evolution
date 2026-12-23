package icbm.evo.reg;

import icbm.evo.ICBMEvo;
import icbm.evo.machine.MachineMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ICBMMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ICBMEvo.MOD_ID);

    /** Used by every machine. The screen follows from the block behind it. */
    public static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> MACHINE = MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::read));

    private ICBMMenus() {
    }
}
