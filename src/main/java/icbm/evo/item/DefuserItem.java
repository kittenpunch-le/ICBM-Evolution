package icbm.evo.item;

import icbm.evo.entity.BombCartEntity;
import icbm.evo.entity.GrenadeEntity;
import icbm.evo.entity.PrimedExplosiveEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;

/** Hit something that is about to blow up to get it back as an item. */
public class DefuserItem extends Item {
    public DefuserItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        ItemStack drop = getDefused(entity);
        if (drop.isEmpty()) {
            return false;
        }
        if (!player.level().isClientSide && !NeoForge.EVENT_BUS.post(new DefuseEvent(player, entity)).isCanceled()) {
            entity.spawnAtLocation(drop);
            entity.discard();
        }
        return true;
    }

    private static ItemStack getDefused(Entity entity) {
        return switch (entity) {
            case PrimedExplosiveEntity block -> block.getStack().copy();
            case GrenadeEntity grenade -> grenade.getStack().copy();
            case BombCartEntity cart -> cart.getStack().copy();
            case PrimedTnt tnt -> new ItemStack(tnt.getBlockState().getBlock());
            case MinecartTNT cart -> new ItemStack(Items.TNT_MINECART);
            default -> ItemStack.EMPTY;
        };
    }
}
