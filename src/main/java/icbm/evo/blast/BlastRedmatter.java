package icbm.evo.blast;

import icbm.evo.ICBMConfig;
import icbm.evo.entity.RedmatterEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.reg.ICBMEntities;

/** Leaves a black hole behind. */
public class BlastRedmatter extends Blast {
    public BlastRedmatter(BlastContext context) {
        super(context, 3);
    }

    @Override
    public void detonate() {
        RedmatterEntity entity = new RedmatterEntity(ICBMEntities.REDMATTER.get(), level);
        entity.setPos(pos);
        entity.setMaxSize((float) (ICBMConfig.RED_MAX_SIZE.get() * context.scale()));
        entity.setSize((float) (ICBMConfig.RED_START_SIZE.get() * context.scale()));
        entity.startOpening();
        level.addFreshEntity(entity);
    }
}
