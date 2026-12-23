package icbm.evo.reg;

import icbm.evo.compat.Materials;
import icbm.evo.ICBMEvo;
import icbm.evo.explosive.Explosive;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ICBMTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ICBMEvo.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.icbm_evo"))
        .icon(() -> ICBMItems.MISSILES.get(Explosive.NUCLEAR).toStack())
        .displayItems((parameters, output) -> {
            ICBMItems.MACHINES.forEach(output::accept);
            ICBMItems.EXPLOSIVES.values().forEach(output::accept);
            ICBMItems.MISSILES.values().forEach(output::accept);
            output.accept(ICBMItems.SAM_MISSILE);
            addSpecialMissiles(output);
            ICBMItems.GRENADES.values().forEach(output::accept);
            ICBMItems.CARTS.values().forEach(output::accept);
            ICBMItems.BOMBLETS.values().forEach(output::accept);
            addCargo(output);
            output.accept(ICBMItems.ROCKET_LAUNCHER);
            output.accept(ICBMItems.BALLISTIC_LAUNCHER);
            output.accept(ICBMItems.RADAR_GUN);
            output.accept(ICBMItems.REMOTE_DETONATOR);
            output.accept(ICBMItems.LASER_DETONATOR);
            output.accept(ICBMItems.DEFUSER);
            output.accept(ICBMItems.ANTIDOTE);
            output.accept(ICBMItems.BATTERY);
            output.accept(ICBMItems.BATTERY.get().charged());
            ICBMItems.BUILDING.forEach(output::accept);
            ICBMItems.MATERIALS.stream().filter(material -> !Materials.isDuplicate(material)).forEach(output::accept);
        }).build());

    private static void addSpecialMissiles(CreativeModeTab.Output output) {
        ItemStack cookie = ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.COOKIE));
        output.accept(ICBMItems.CLUSTER_MISSILE);
        output.accept(ICBMItems.CLUSTER_MISSILE.get().filledWith(new ItemStack(Items.ARROW), 200));
        output.accept(ICBMItems.CLUSTER_MISSILE.get().filledWith(ICBMItems.BOMBLETS.get(Explosive.CONDENSED).toStack(), 100));
        output.accept(ICBMItems.CLUSTER_MISSILE.get().filledWith(cookie, 50));
        output.accept(ICBMItems.HELD_ITEM_MISSILE);
        output.accept(ICBMItems.HELD_ITEM_MISSILE.get().filledWith(new ItemStack(Items.DIAMOND_SWORD)));
        output.accept(ICBMItems.HELD_ITEM_MISSILE.get().filledWith(new ItemStack(Items.SHEARS)));
    }

    private static void addCargo(CreativeModeTab.Output output) {
        output.accept(ICBMItems.PARACHUTE);
        output.accept(ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.CHICKEN_SPAWN_EGG)));
        output.accept(ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.FURNACE)));
        output.accept(ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.TNT)));
        output.accept(ICBMItems.BALLOON);
        output.accept(ICBMItems.BALLOON.get().filledWith(new ItemStack(Items.CHICKEN_SPAWN_EGG)));
    }

    private ICBMTabs() {
    }
}
