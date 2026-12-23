package icbm.evo.client.render;

import icbm.evo.ICBMEvo;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.List;

/** Models that belong to no block or item. */
public final class ExtraModels {
    static final ModelResourceLocation BALLOON = model("item/balloon_deployed"), COIL = model("block/emp_tower_coil"), ELECTRIC = model("block/emp_tower_electric");

    private static ModelResourceLocation model(String path) {
        return ModelResourceLocation.standalone(ICBMEvo.id(path));
    }

    public static void register(ModelEvent.RegisterAdditional event) {
        List.of(BALLOON, COIL, ELECTRIC).forEach(event::register);
    }

    private ExtraModels() {
    }
}
