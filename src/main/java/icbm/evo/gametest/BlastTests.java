package icbm.evo.gametest;

import icbm.evo.ICBMEvo;
import icbm.evo.block.ExplosiveBlock;
import icbm.evo.compat.MekanismRadiation;
import icbm.evo.entity.BlastEntity;
import icbm.evo.entity.FragmentEntity;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.entity.PrimedExplosiveEntity;
import icbm.evo.entity.RedmatterEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.util.GpsData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Sets off every explosive for real. */
@GameTestHolder(ICBMEvo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlastTests {
    private static void detonate(TestSite site, Explosive explosive) {
        site.helper.assertTrue(explosive.detonate(BlastContext.at(site.level, site.center())), explosive + " was blocked");
    }

    private static Pig pig(TestSite site, int x, int y, int z) {
        Pig pig = EntityType.PIG.create(site.level);
        pig.setNoAi(true);
        pig.setPos(site.center().add(x, y - 0.5, z));
        site.level.addFreshEntity(pig);
        return pig;
    }

    private static void check(TestSite site, boolean ok, String message) {
        site.helper.assertTrue(ok, message);
    }

    @GameTest(template = "room")
    public static void condensedMakesCrater(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(10, 8, Blocks.DIRT);
        Pig pig = pig(site, 2, 0, 0);
        detonate(site, Explosive.CONDENSED);
        helper.runAfterDelay(5, () -> {
            check(site, site.isAir(0, -2, 0), "No crater");
            check(site, pig.isDeadOrDying(), "Pig survived");
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void repulsivePushesAndAttractivePulls(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        site.ground(12, 1, Blocks.BEDROCK);
        Pig pig = pig(site, 4, 0, 0);
        pig.setNoAi(false);
        detonate(site, Explosive.REPULSIVE);
        helper.runAfterDelay(1, () -> {
            check(site, pig.getX() > site.center().x + 4 || pig.getDeltaMovement().x > 0, "Not pushed away");
            pig.setPos(site.center().add(4, 0, 0));
            pig.setDeltaMovement(Vec3.ZERO);
            detonate(site, Explosive.ATTRACTIVE);
        });
        helper.runAfterDelay(3, () -> {
            check(site, pig.getX() < site.center().x + 4 || pig.getDeltaMovement().x < 0, "Not pulled in");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void fragmentsFly(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(20, 1, Blocks.BEDROCK);
        detonate(site, Explosive.SHRAPNEL);
        detonate(site, Explosive.ANVIL);
        detonate(site, Explosive.FRAGMENTATION);
        check(site, site.entities(FragmentEntity.class, 10).size() >= 60, "Too few fragments: " + site.entities(FragmentEntity.class, 10).size());
        helper.runAfterDelay(150, () -> {
            check(site, site.entities(FragmentEntity.class, 40).size() < 20, "Fragments stay forever");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void incendiaryLightsFires(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(15, 1, Blocks.STONE);
        detonate(site, Explosive.INCENDIARY);
        helper.runAfterDelay(40, () -> {
            check(site, site.count(15, Blocks.FIRE) > 50, "Only " + site.count(15, Blocks.FIRE) + " fires");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 400)
    public static void gasSpreadsAndHurts(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(12, 1, Blocks.STONE);
        Pig pig = pig(site, 3, 0, 0);
        detonate(site, Explosive.CHEMICAL);
        helper.runAfterDelay(300, () -> {
            check(site, pig.getHealth() < pig.getMaxHealth() || pig.isDeadOrDying(), "Gas did nothing");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 400)
    public static void debilitationAndContagious(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(12, 1, Blocks.STONE);
        Pig pig = pig(site, 3, 0, 0);
        // Pigs would turn into zombified piglins from the plague
        Cow cow = EntityType.COW.create(site.level);
        cow.setNoAi(true);
        cow.setPos(site.center().add(30, 20, 0));
        cow.setNoGravity(true);
        site.level.addFreshEntity(cow);
        detonate(site, Explosive.DEBILITATION);
        helper.runAfterDelay(100, () -> {
            check(site, !pig.getActiveEffects().isEmpty(), "No effects on " + pig);
            check(site, pig.getHealth() == pig.getMaxHealth(), "Debilitation should not hurt");
            site.entities(BlastEntity.class, 30).forEach(BlastEntity::cancel);
            pig.discard();
            cow.setPos(site.center().add(3, -0.5, 0));
            detonate(site, Explosive.CONTAGIOUS);
        });
        helper.runAfterDelay(380, () -> {
            check(site, cow.getHealth() < cow.getMaxHealth() || cow.isDeadOrDying(), "Plague did nothing");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void sonicThrowsBlocks(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(14, 3, Blocks.DIRT);
        detonate(site, Explosive.SONIC);
        int before = site.count(14, Blocks.DIRT);
        helper.runAfterDelay(20, () -> {
            check(site, site.count(14, Blocks.DIRT) < before, "No blocks moved");
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void breachingDrillsAwayFromFace(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        site.fill(-3, -3, 1, 3, 3, 10, Blocks.STONE_BRICKS);
        // Placed on the north face of the wall, so it points north and drills south
        site.level.setBlockAndUpdate(site.origin, ICBMBlocks.EXPLOSIVES.get(Explosive.BREACHING).get().defaultBlockState().setValue(ExplosiveBlock.FACING, Direction.NORTH));
        ICBMBlocks.EXPLOSIVES.get(Explosive.BREACHING).get().ignite(site.level, site.origin, null);
        helper.runAfterDelay(5, () -> {
            check(site, site.isAir(0, 0, 0), "Charge still there");
            for (int z = 1; z <= 5; z++) {
                check(site, site.isAir(0, 0, z), "Wall is whole at depth " + z);
            }
            check(site, !site.isAir(3, 0, 1), "Too wide");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1200)
    public static void thermobaricMakesBigCrater(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 4).ground(35, 12, Blocks.DIRT);
        detonate(site, Explosive.THERMOBARIC);
        helper.succeedWhen(() -> {
            check(site, site.entities(BlastEntity.class, 60).isEmpty(), "Still going");
            check(site, site.isAir(0, -6, 0) && site.isAir(8, -2, 0), "Crater too small");
            site.done();
        });
    }

    /** Alone in its batch, so that the time it logs is its own. */
    @GameTest(template = "room", timeoutTicks = 4000, batch = "nuclear")
    public static void nuclearLeavesFallout(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 6).ground(70, 10, Blocks.STONE);
        long start = System.nanoTime();
        detonate(site, Explosive.NUCLEAR);
        helper.runAfterDelay(12, () -> check(site, !site.isAir(0, -1, 0), "It hits before its sound does"));
        long[] worst = {0, System.nanoTime()};
        helper.onEachTick(() -> {
            long now = System.nanoTime();
            worst[0] = Math.max(worst[0], now - worst[1]);
            worst[1] = now;
        });
        helper.succeedWhen(() -> {
            check(site, site.entities(BlastEntity.class, 60).isEmpty(), "Still going");
            int fallout = site.count(70, ICBMBlocks.RADIOACTIVE_STONE.get());
            check(site, site.isAir(0, -6, 0), "No crater");
            if (MekanismRadiation.isUsed()) {
                double near = MekanismRadiation.measure(site.level, BlockPos.containing(site.center())), far = MekanismRadiation.measure(site.level, BlockPos.containing(site.center()).east(60));
                check(site, fallout == 0, fallout + " radioactive blocks");
                check(site, near > 500 && far > 0.1 && far < 1, "Radiation is " + near + " Sv/h, and " + far + " further out");
            } else {
                check(site, fallout > 100, "Only " + fallout + " radioactive blocks");
            }
            ICBMEvo.LOGGER.info("Nuclear blast took {} ms, slowest tick {} ms, {} radioactive blocks", (System.nanoTime() - start) / 1_000_000, worst[0] / 1_000_000, fallout);
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void empChargesCreepers(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(5, 1, Blocks.STONE);
        Creeper creeper = EntityType.CREEPER.create(site.level);
        creeper.setNoAi(true);
        creeper.setPos(site.center().add(4, 0, 0));
        site.level.addFreshEntity(creeper);
        detonate(site, Explosive.EMP);
        helper.succeedWhen(() -> {
            check(site, creeper.isPowered(), "Creeper not charged");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1200)
    public static void exothermicMeltsRock(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(30, 6, Blocks.STONE);
        detonate(site, Explosive.EXOTHERMIC);
        helper.succeedWhen(() -> {
            check(site, site.entities(BlastEntity.class, 60).isEmpty(), "Still going");
            check(site, site.count(30, Blocks.LAVA) + site.count(30, Blocks.MAGMA_BLOCK) + site.count(30, Blocks.FIRE) > 100, "Nothing melted");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1200)
    public static void endothermicFreezesWater(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(30, 3, Blocks.WATER);
        site.fill(-30, -4, -30, 30, -4, 30, Blocks.STONE);
        detonate(site, Explosive.ENDOTHERMIC);
        helper.succeedWhen(() -> {
            check(site, site.entities(BlastEntity.class, 60).isEmpty(), "Still going");
            check(site, site.count(30, Blocks.ICE) + site.count(30, Blocks.PACKED_ICE) + site.count(30, Blocks.BLUE_ICE) > 100, "Nothing froze");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1200)
    public static void antiGravityLiftsBlocks(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(20, 3, Blocks.DIRT);
        detonate(site, Explosive.ANTIGRAVITATIONAL);
        boolean[] lifted = {false};
        helper.onEachTick(() -> lifted[0] |= site.entities(FlyingBlockEntity.class, 40).stream().anyMatch(b -> b.getY() > site.origin.getY() + 3));
        helper.succeedWhen(() -> {
            check(site, lifted[0], "Nothing floats");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 600)
    public static void enderTeleports(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(10, 1, Blocks.STONE);
        TestSite goal = new TestSite(helper, 1).ground(4, 1, Blocks.STONE);
        Pig pig = pig(site, 3, 0, 0);
        Explosive.ENDER.detonate(BlastContext.at(site.level, site.center()).targeting(GpsData.of(goal.level, goal.center())));
        helper.succeedWhen(() -> {
            check(site, pig.position().distanceTo(goal.center()) < 30, "Pig is at " + pig.position());
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 6000)
    public static void antimatterRemovesEverything(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 5);
        site.fill(-60, -20, -2, 60, -1, 2, Blocks.STONE).fill(-3, -10, -3, 3, -10, 3, Blocks.BEDROCK);
        Pig pig = pig(site, 6, 0, 0);
        detonate(site, Explosive.ANTIMATTER);
        helper.runAfterDelay(20, () -> check(site, pig.isAlive() && !site.isAir(0, -1, 0), "It hits before its sound does"));
        helper.runAfterDelay(35, () -> check(site, !pig.isAlive(), "Pig survived the hit"));
        helper.succeedWhen(() -> {
            check(site, site.entities(BlastEntity.class, 60).isEmpty(), "Still going");
            check(site, site.isAir(0, -9, 0) && site.isAir(0, -11, 0) && site.isAir(30, -5, 0), "Something is left");
            check(site, site.count(12, Blocks.BEDROCK) == 49, "Bedrock is gone");
            check(site, !site.isAir(60, -1, 0), "Too big");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1200)
    public static void redmatterEatsAndAntimatterEndsIt(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 5).ground(12, 8, Blocks.STONE);
        Pig pig = pig(site, 6, 0, 0);
        pig.setNoAi(false);
        int before = site.count(12, Blocks.STONE);
        detonate(site, Explosive.REDMATTER);
        helper.runAfterDelay(45, () -> check(site, site.count(12, Blocks.STONE) == before, "It eats before its sound hits"));
        helper.runAfterDelay(400, () -> {
            check(site, site.entities(RedmatterEntity.class, 60).size() == 1, "Red matter is gone");
            check(site, site.count(12, Blocks.STONE) < before - 200, "It eats too slowly");
            check(site, pig.isRemoved() || pig.isDeadOrDying(), "Pig survived");
            detonate(site, Explosive.ANTIMATTER);
        });
        helper.runAfterDelay(500, () -> {
            check(site, site.entities(RedmatterEntity.class, 60).isEmpty(), "Red matter survived antimatter");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void harmlessOnesAreHarmless(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        site.ground(8, 2, Blocks.DIRT);
        Pig pig = pig(site, 2, 0, 0);
        int before = site.count(8, Blocks.DIRT);
        detonate(site, Explosive.SMOKE);
        detonate(site, Explosive.COLORS);
        helper.runAfterDelay(60, () -> {
            check(site, pig.getHealth() == pig.getMaxHealth() && site.count(8, Blocks.DIRT) == before, "Something got hurt");
            site.done();
        });
    }

    /** Every block form lights up from redstone and turns into a primed entity, except breaching and condensed, which go off at once. */
    @GameTest(template = "room")
    public static void redstoneLightsBlocks(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(20, 1, Blocks.STONE);
        int x = -11;
        for (Explosive explosive : Explosive.values()) {
            BlockPos pos = site.origin.offset(x++, 0, 0);
            if (explosive == Explosive.BREACHING || explosive == Explosive.CONDENSED) {
                continue;
            }
            Block block = ICBMBlocks.EXPLOSIVES.get(explosive).get();
            site.level.setBlockAndUpdate(pos, block.defaultBlockState());
            site.level.setBlockAndUpdate(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }
        helper.runAfterDelay(3, () -> {
            check(site, site.entities(PrimedExplosiveEntity.class, 20).size() == Explosive.values().length - 2, "Lit " + site.entities(PrimedExplosiveEntity.class, 20).size());
            site.done();
        });
    }
}
