package icbm.evo.item;

import icbm.evo.entity.BombletEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Goes into cluster missiles. */
public class BombletItem extends Item implements ExplosiveItem {
    private final Explosive explosive;

    public BombletItem(Explosive explosive, Properties properties) {
        super(properties.stacksTo(16));
        this.explosive = explosive;
    }

    @Override
    public Explosive getExplosive() {
        return explosive;
    }

    public BombletEntity createEntity(Level level, ItemStack stack) {
        BombletEntity bomblet = new BombletEntity(ICBMEntities.BOMBLET.get(), level);
        bomblet.setStack(stack);
        return bomblet;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ExplosiveTooltip.add(explosive, stack, lines);
    }
}
