package icbm.evo.missile;

import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.MissileEntity;
import icbm.evo.util.VecCodecs;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Carries missiles that left the loaded world. Each one waits out its travel time,
 * then the target area is loaded and the missile drops back in above it.
 */
@EventBusSubscriber(modid = ICBMEvo.MOD_ID)
public class MissileTracker extends SavedData {
    private static final String NAME = ICBMEvo.MOD_ID + "_missiles";
    private static final int LOAD_TICKS = 100;
    private static final TicketType<ChunkPos> TICKET = TicketType.create(ICBMEvo.MOD_ID + ":missile", Comparator.comparingLong(ChunkPos::toLong), 20 * 60);

    private static final class Flight {
        private final CompoundTag missile;
        private final Vec3 target;
        private int ticksLeft;

        private Flight(CompoundTag missile, Vec3 target, int ticksLeft) {
            this.missile = missile;
            this.target = target;
            this.ticksLeft = ticksLeft;
        }
    }

    private final List<Flight> flights = new ArrayList<>();

    public static MissileTracker get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(MissileTracker::new, MissileTracker::load), NAME);
    }

    /** Takes the missile out of the world and flies it off screen. Returns false if it could not be saved. */
    public boolean add(MissileEntity missile, Vec3 target) {
        double distance = target.subtract(missile.position()).horizontalDistance();
        missile.ejectPassengers();
        CompoundTag tag = new CompoundTag();
        if (!missile.saveAsPassenger(tag)) {
            return false;
        }
        flights.add(new Flight(tag, target, (int) Math.round(distance / ICBMConfig.MISSILE_SIM_SPEED.get() * 20) + LOAD_TICKS));
        missile.discard();
        setDirty();
        return true;
    }

    public int size() {
        return flights.size();
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            get(level).tick(level);
        }
    }

    private void tick(ServerLevel level) {
        if (flights.isEmpty()) {
            return;
        }
        setDirty();
        for (Iterator<Flight> it = flights.iterator(); it.hasNext(); ) {
            Flight flight = it.next();
            flight.ticksLeft--;
            if (flight.ticksLeft <= LOAD_TICKS && flight.ticksLeft % 20 == 0) {
                ChunkPos chunk = new ChunkPos(net.minecraft.core.BlockPos.containing(flight.target));
                level.getChunkSource().addRegionTicket(TICKET, chunk, 3, chunk);
            }
            if (flight.ticksLeft <= 0) {
                it.remove();
                spawn(level, flight);
            }
        }
    }

    private static void spawn(ServerLevel level, Flight flight) {
        if (EntityType.loadEntityRecursive(flight.missile, level, e -> e) instanceof MissileEntity missile) {
            missile.moveTo(flight.target.x, ICBMConfig.MISSILE_SIM_ENTER.get(), flight.target.z);
            missile.setDeltaMovement(0, -ICBMConfig.MISSILE_SIM_ENTER_SPEED.get(), 0);
            missile.faceTowards(missile.getDeltaMovement());
            missile.setFlightLogic(new FlightLogic.Coast(100));
            level.addFreshEntity(missile);
        }
    }

    private static MissileTracker load(CompoundTag tag, HolderLookup.Provider registries) {
        MissileTracker tracker = new MissileTracker();
        for (Tag entry : tag.getList("flights", Tag.TAG_COMPOUND)) {
            CompoundTag flight = (CompoundTag) entry;
            Vec3 target = VecCodecs.get(flight, "target");
            if (target != null) {
                tracker.flights.add(new Flight(flight.getCompound("missile"), target, flight.getInt("ticks_left")));
            }
        }
        return tracker;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Flight flight : flights) {
            CompoundTag entry = new CompoundTag();
            entry.put("missile", flight.missile);
            VecCodecs.put(entry, "target", flight.target);
            entry.putInt("ticks_left", flight.ticksLeft);
            list.add(entry);
        }
        tag.put("flights", list);
        return tag;
    }
}
