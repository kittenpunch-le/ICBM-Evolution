package icbm.evo.gametest;

import icbm.evo.util.GpsData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.CreativeModeTab;
import icbm.evo.reg.ICBMComponents;
import icbm.evo.reg.ICBMTabs;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import io.netty.buffer.Unpooled;
import icbm.evo.missile.MissileItem;
import icbm.evo.compat.Materials;
import icbm.evo.entity.MissileEntity;
import net.minecraft.commands.CommandSourceStack;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import icbm.evo.ICBMEvo;
import icbm.evo.explosive.Explosive;
import icbm.evo.reg.ICBMBlocks;
import icbm.evo.reg.ICBMDamage;
import icbm.evo.reg.ICBMItems;
import icbm.evo.reg.ICBMSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Checks that everything registered has the files it needs. */
@GameTestHolder(ICBMEvo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ContentTests {
    private static final String ASSETS = "/assets/icbm_evo/";

    private static JsonObject read(String path) {
        try (InputStream in = ContentTests.class.getResourceAsStream(path)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new GameTestAssertException(path + ": " + e);
        }
    }

    private static void checkModel(ResourceLocation id, Set<String> problems) {
        if (!id.getNamespace().equals(ICBMEvo.MOD_ID)) {
            return;
        }
        JsonObject model = read(ASSETS + "models/" + id.getPath() + ".json");
        if (model == null) {
            problems.add("model " + id);
            return;
        }
        if (model.has("parent")) {
            checkModel(ResourceLocation.parse(model.get("parent").getAsString()), problems);
        }
        if (model.has("textures")) {
            for (JsonElement texture : model.getAsJsonObject("textures").asMap().values()) {
                String name = texture.getAsString();
                if (name.startsWith("icbm_evo:") && ContentTests.class.getResource(ASSETS + "textures/" + name.substring(9) + ".png") == null) {
                    problems.add("texture " + name);
                }
            }
        }
    }

    private static void findModels(JsonElement json, Set<String> problems) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().asMap().forEach((key, value) -> {
                if (key.equals("model")) {
                    checkModel(ResourceLocation.parse(value.getAsString()), problems);
                } else {
                    findModels(value, problems);
                }
            });
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(e -> findModels(e, problems));
        }
    }

    private static void report(GameTestHelper helper, Set<String> problems) {
        if (!problems.isEmpty()) {
            throw new GameTestAssertException("Missing: " + String.join(", ", problems));
        }
        helper.succeed();
    }

    @GameTest(template = "room")
    public static void everythingHasAssets(GameTestHelper helper) {
        Set<String> problems = new TreeSet<>();
        JsonObject lang = read(ASSETS + "lang/en_us.json");
        BuiltInRegistries.ITEM.entrySet().stream().filter(e -> e.getKey().location().getNamespace().equals(ICBMEvo.MOD_ID)).forEach(e -> {
            checkModel(e.getKey().location().withPrefix("item/"), problems);
            if (!lang.has(e.getValue().getDescriptionId())) {
                problems.add("name " + e.getValue().getDescriptionId());
            }
        });
        BuiltInRegistries.BLOCK.entrySet().stream().filter(e -> e.getKey().location().getNamespace().equals(ICBMEvo.MOD_ID)).forEach(e -> {
            JsonObject state = read(ASSETS + "blockstates/" + e.getKey().location().getPath() + ".json");
            if (state == null) {
                problems.add("blockstate " + e.getKey().location());
            } else {
                findModels(state, problems);
            }
            if (!helper.getLevel().getServer().reloadableRegistries().getKeys(net.minecraft.core.registries.Registries.LOOT_TABLE).contains(e.getValue().getLootTable().location())) {
                problems.add("loot table " + e.getKey().location());
            }
        });
        BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals(ICBMEvo.MOD_ID))
            .filter(t -> !lang.has(t.getDescriptionId())).forEach(t -> problems.add("name " + t.getDescriptionId()));
        report(helper, problems);
    }

    @GameTest(template = "room")
    public static void soundsAndDamageTypesExist(GameTestHelper helper) {
        Set<String> problems = new TreeSet<>();
        JsonObject sounds = read(ASSETS + "sounds.json");
        JsonObject lang = read(ASSETS + "lang/en_us.json");
        ICBMSounds.SOUNDS.getEntries().forEach(sound -> {
            JsonObject entry = sounds.getAsJsonObject(sound.getId().getPath());
            if (entry == null) {
                problems.add("sound " + sound.getId());
                return;
            }
            entry.getAsJsonArray("sounds").forEach(file -> {
                if (ContentTests.class.getResource(ASSETS + "sounds/" + (file.isJsonObject() ? file.getAsJsonObject().get("name") : file).getAsString().substring(9) + ".ogg") == null) {
                    problems.add("sound file " + file);
                }
            });
            if (!lang.has(entry.get("subtitle").getAsString())) {
                problems.add("subtitle " + entry.get("subtitle"));
            }
        });
        for (var type : List.of(ICBMDamage.CHEMICAL, ICBMDamage.CONTAGIOUS, ICBMDamage.REDMATTER, ICBMDamage.SPIKES, ICBMDamage.PROJECTILE,
            ICBMDamage.FRAGMENT, ICBMDamage.MISSILE, ICBMDamage.BOMBLET, ICBMDamage.RADIOACTIVE)) {
            if (!lang.has("death.attack." + ICBMDamage.of(helper.getLevel(), type).getMsgId())) {
                problems.add("death message " + type.location());
            }
        }
        report(helper, problems);
    }

    /** Recipes that fail to parse are only logged by the game, so count them against the files. */
    @GameTest(template = "room")
    public static void craftableThingsHaveRecipes(GameTestHelper helper) {
        List<ItemStack> results = helper.getLevel().getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
            .map(r -> r.getResultItem(helper.getLevel().registryAccess())).toList();
        Set<String> problems = new TreeSet<>();
        List<ItemStack> wanted = new ArrayList<>();
        for (Explosive explosive : Explosive.values()) {
            wanted.add(ICBMItems.EXPLOSIVES.get(explosive).toStack());
            wanted.add(ICBMItems.MISSILES.get(explosive).toStack());
            wanted.add(ICBMItems.CARTS.get(explosive).toStack());
        }
        ICBMItems.GRENADES.values().forEach(i -> wanted.add(i.toStack()));
        for (ItemStack stack : wanted) {
            if (results.stream().noneMatch(r -> r.is(stack.getItem()))) {
                problems.add("recipe for " + stack.getItem());
            }
        }
        // Never had one: bomblets other than condensed, sulfur, copper ingots, iron plates and radioactive blocks
        Set<String> uncraftable = Set.of("sulfur_dust", "ingot_copper", "plate_iron", "radioactive_dirt", "radioactive_stone");
        ICBMItems.ITEMS.getEntries().stream().filter(i -> !i.getId().getPath().endsWith("_bomblet") && !uncraftable.contains(i.getId().getPath()))
            // Other mods make those
            .filter(i -> !Materials.isDuplicate(i.get()))
            .filter(i -> results.stream().noneMatch(r -> r.is(i.get()))).forEach(i -> problems.add("recipe for " + i.getId()));
        report(helper, problems);
    }

    @GameTest(template = "room")
    public static void explosivesBurnAndSpikesNeedGround(GameTestHelper helper) {
        helper.assertTrue(ICBMBlocks.EXPLOSIVES.get(Explosive.CONDENSED).get().defaultBlockState().ignitedByLava(), "Explosives should burn");
        helper.assertFalse(ICBMBlocks.SPIKES.get().defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(4, 5, 4))), "Spikes float");
        helper.setBlock(4, 1, 4, Blocks.STONE);
        helper.assertTrue(ICBMBlocks.SPIKES.get().defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 4))), "Spikes do not stand");
        helper.succeed();
    }

    private static int run(TestSite site, String command) {
        int[] result = {-1};
        CommandSourceStack source = site.level.getServer().createCommandSourceStack().withLevel(site.level).withPosition(site.center())
            .withCallback((success, value) -> result[0] = success ? value : -1);
        site.level.getServer().getCommands().performPrefixedCommand(source, command);
        return result[0];
    }

    @GameTest(template = "room")
    public static void commandsWork(GameTestHelper helper) {
        TestSite site = new TestSite(helper, 1).ground(8, 4, Blocks.STONE);
        String at = " %d %d %d".formatted(site.origin.getX(), site.origin.getY(), site.origin.getZ());
        helper.assertTrue(run(site, "icbm") > 0 && run(site, "icbm help") > 0, "Help");
        helper.assertTrue(run(site, "icbm blast list") == Explosive.values().length, "List");
        helper.assertTrue(run(site, "icbm blast trigger nonsense 1") == -1, "Unknown explosive");
        helper.assertTrue(run(site, "icbm blast trigger condensed 1" + at) == 1, "Trigger");
        helper.assertTrue(run(site, "icbm blast trigger condensed 1" + at + " minecraft:overworld") == 1, "Trigger in dimension");
        helper.assertTrue(run(site, "icbm blast spread 1 3 smoke 1" + at) == 9, "Spread");
        ItemStack stack = ICBMItems.MISSILES.get(Explosive.CONDENSED).toStack();
        for (int i = 0; i < 2; i++) {
            MissileEntity missile = ((MissileItem) stack.getItem()).createMissile(site.level, stack);
            missile.setPos(site.center().add(0, 2 + i * 4, 0));
            missile.setNoGravity(true);
            site.level.addFreshEntity(missile);
        }
        helper.assertTrue(run(site, "icbm remove missiles 3") == 1, "Remove nearby missiles");
        helper.assertTrue(run(site, "icbm lag 20") >= 1, "Remove the rest");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(site.entities(MissileEntity.class, 20).isEmpty(), "Missiles left");
            site.done();
        });
    }

    /** What a server does with an item that somebody takes from the creative inventory. */
    private static void sendCreative(GameTestHelper helper, ItemStack stack, Set<String> problems) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        try {
            ServerboundSetCreativeModeSlotPacket.STREAM_CODEC.encode(buffer, new ServerboundSetCreativeModeSlotPacket(36, stack));
            ItemStack received = ServerboundSetCreativeModeSlotPacket.STREAM_CODEC.decode(buffer).itemStack();
            if (!ItemStack.matches(stack, received) || buffer.isReadable()) {
                problems.add(stack + " arrives as " + received);
            }
            if (!ItemStack.matches(stack, ItemStack.parseOptional(helper.getLevel().registryAccess(), (CompoundTag) stack.save(helper.getLevel().registryAccess())))) {
                problems.add(stack + " is not saved right");
            }
        } catch (RuntimeException e) {
            problems.add(stack + " " + stack.getComponentsPatch() + ": " + e);
        } finally {
            buffer.release();
        }
    }

    @GameTest(template = "room")
    public static void creativeItemsReachTheServer(GameTestHelper helper) {
        Set<String> problems = new TreeSet<>();
        List<ItemStack> stacks = new ArrayList<>();
        ICBMTabs.MAIN.get().buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess()));
        stacks.addAll(ICBMTabs.MAIN.get().getDisplayItems());
        helper.assertTrue(stacks.size() > 100, "Tab is empty");
        for (ItemStack stack : stacks) {
            sendCreative(helper, stack, problems);
            // Middle click takes a full stack
            sendCreative(helper, stack.copyWithCount(stack.getMaxStackSize()), problems);
        }
        ItemStack gun = ICBMItems.RADAR_GUN.toStack();
        gun.set(ICBMComponents.GPS, GpsData.of(helper.getLevel(), new Vec3(1, 2, 3)));
        sendCreative(helper, gun, problems);
        ItemStack ender = ICBMItems.MISSILES.get(Explosive.ENDER).toStack();
        ender.set(ICBMComponents.GPS, GpsData.of(helper.getLevel(), new Vec3(1, 2, 3)));
        sendCreative(helper, ender, problems);
        ItemStack detonator = ICBMItems.REMOTE_DETONATOR.toStack();
        detonator.set(ICBMComponents.RADIO_CHANNEL, "test");
        sendCreative(helper, detonator, problems);
        helper.assertTrue(problems.isEmpty(), String.join("\n", problems));
        helper.succeed();
    }
}
