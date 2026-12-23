package icbm.evo.item;

import icbm.evo.entity.ExplosiveMissileEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import icbm.evo.missile.MissileItem;
import icbm.evo.reg.ICBMEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class ExplosiveMissileItem extends Item implements ExplosiveItem, MissileItem {
    private final Explosive explosive;

    public ExplosiveMissileItem(Explosive explosive, Properties properties) {
        super(properties.stacksTo(1));
        this.explosive = explosive;
    }

    @Override
    public Explosive getExplosive() {
        return explosive;
    }

    @Override
    public MissileEntity createMissile(Level level, ItemStack stack) {
        ExplosiveMissileEntity missile = new ExplosiveMissileEntity(ICBMEntities.EXPLOSIVE_MISSILE.get(), level);
        missile.setStack(stack);
        return missile;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ExplosiveTooltip.add(explosive, stack, lines);
    }
}
