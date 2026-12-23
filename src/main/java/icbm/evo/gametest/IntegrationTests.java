package icbm.evo.gametest;

import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.BlastEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.compat.Materials;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.RedmatterEntity;
import icbm.evo.explosive.Explosive;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.MachineBlockEntity;
import icbm.evo.machine.RadarStationBlockEntity;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import icbm.evo.machine.launcher.LauncherScreenBlockEntity;
import icbm.evo.machine.MachineEnergy;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMItems;
import icbm.evo.util.Protection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import icbm.evo.entity.FlyingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Working together with other mods. Those that need one do nothing without it, see build.gradle for a run with the mods. */
@GameTestHolder(ICBMEvo.MOD_ID)
@PrefixGameTestTemplate(false)
public class IntegrationTests {
    /** Chunks claimed the way claim mods do it. */
    private static final Set<Long> CLAIMED = ConcurrentHashMap.newKeySet();

    static {
        NeoForge.EVENT_BUS.addListener(ExplosionEvent.Detonate.class, event -> event.getAffectedBlocks().removeIf(pos -> CLAIMED.contains(ChunkPos.asLong(pos))));
    }

    private static boolean isMissing(GameTestHelper helper, String... mods) {
        for (String mod : mods) {
            if (!ModList.get().isLoaded(mod)) {
                helper.succeed();
                return true;
            }
        }
        return false;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow();
    }

    // ---- claims

    private static final int CLAIM_FROM = 8, SIZE = 40;

    private static List<BlockState> snapshot(TestSite site) {
        List<BlockState> states = new ArrayList<>();
        BlockPos.betweenClosed(site.origin.offset(CLAIM_FROM, -8, -SIZE), site.origin.offset(SIZE, 12, SIZE)).forEach(pos -> states.add(site.level.getBlockState(pos)));
        return states;
    }

