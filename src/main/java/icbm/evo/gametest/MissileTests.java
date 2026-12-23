package icbm.evo.gametest;

import java.lang.reflect.Method;
import net.neoforged.neoforge.common.UsernameCache;
import java.util.UUID;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.fml.ModList;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import icbm.evo.reg.ICBMEntities;
import icbm.evo.ICBMEvo;
import icbm.evo.crafting.ICBMRecipes;
import icbm.evo.entity.BombCartEntity;
import icbm.evo.entity.BombletEntity;
import icbm.evo.entity.CargoEntity;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.entity.GrenadeEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.PrimedExplosiveEntity;
import icbm.evo.entity.SamMissileEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.item.HeldContents;
import icbm.evo.missile.ClusterContents;
import icbm.evo.missile.FlightLogic;
import icbm.evo.missile.HeldActionMode;
import icbm.evo.missile.MissileItem;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMItems;
import icbm.evo.util.GpsData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@GameTestHolder(ICBMEvo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MissileTests {
    private static MissileEntity launch(TestSite site, ItemStack stack, Vec3 from, Vec3 target, FlightLogic logic) {
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(site.level, stack);
        missile.setPos(from);
        missile.faceTowards(new Vec3(0, 1, 0));
        missile.setTarget(target);
        missile.setFlightLogic(logic);
        missile.launch();
        site.level.addFreshEntity(missile);
        return missile;
    }

    private static FlightLogic silo() {
        return new FlightLogic.Warmup(10).then(new FlightLogic.Move(Direction.UP, 3, 0.1)).then(new FlightLogic.Arc());
    }

    @GameTest(template = "room", timeoutTicks = 1200)
    public static void arcHitsTarget(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 7).ground(8, 3, Blocks.STONE);
        site.fill(70, -8, -10, 90, -1, 10, Blocks.DIRT);
        Vec3 target = site.center().add(80, -0.5, 0);
        MissileEntity missile = launch(site, ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack(), site.center(), target, silo());
        Vec3[] last = {null};
        helper.onEachTick(() -> {
            if (!missile.isRemoved()) {
                last[0] = missile.position();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(missile.isRemoved(), "Still flying at " + missile.position().subtract(site.center()));
            helper.assertTrue(last[0].distanceTo(target) < 6, "Landed at " + last[0].subtract(site.center()));
            helper.assertTrue(site.isAir(80, -2, 0), "Did not explode");
            site.done();
        });
    }

    /** Too far to fly for real, so it leaves the world and comes back above the target. */
    @GameTest(template = "room", timeoutTicks = 4000)
    public static void longFlightGoesThroughTracker(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(8, 3, Blocks.STONE);
        Vec3 target = new Vec3(site.origin.getX() + 600.5, 100, site.origin.getZ() + 0.5);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int cx = ((int) target.x >> 4) + x, cz = ((int) target.z >> 4) + z;
                site.level.setChunkForced(cx, cz, true);
            }
        }
        BlockPos base = BlockPos.containing(target);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-12, -8, -12), base.offset(12, -1, 12))) {
            site.level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
        }
        launch(site, ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack(), site.center(), target, silo());
        helper.succeedWhen(() -> {
            helper.assertTrue(site.level.getBlockState(base.below(2)).isAir(), "No crater yet, tracked: " + icbm.evo.missile.MissileTracker.get(site.level).size());
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    site.level.setChunkForced(((int) target.x >> 4) + x, ((int) target.z >> 4) + z, false);
                }
            }
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 600)
    public static void samShootsDownMissile(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 6);
        MissileEntity threat = launch(site, ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack(), site.center().add(60, 60, 0), site.center().add(-60, 60, 0), new FlightLogic.Direct(400));
        threat.setDeltaMovement(-0.5, 0, 0);
        SamMissileEntity sam = (SamMissileEntity) launch(site, ICBMItems.SAM_MISSILE.toStack(), site.center(), null, new FlightLogic.Move(Direction.UP, 2, 0.1));
        sam.setPrey(threat);
        helper.succeedWhen(() -> {
            helper.assertTrue(threat.isRemoved(), "Threat at " + threat.position().subtract(site.center()) + ", SAM at " + sam.position().subtract(site.center()));
            helper.assertTrue(threat.getX() > site.center().x - 55, "It got through");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 600)
    public static void clusterDropsContents(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 6).ground(40, 1, Blocks.BEDROCK);
        ItemStack stack = ICBMItems.CLUSTER_MISSILE.get().filledWith(ICBMItems.BOMBLETS.get(Explosive.CONDENSED).toStack(), 20);
        launch(site, stack, site.center().add(0, 1, 0), site.center().add(30, 0, 0), silo());
        int[] most = {0};
        helper.onEachTick(() -> most[0] = Math.max(most[0], site.entities(BombletEntity.class, 60).size()));
        helper.succeedWhen(() -> {
            helper.assertTrue(most[0] == 20, "Saw " + most[0] + " bomblets");
            helper.assertTrue(site.entities(BombletEntity.class, 80).isEmpty(), "Bomblets still around");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 400)
    public static void heldItemMissileUsesItem(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2).ground(10, 1, Blocks.STONE);
        ItemStack sword = ICBMItems.HELD_ITEM_MISSILE.get().filledWith(new ItemStack(Items.FLINT_AND_STEEL));
        sword.set(ICBMComponents.HELD_MODE, HeldActionMode.SECONDARY);
        launch(site, sword, site.center().add(0, 10, 0), site.center().add(0, -0.5, 0), new FlightLogic.Coast(0));
        helper.succeedWhen(() -> {
            helper.assertTrue(site.count(8, Blocks.FIRE) == 1, "No fire");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1500)
    public static void cargoLands(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(20, 1, Blocks.STONE);
        ItemStack[] cargo = {
            ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.COOKIE)),
            ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.PIG_SPAWN_EGG)),
            ICBMItems.PARACHUTE.get().filledWith(new ItemStack(Items.FURNACE))
        };
        for (int i = 0; i < cargo.length; i++) {
            CargoEntity entity = ICBMItems.PARACHUTE.get().createEntity(site.level, cargo[i]);
            entity.setPos(site.center().add(i * 6 - 6, 12, 0));
            site.level.addFreshEntity(entity);
        }
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(site.entities(CargoEntity.class, 40).stream().allMatch(c -> c.getPassengers().size() == 1), "Cargo not attached");
            helper.assertTrue(site.entities(Pig.class, 40).size() == 1, "No pig");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 20 && site.entities(CargoEntity.class, 60).isEmpty(), "Still falling");
            Pig pig = site.entities(Pig.class, 60).getFirst();
            helper.assertTrue(pig.getHealth() == pig.getMaxHealth() && pig.onGround(), "Pig got hurt or floats");
            helper.assertTrue(site.count(18, Blocks.FURNACE) == 1, "Furnace not placed");
            List<ItemEntity> items = site.entities(ItemEntity.class, 60);
            helper.assertTrue(items.stream().anyMatch(i -> i.getItem().is(Items.COOKIE)), "Cookie is gone");
            int chutes = items.stream().filter(i -> i.getItem().is(ICBMItems.PARACHUTE)).mapToInt(i -> i.getItem().getCount()).sum();
            helper.assertTrue(chutes == 3, chutes + " parachutes left");
            helper.assertTrue(items.stream().filter(i -> i.getItem().is(ICBMItems.PARACHUTE)).allMatch(i -> HeldContents.get(i.getItem()).isEmpty()), "Parachute kept its cargo");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 1500)
    public static void balloonRisesThenPops(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        CargoEntity balloon = ICBMItems.BALLOON.get().createEntity(site.level, ICBMItems.BALLOON.get().filledWith(new ItemStack(Items.TNT)));
        balloon.setPos(site.center());
        site.level.addFreshEntity(balloon);
        helper.runAfterDelay(200, () -> helper.assertTrue(balloon.getY() > site.origin.getY() + 5 && balloon.getFirstPassenger() instanceof FlyingBlockEntity, "Balloon at " + balloon.position().subtract(site.center()) + " with " + balloon.getPassengers()));
        helper.succeedWhen(() -> {
            helper.assertTrue(balloon.isRemoved(), "Never pops");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 600)
    public static void rocketLauncherFires(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).ground(4, 1, Blocks.STONE);
        site.fill(30, -5, -5, 33, 8, 5, Blocks.DIRT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(site.center().add(0, -0.5, 0));
        player.setYRot(-90);
        player.setXRot(0);
        ItemStack launcher = ICBMItems.ROCKET_LAUNCHER.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, launcher);
        player.getInventory().add(ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack());
        launcher.getItem().releaseUsing(launcher, site.level, player, 0);
        helper.assertTrue(site.entities(MissileEntity.class, 10).size() == 1, "No missile");
        helper.assertTrue(player.getInventory().countItem(ICBMItems.MISSILES.get(Explosive.CONDENSED).get()) == 0, "Missile not used up");
        helper.succeedWhen(() -> {
            helper.assertTrue(site.isAir(30, 1, 0), "Wall is whole");
            site.done();
        });
    }

    @GameTest(template = "room", timeoutTicks = 300)
    public static void grenadesAndCartsExplode(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 5).ground(20, 1, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(site.center().add(0, -0.5, 0));
        player.setXRot(-20);
        ItemStack grenade = ICBMItems.GRENADES.get(Explosive.CONDENSED).toStack(2);
        grenade.getItem().releaseUsing(grenade, site.level, player, grenade.getUseDuration(player) - 60);
        helper.assertTrue(grenade.getCount() == 1 && site.entities(GrenadeEntity.class, 5).size() == 1, "Not thrown");

        BlockPos rail = site.origin.offset(-10, 0, 0);
        site.level.setBlockAndUpdate(rail, Blocks.RAIL.defaultBlockState());
        ItemStack cart = ICBMItems.CARTS.get(Explosive.CONDENSED).toStack();
        cart.useOn(new UseOnContext(site.level, player, InteractionHand.MAIN_HAND, cart, new BlockHitResult(rail.getCenter(), Direction.UP, rail, false)));
        List<BombCartEntity> carts = site.entities(BombCartEntity.class, 20);
        helper.assertTrue(carts.size() == 1 && cart.isEmpty(), "Cart not placed");
        carts.getFirst().prime();
        helper.succeedWhen(() -> {
            helper.assertTrue(site.entities(GrenadeEntity.class, 40).isEmpty() && carts.getFirst().isRemoved(), "Still there");
            helper.assertTrue(site.isAir(-10, -1, 0), "Cart did not explode");
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void defuserDisarms(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1).ground(8, 1, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = ICBMItems.EXPLOSIVES.get(Explosive.NUCLEAR).toStack();
        PrimedExplosiveEntity primed = new PrimedExplosiveEntity(site.level, site.center(), stack, Direction.UP, 100, null);
        site.level.addFreshEntity(primed);
        helper.assertTrue(ICBMItems.DEFUSER.get().onLeftClickEntity(ICBMItems.DEFUSER.toStack(), player, primed), "Nothing happened");
        helper.assertTrue(primed.isRemoved() && site.entities(ItemEntity.class, 5).stream().anyMatch(i -> i.getItem().is(stack.getItem())), "Not defused");
        site.done();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... grid) {
        List<ItemStack> items = new ArrayList<>(Arrays.asList(grid));
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, items);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
            .map(r -> r.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "room")
    public static void specialRecipesWork(GameTestHelper helper) {
        ItemStack holder = ICBMItems.HELD_ITEM_MISSILE.toStack(), sword = new ItemStack(Items.IRON_SWORD);
        ItemStack primary = craft(helper, holder, sword), secondary = craft(helper, sword, holder);
        helper.assertTrue(HeldContents.get(primary).is(Items.IRON_SWORD) && primary.get(ICBMComponents.HELD_MODE) == HeldActionMode.PRIMARY, "Item holder missile, primary");
        helper.assertTrue(secondary.get(ICBMComponents.HELD_MODE) == HeldActionMode.SECONDARY, "Item holder missile, secondary");
        helper.assertTrue(craft(helper, primary, sword).isEmpty(), "Filled twice");
        helper.assertTrue(craft(helper, primary).is(Items.IRON_SWORD), "Item not taken out");
        helper.assertTrue(HeldContents.get(craft(helper, ICBMItems.PARACHUTE.toStack(), new ItemStack(Items.TNT))).is(Items.TNT), "Parachute");

        ItemStack bomblet = ICBMItems.BOMBLETS.get(Explosive.CONDENSED).toStack();
        ItemStack cluster = craft(helper, ICBMItems.CLUSTER_MISSILE.toStack(), bomblet, bomblet);
        cluster = craft(helper, cluster, bomblet);
        helper.assertTrue(ClusterContents.get(cluster).size() == 1 && ClusterContents.get(cluster).getFirst().getCount() == 3, "Cluster holds " + ClusterContents.get(cluster));

        ItemStack gun = ICBMItems.RADAR_GUN.toStack();
        gun.set(ICBMComponents.GPS, GpsData.of(helper.getLevel(), new Vec3(1, 2, 3)));
        ItemStack ender = craft(helper, gun, ICBMItems.MISSILES.get(Explosive.ENDER).toStack());
        helper.assertTrue(ender.has(ICBMComponents.GPS), "Ender missile has no target");
        ItemStack fuel = craft(helper, new ItemStack(Items.TNT), new ItemStack(Items.REDSTONE), new ItemStack(Items.TNT), new ItemStack(Items.REDSTONE), new ItemStack(Items.TNT),
            new ItemStack(Items.REDSTONE), new ItemStack(Items.TNT), new ItemStack(Items.REDSTONE), new ItemStack(Items.TNT));
        helper.assertTrue(fuel.is(ICBMBlocks.EXPLOSIVES.get(Explosive.CONDENSED).asItem()) && fuel.getCount() == 3, "Condensed explosives");
        helper.assertTrue(ICBMRecipes.COPY_GPS.isBound(), "Serializer");
        helper.succeed();
    }

    private static MissileEntity shoot(TestSite site, Vec3 offset, Vec3 motion) {
        ItemStack stack = ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack();
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(site.level, stack);
        missile.setPos(site.center().add(offset));
        missile.setFlightLogic(new FlightLogic.Coast(1000));
        missile.setDeltaMovement(motion);
        missile.launch();
        site.level.addFreshEntity(missile);
        return missile;
    }

    @GameTest(template = "room")
    public static void missilesBreakLeavesAndGlass(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 2);
        site.fill(0, -2, -2, 0, 2, 2, Blocks.OAK_LEAVES).fill(3, -2, -2, 3, 2, 2, Blocks.GLASS).fill(6, -2, -2, 6, 2, 2, Blocks.GLASS_PANE);
        site.fill(12, -2, -2, 12, 2, 2, ICBMBlocks.REINFORCED_GLASS.get());
        MissileEntity missile = shoot(site, new Vec3(-6, 0, 0), new Vec3(0.8, 0, 0));
        double[] farthest = {0};
        helper.onEachTick(() -> farthest[0] = Math.max(farthest[0], missile.getX() - site.center().x));
        helper.succeedWhen(() -> {
            helper.assertTrue(missile.isRemoved(), "Still flying at " + missile.position().subtract(site.center()));
            helper.assertTrue(farthest[0] > 8, "Stopped at " + farthest[0]);
            site.done();
        });
    }

    @GameTest(template = "room")
    public static void fastMissilesUsePortals(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 3).fill(0, -1, -1, 0, 1, 1, Blocks.END_GATEWAY);
        for (BlockPos pos : BlockPos.betweenClosed(site.origin.offset(0, -1, -1), site.origin.offset(0, 1, 1))) {
            ((TheEndGatewayBlockEntity) site.level.getBlockEntity(pos)).setExitPosition(site.origin.offset(-20, 20, 0), true);
        }
        shoot(site, new Vec3(-10, 0, 0), new Vec3(3.5, 0, 0));
        helper.succeedWhen(() -> {
            helper.assertTrue(site.entities(MissileEntity.class, 40).stream().anyMatch(m -> m.getY() > site.origin.getY() + 15), "Did not go through");
            site.done();
        });
    }

    private static Block mekanism(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism", name));
    }

    /** A standing frame around the given spot, with a charged teleporter below it. The way through is along x or z. */
    private static void buildTeleporter(TestSite site, BlockPos inside, boolean alongX) throws ReflectiveOperationException {
        for (int side = -1; side <= 1; side++) {
            for (int y = -1; y <= 2; y++) {
                if (side != 0 || y == -1 || y == 2) {
                    site.level.setBlockAndUpdate(inside.offset(alongX ? 0 : side, y, alongX ? side : 0), mekanism(side == 0 && y == -1 ? "teleporter" : "teleporter_frame").defaultBlockState());
                }
            }
        }
        BlockPos pos = inside.below();
        for (Direction side : Direction.values()) {
            IEnergyStorage energy = site.level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
            for (int i = 0; energy != null && i < 100; i++) {
                energy.receiveEnergy(Integer.MAX_VALUE, false);
            }
        }
        // Everything that says which teleporters belong together is internal to Mekanism
        Object tile = site.level.getBlockEntity(pos);
        Class<?> typeClass = Class.forName("mekanism.common.lib.frequency.FrequencyType"), identityClass = Class.forName("mekanism.common.lib.frequency.Frequency$FrequencyIdentity"),
            securityClass = Class.forName("mekanism.api.security.SecurityMode");
        UUID owner = new UUID(1, 2);
        // Test servers have no player profiles, and Mekanism wants to know the name of the owner
        Method setUsername = UsernameCache.class.getDeclaredMethod("setUsername", UUID.class, String.class);
        setUsername.setAccessible(true);
        setUsername.invoke(null, owner, "tester");
        Object identity = identityClass.getConstructor(Object.class, securityClass, UUID.class).newInstance("test", securityClass.getEnumConstants()[0], owner);
        Class.forName("mekanism.common.lib.frequency.IFrequencyHandler").getMethod("setFrequency", typeClass, identityClass, UUID.class)
            .invoke(tile, typeClass.getField("TELEPORTER").get(null), identity, owner);
    }

    /** Does nothing without Mekanism, see build.gradle. */
    @GameTest(template = "room")
    public static void missilesUseMekanismTeleporters(GameTestHelper helper) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        TestSite site = new TestSite(helper, 3);
        buildTeleporter(site, site.origin, true);
        buildTeleporter(site, site.origin.offset(-20, 20, 0), false);
        MissileEntity[] missile = {null};
        helper.runAfterDelay(10, () -> missile[0] = shoot(site, new Vec3(-10, 0, 0), new Vec3(3.5, 0, 0)));
        helper.succeedWhen(() -> {
            helper.assertTrue(missile[0] != null, "Not fired yet");
            Vec3 way = missile[0].position().subtract(site.center());
            helper.assertTrue(!missile[0].isRemoved() && way.y > 15 && way.z > 5, "Missile at " + way + ", removed: " + missile[0].isRemoved());
            site.done();
        });
    }

    /** Goes through what a client does when a missile appears that has not started to move. Angles are sent in steps of 1.4 degrees. */
    @GameTest(template = "room")
    public static void missilesAppearUpright(GameTestHelper helper) {
        ItemStack stack = ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack();
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(helper.getLevel(), stack);
        missile.faceTowards(new Vec3(0, 1, 0));
        MissileEntity seen = ((MissileItem) stack.getItem()).createMissile(helper.getLevel(), stack);
        seen.recreateFromPacket(new ClientboundAddEntityPacket(missile, 0, BlockPos.ZERO));
        seen.lerpMotion(0, 0, 0);
        helper.assertTrue(seen.getXRot() > 88 && seen.xRotO > 88, "Tilted to " + seen.getXRot() + ", before " + seen.xRotO);
        helper.succeed();
    }

    @GameTest(template = "room")
    public static void radarGunSetsEnderTarget(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        GpsData gps = GpsData.of(site.level, new Vec3(5, 60, 5));
        ItemStack gun = ICBMItems.RADAR_GUN.toStack();
        gun.set(ICBMComponents.GPS, gps);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, gun);

        BombCartEntity cart = new BombCartEntity(ICBMEntities.BOMB_CART.get(), site.level);
        cart.setStack(ICBMItems.CARTS.get(Explosive.ENDER).toStack());
        cart.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(gps.equals(cart.getStack().get(ICBMComponents.GPS)), "Cart has no target");

        ItemStack stack = ICBMItems.MISSILES.get(Explosive.ENDER).toStack();
        MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(site.level, stack);
        missile.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(gps.equals(missile.getStack().get(ICBMComponents.GPS)) && !player.isPassenger(), "Missile has no target");
        site.done();
    }

    @GameTest(template = "room")
    public static void enderExplosiveKeepsTarget(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1).ground(3, 1, Blocks.STONE);
        GpsData gps = GpsData.of(site.level, new Vec3(5, 60, 5));
        ItemStack stack = ICBMItems.EXPLOSIVES.get(Explosive.ENDER).toStack();
        stack.set(ICBMComponents.GPS, gps);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(site.center().add(2, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(site.center().add(0, -0.5, 0), Direction.UP, site.origin.below(), false)));
        helper.assertTrue(site.level.getBlockState(site.origin).is(ICBMBlocks.EXPLOSIVES.get(Explosive.ENDER)), "Not placed");
        site.level.destroyBlock(site.origin, true);
        List<ItemEntity> drops = site.entities(ItemEntity.class, 5);
        helper.assertTrue(drops.size() == 1 && gps.equals(drops.getFirst().getItem().get(ICBMComponents.GPS)), "Dropped " + drops);
        site.done();
    }
}
