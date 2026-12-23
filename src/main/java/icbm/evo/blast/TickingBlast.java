package icbm.evo.blast;

import icbm.evo.entity.BlastEntity;
import icbm.evo.explosive.BlastContext;
import net.minecraft.nbt.CompoundTag;

/** A blast that takes time. It is carried by a {@link BlastEntity}, which also saves it with the world. */
public abstract class TickingBlast extends Blast {
    protected int age;
    private boolean started;

    protected TickingBlast(BlastContext context, double size) {
        super(context, size);
    }

    @Override
    public void detonate() {
        level.addFreshEntity(new BlastEntity(this));
    }

    /** Runs one tick. Returns true once the blast is over. */
    public final boolean run() {
        if (!started) {
            started = true;
            onStart(age > 0);
        }
        boolean done = tick();
        age++;
        if (done) {
            onFinish();
        }
        return done;
    }

    /** @param resumed the blast was loaded from disk part way through */
    protected void onStart(boolean resumed) {
    }

    protected abstract boolean tick();

    protected void onFinish() {
    }

    /** The blast was cut short. */
    public void onCancel() {
    }

    public void save(CompoundTag tag) {
        tag.putInt("age", age);
    }

    public void load(CompoundTag tag) {
        age = tag.getInt("age");
    }
}
