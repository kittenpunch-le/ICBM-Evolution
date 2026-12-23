package icbm.evo.item;

import icbm.evo.explosive.Explosive;
import icbm.evo.explosive.ExplosiveItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class ExplosiveBlockItem extends BlockItem implements ExplosiveItem {
    private final Explosive explosive;

    public ExplosiveBlockItem(Block block, Explosive explosive, Properties properties) {
        super(block, properties);
        this.explosive = explosive;
    }

    @Override
    public Explosive getExplosive() {
        return explosive;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        ExplosiveTooltip.add(explosive, stack, lines);
    }
}