    /** Everything that can break or change something, next to a claimed area. */
    private static TestSite buildVillage(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 4).ground(SIZE, 5, Blocks.GRASS_BLOCK);
        site.fill(CLAIM_FROM, 0, -10, CLAIM_FROM, 4, 10, Blocks.OAK_PLANKS);
        site.fill(CLAIM_FROM + 4, 0, -10, CLAIM_FROM + 4, 1, 10, Blocks.GLASS);
        site.fill(CLAIM_FROM + 6, -1, -4, CLAIM_FROM + 10, -1, 4, Blocks.WATER);
        site.fill(CLAIM_FROM + 2, 0, 0, CLAIM_FROM + 2, 0, 0, Blocks.CHEST);
        return site;
    }

    private static void check(TestSite site, Explosive explosive, List<BlockState> before) {
        List<BlockState> after = snapshot(site);
        int changed = 0;
        String example = "";
        for (int i = 0; i < before.size(); i++) {
            if (before.get(i) != after.get(i)) {
                changed++;
                example = before.get(i) + " -> " + after.get(i);
            }
        }
        site.helper.assertTrue(changed == 0, explosive + " changed " + changed + " blocks in a claim, such as " + example);
    }

    private static void detonateNextToClaim(TestSite site, Explosive explosive, Runnable end) {
        // Grass, water and the like change by themselves
        site.helper.runAfterDelay(10, () -> {
            List<BlockState> before = snapshot(site);
            int ground = site.count(6, Blocks.GRASS_BLOCK);
            explosive.detonate(BlastContext.at(site.level, site.center()));
            RUNNING.add(new Running(site, explosive, before, ground, site.level.getGameTime() + 500, end));
        });
        site.helper.onEachTick(() -> RUNNING.stream().filter(r -> r.site == site).toList().forEach(Running::tick));
    }

    private static final List<Running> RUNNING = new ArrayList<>();

    private record Running(TestSite site, Explosive explosive, List<BlockState> before, int ground, long until, Runnable end) {
        void tick() {
            if (site.level.getGameTime() < until) {
                return;
            }
            RUNNING.remove(this);
            check(site, explosive, before);
            if (explosive == Explosive.CONDENSED || explosive == Explosive.ANTIMATTER || explosive == Explosive.REDMATTER) {
                site.helper.assertTrue(site.count(6, Blocks.GRASS_BLOCK) < ground, explosive + " did nothing outside of the claim either");
            }
            end.run();
            site.entities(BlastEntity.class, 80).forEach(BlastEntity::cancel);
            site.entities(RedmatterEntity.class, 80).forEach(RedmatterEntity::discard);
            site.done();
        }
    }

    @GameTestGenerator
    public static List<TestFunction> blastsSpareClaims() {
        List<TestFunction> tests = new ArrayList<>();
        for (Explosive explosive : Explosive.values()) {
            String name = "blastsspareclaims." + explosive.name().toLowerCase(java.util.Locale.ROOT);
            tests.add(new TestFunction("claims" + explosive.ordinal() / 6, name, ICBMEvo.MOD_ID + ":room", 900, 0, true, helper -> {
                TestSite site = buildVillage(helper);
                ChunkPos center = new ChunkPos(site.origin);
                for (int x = 1; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        CLAIMED.add(ChunkPos.asLong(center.x + x, center.z + z));
                    }
                }
                detonateNextToClaim(site, explosive, () -> {
                });
            }));
        }
        return tests;
    }

    /** The real thing, with a team that claims chunks. */
    @GameTest(template = "room", timeoutTicks = 900, batch = "ftbchunks")
    public static void blastsSpareFtbClaims(GameTestHelper helper) throws ReflectiveOperationException {
        if (isMissing(helper, "ftbchunks", "ftbteams")) {
            return;
        }
        TestSite site = buildVillage(helper);
        // The commands do not work here, because test servers have no player profiles
        CommandSourceStack source = site.level.getServer().createCommandSourceStack();
        Class<?> teamClass = Class.forName("dev.ftb.mods.ftbteams.api.Team"), posClass = Class.forName("dev.ftb.mods.ftblibrary.math.ChunkDimPos"), colorClass = Class.forName("dev.ftb.mods.ftblibrary.icon.Color4I");
        Object teams = getManager("ftbteams.api.FTBTeamsAPI"), claims = getManager("ftbchunks.api.FTBChunksAPI");
        Object team = Class.forName("dev.ftb.mods.ftbteams.api.TeamManager").getMethod("createServerTeam", CommandSourceStack.class, String.class, String.class, colorClass)
            .invoke(teams, source, "claims" + Math.abs(site.origin.getZ()), "", colorClass.getMethod("rgb", int.class).invoke(null, 0xFF0000));
        Object data = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunkManager").getMethod("getOrCreateData", teamClass).invoke(claims, team);
        ChunkPos center = new ChunkPos(site.origin);
        for (int x = 1; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                Class.forName("dev.ftb.mods.ftbchunks.api.ChunkTeamData").getMethod("claim", CommandSourceStack.class, posClass, boolean.class)
                    .invoke(data, source, posClass.getConstructor(ResourceKey.class, int.class, int.class).newInstance(site.level.dimension(), center.x + x, center.z + z), false);
            }
        }
        helper.assertTrue(Protection.isClaimed(site.level, site.origin.offset(CLAIM_FROM + 2, 0, 0)), "Claim is not seen");
        helper.assertTrue(!Protection.isClaimed(site.level, site.origin), "Everything is claimed");
        detonateNextToClaim(site, Explosive.ANTIMATTER, () -> {
        });
    }

    private static Object getManager(String api) throws ReflectiveOperationException {
        Object instance = Class.forName("dev.ftb.mods." + api).getMethod("api").invoke(null);
        return Class.forName("dev.ftb.mods." + api + "$API").getMethod("getManager").invoke(instance);
    }

    @GameTest(template = "room", batch = "config")
    public static void protectionCanBeTurnedOff(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1).ground(5, 3, Blocks.STONE);
        CLAIMED.add(ChunkPos.asLong(site.origin));
        helper.assertTrue(!Protection.canChange(site.level, site.origin.below()), "Not protected");
        ICBMConfig.PROTECT_CLAIMS.set(false);
        try {
            helper.assertTrue(Protection.canChange(site.level, site.origin.below()), "Still protected");
            Explosive.CONDENSED.detonate(BlastContext.at(site.level, site.center()));
            helper.assertTrue(site.isAir(0, -1, 0), "No crater");
        } finally {
            ICBMConfig.PROTECT_CLAIMS.set(true);
        }
        site.done();
    }

    /** Flying blocks carry their contents, which may neither get lost nor doubled. */
    @GameTest(template = "room")
    public static void flyingContainersKeepContents(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1);
        Block[] blocks = {Blocks.SHULKER_BOX, Blocks.CHEST, Blocks.BARREL};
        for (int i = 0; i < blocks.length; i++) {
            BlockPos pos = site.origin.offset(i * 5, 0, 0);
            BaseContainerBlockEntity box = machine(site, pos, blocks[i], BaseContainerBlockEntity.class);
            if (i == 2) {
                ((RandomizableContainer) box).setLootTable(BuiltInLootTables.SPAWN_BONUS_CHEST);
            } else {
                box.setItem(3, new ItemStack(Items.DIAMOND, 7));
            }
            FlyingBlockEntity flying = FlyingBlockEntity.launch(site.level, pos, null);
            helper.assertTrue(flying != null && site.entities(ItemEntity.class, 15).isEmpty(), blocks[i] + " spilled");
            flying.setPos(Vec3.atCenterOf(pos));
            flying.setAirLifetime(1);
        }
        // Nowhere to land
        for (int x = 0; x <= 1; x++) {
            CLAIMED.add(ChunkPos.asLong((site.origin.getX() >> 4) + x, site.origin.getZ() >> 4));
        }
        Protection.forget();
        helper.runAfterDelay(30, () -> {
            int diamonds = 0;
            for (ItemEntity item : site.entities(ItemEntity.class, 30)) {
                ItemStack stack = item.getItem();
                diamonds += stack.is(Items.DIAMOND) ? stack.getCount() : 0;
                diamonds += stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
            }
            helper.assertTrue(diamonds == 14, "Of 14 diamonds there are " + diamonds);
            site.done();
        });
    }

    // ---- materials and recipes

    @GameTest(template = "room")
    public static void otherModsMaterialsWin(GameTestHelper helper) {
        for (String[] entry : new String[][] {{"circuit_basic", "mekanism"}, {"circuit_elite", "mekanism"}, {"ingot_steel", "mekanism"}, {"clump_steel", "mekanism"}, {"plate_steel", "immersiveengineering"}, {"wire_copper", "immersiveengineering"}}) {
            boolean other = ModList.get().isLoaded(entry[1]);
            Item item = ICBMItems.get(entry[0]);
            helper.assertTrue(Materials.isDuplicate(item) == other, entry[0] + " counts as " + (other ? "the only one" : "a duplicate"));
            // Clumps from before the other mod was added can still be smelted
            helper.assertTrue(entry[0].equals("ingot_steel") || helper.getLevel().getRecipeManager().byKey(ICBMEvo.id(entry[0])).isPresent() != other, "Recipe of " + entry[0] + (other ? " is still there" : " is missing"));
            ItemStack drop = Materials.replace(new ItemStack(item, 3));
            helper.assertTrue(drop.is(item) != other || entry[0].equals("clump_steel"), entry[0] + " drops as " + drop);
            helper.assertTrue(drop.getCount() == 3, "Wrong amount: " + drop);
        }
        helper.assertTrue(!Materials.isDuplicate(ICBMItems.get("missile_module")), "Missile modules are hidden");
        helper.succeed();
    }

    /** Each explosive has a recipe, whatever is installed, and the late ones cost more in All the Mods 10. */
    @GameTest(template = "room")
    public static void explosivesHaveOneRecipe(GameTestHelper helper) {
        boolean pack = ModList.get().isLoaded("allthemodium") && ModList.get().isLoaded("allthetweaks") && ModList.get().isLoaded("mekanism");
        for (Explosive explosive : List.of(Explosive.NUCLEAR, Explosive.ANTIMATTER, Explosive.REDMATTER)) {
            Item item = ICBMBlocks.EXPLOSIVES.get(explosive).get().asItem();
            List<String> recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.id().getNamespace().equals(ICBMEvo.MOD_ID) && recipe.value().getResultItem(helper.getLevel().registryAccess()).is(item))
                .map(recipe -> recipe.id().getPath()).toList();
            helper.assertTrue(recipes.size() == 1 && recipes.getFirst().startsWith("atm10/") == pack, explosive + " has the recipes " + recipes);
        }
        helper.succeed();
    }

    // ---- power

    private static <T extends BlockEntity> T machine(TestSite site, BlockPos pos, Block block, Class<T> type) {
        site.level.setBlockAndUpdate(pos, block.defaultBlockState());
        return type.cast(site.level.getBlockEntity(pos));
    }

    private static List<MachineBlockEntity> placeMachines(TestSite site) {
        List<MachineBlockEntity> machines = new ArrayList<>();
        machines.add(machine(site, site.origin, ICBMBlocks.LAUNCHER_BASE.get(), LauncherBaseBlockEntity.class));
        machines.add(machine(site, site.origin.offset(8, 0, 0), ICBMBlocks.CRUISE_LAUNCHER.get(), CruiseLauncherBlockEntity.class));
        machines.add(machine(site, site.origin.offset(0, 0, 8), ICBMBlocks.RADAR_STATION.get(), RadarStationBlockEntity.class));
        machines.add(machine(site, site.origin.offset(8, 0, 8), ICBMBlocks.EMP_TOWER.get(), EmpTowerBlockEntity.class));
        // This one gets it through the piece on top
        machines.add(machine(site, site.origin.offset(-8, -1, 0), ICBMBlocks.EMP_TOWER.get(), EmpTowerBlockEntity.class));
        site.level.setBlockAndUpdate(site.origin.offset(-8, 0, 0), ICBMBlocks.EMP_TOWER_EXTENDER.get().defaultBlockState());
        return machines;
    }

    private static final int[][] PLACES = {{0, 0}, {8, 0}, {0, 8}, {8, 8}, {-8, 0}};

    private static void waitForPower(TestSite site, List<MachineBlockEntity> machines) {
        site.helper.succeedWhen(() -> {
            for (MachineBlockEntity machine : machines) {
                site.helper.assertTrue(machine.getEnergy().getEnergyStored() > 0, "No power in " + machine.getBlockState() + " at " + machine.getBlockPos().subtract(site.origin));
            }
            site.done();
        });
    }

    /** The front of an energy cube gives power to every machine it touches. */
    @GameTest(template = "room", timeoutTicks = 200)
    public static void mekanismCubesChargeMachines(GameTestHelper helper) throws ReflectiveOperationException {
        if (isMissing(helper, "mekanism")) {
            return;
        }
        TestSite site = new TestSite(helper, 1);
        List<MachineBlockEntity> machines = placeMachines(site);
        for (int[] place : PLACES) {
            BlockPos pos = site.origin.offset(place[0] - 1, 0, place[1]);
            Block cube = block("mekanism:basic_energy_cube");
            BlockState state = cube.defaultBlockState();
            for (var property : state.getProperties()) {
                if (property.getName().equals("facing")) {
                    state = state.setValue((net.minecraft.world.level.block.state.properties.DirectionProperty) property, Direction.EAST);
                }
            }
            site.level.setBlockAndUpdate(pos, state);
            BlockEntity tile = site.level.getBlockEntity(pos);
            tile.applyComponentsFromItemStack(new ItemStack(cube));
            tile.invalidateCapabilities();
            Object container = tile.getClass().getMethod("getEnergyContainer").invoke(tile);
            Class.forName("mekanism.api.energy.IEnergyContainer").getMethod("setEnergy", long.class).invoke(container, 1_000_000L);
        }
        waitForPower(site, machines);
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void powahCablesChargeMachines(GameTestHelper helper) {
        if (isMissing(helper, "powah")) {
            return;
        }
        TestSite site = new TestSite(helper, 1);
        List<MachineBlockEntity> machines = placeMachines(site);
        for (int[] place : PLACES) {
            for (int i = 3; i >= 1; i--) {
                site.level.setBlockAndUpdate(site.origin.offset(place[0] - i, 0, place[1]), block("powah:energy_cable_basic").defaultBlockState());
            }
        }
        helper.onEachTick(() -> {
            for (int[] place : PLACES) {
                IEnergyStorage cable = site.level.getCapability(Capabilities.EnergyStorage.BLOCK, site.origin.offset(place[0] - 3, 0, place[1]), Direction.WEST);
                if (cable != null) {
                    cable.receiveEnergy(500, false);
                }
            }
        });
        waitForPower(site, machines);
    }

    // ---- computers

    /** A program finds the launcher next to the computer, aims it and fires. */
    @GameTest(template = "room", timeoutTicks = 400)
    public static void computersLaunchMissiles(GameTestHelper helper) throws IOException, ReflectiveOperationException {
        if (isMissing(helper, "computercraft")) {
            return;
        }
        TestSite site = new TestSite(helper, 4);
        CruiseLauncherBlockEntity cruise = machine(site, site.origin, ICBMBlocks.CRUISE_LAUNCHER.get(), CruiseLauncherBlockEntity.class);
        ((MachineEnergy) cruise.getEnergy()).set(Integer.MAX_VALUE);
        cruise.getInventory().setStackInSlot(0, ICBMItems.MISSILES.get(Explosive.SMOKE).toStack());
        RadarStationBlockEntity radar = machine(site, site.origin.offset(2, 0, 0), ICBMBlocks.RADAR_STATION.get(), RadarStationBlockEntity.class);
        EmpTowerBlockEntity tower = machine(site, site.origin.offset(1, 0, 1), ICBMBlocks.EMP_TOWER.get(), EmpTowerBlockEntity.class);
        LauncherScreenBlockEntity screen = machine(site, site.origin.offset(1, 0, -1), ICBMBlocks.LAUNCHER_SCREEN.get(), LauncherScreenBlockEntity.class);

        int id = 1000 + helper.getLevel().random.nextInt(1_000_000);
        Path folder = site.level.getServer().getWorldPath(new LevelResource("computercraft/computer/" + id));
        Files.createDirectories(folder);
        BlockPos target = site.origin.offset(50, 0, 0);
        Files.writeString(folder.resolve("startup.lua"), """
            local function run()
              local cruise = peripheral.find("icbm_cruise_launcher")
              cruise.setTarget(%d, %d, %d)
              cruise.setChannel("lua")
              assert(cruise.getTarget().x == %d)
              assert(type(cruise.getStatus().message) == "string")
              assert(cruise.getEnergy() > 0 and cruise.size() == 2)
              local radar = peripheral.find("icbm_radar")
              radar.setRange(77)
              assert(radar.getRange() == 77 and #radar.getMissiles() == 0)
              local tower = peripheral.find("icbm_emp_tower")
              tower.setRange(12)
              assert(not tower.fire() and tower.getCharge() < 1 and tower.getMaxRange() >= 12)
              local screen = peripheral.find("icbm_launcher_screen")
              screen.setTarget(1, 2, 3)
              assert(screen.getLauncherCount() >= 0 and screen.launch() == false)
              assert(not pcall(screen.setTarget, 1e30, 0, 0))
              cruise.launch()
            end
            local ok, message = pcall(run)
            local file = fs.open("result", "w")
            file.write(ok and "ok" or tostring(message))
            file.close()
            """.formatted(target.getX(), target.getY(), target.getZ(), target.getX()));
        BlockPos pos = site.origin.offset(1, 0, 0);
        site.level.setBlockAndUpdate(pos, block("computercraft:computer_advanced").defaultBlockState());
        BlockEntity computer = site.level.getBlockEntity(pos);
        computer.getClass().getMethod("setComputerID", int.class).invoke(computer, id);
        Object server = computer.getClass().getMethod("createServerComputer").invoke(computer);
        server.getClass().getMethod("turnOn").invoke(server);
        helper.succeedWhen(() -> {
            String result = "nothing yet";
            try {
                Path file = folder.resolve("result");
                result = Files.exists(file) ? Files.readString(file) : result;
            } catch (IOException e) {
                result = e.toString();
            }
            helper.assertTrue(result.equals("ok"), "Program says: " + result);
            helper.assertTrue(cruise.getRadio().getChannel().equals("lua") && radar.getDetectionRange() == 77 && tower.getRange() == 12 && screen.getTarget().y == 2, "Settings are not there");
            helper.assertTrue(!site.entities(MissileEntity.class, 60).isEmpty(), "No missile");
            site.done();
        });
    }
}
