package icbm.evo.compat;

import mekanism.api.radiation.IRadiationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

import java.util.List;

/** In All the Mods 10 a nuke leaves the radiation of Mekanism behind, the same as a reactor or a waste barrel, and no radioactive blocks. */
public final class MekanismRadiation {
    /** The same mods that switch on the recipes in recipe/atm10. */
    private static final List<String> PACK = List.of("allthemodium", "allthetweaks", "mekanism");

    public static boolean isUsed() {
        return PACK.stream().allMatch(ModList.get()::isLoaded);
    }

    /** Adds a source of radiation, in Sv/h. It gets weaker with distance and over time. Does nothing if Mekanism's radiation is turned off. */
    public static void release(ServerLevel level, BlockPos pos, double strength) {
        if (strength > 0) {
            IRadiationManager.INSTANCE.radiate(level, pos, strength);
        }
    }

    /** In Sv/h. */
    public static double measure(ServerLevel level, BlockPos pos) {
        return IRadiationManager.INSTANCE.getRadiationLevel(level, pos);
    }

    private MekanismRadiation() {
    }
}
