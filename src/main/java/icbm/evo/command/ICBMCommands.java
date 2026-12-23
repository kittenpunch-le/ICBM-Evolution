package icbm.evo.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.BlastEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.entity.PrimedExplosiveEntity;
import icbm.evo.explosive.BlastContext;
import icbm.evo.explosive.Explosive;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * <pre>
 * /icbm blast list
 * /icbm blast trigger &lt;id&gt; &lt;scale&gt; [position] [dimension]
 * /icbm blast spread &lt;count&gt; &lt;distance&gt; &lt;id&gt; &lt;scale&gt; [position] [dimension]
 * /icbm remove all|missiles|explosions [radius]
 * /icbm lag [radius]
 * </pre>
 */
public final class ICBMCommands {
    private static final int LAG_RADIUS = 1000, MAX_SPREAD = 20;
    private static final DynamicCommandExceptionType UNKNOWN_EXPLOSIVE = new DynamicCommandExceptionType(id -> Component.translatable("commands.icbm_evo.blast.unknown", id));
    private static final SimpleCommandExceptionType BLOCKED = new SimpleCommandExceptionType(Component.translatable("commands.icbm_evo.blast.blocked"));

    private interface Action {
        int run(CommandContext<CommandSourceStack> context, ServerLevel level, Vec3 pos) throws CommandSyntaxException;
    }

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("icbm").requires(s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ICBMCommands::help);
        root.then(Commands.literal("help").executes(ICBMCommands::help));
        root.then(Commands.literal("blast")
            .executes(ICBMCommands::help)
            .then(Commands.literal("list").executes(ICBMCommands::list))
            .then(Commands.literal("trigger").then(explosive().then(placed(scale(), ICBMCommands::trigger))))
            .then(Commands.literal("spread")
                .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_SPREAD))
                    .then(Commands.argument("distance", IntegerArgumentType.integer(1))
                        .then(explosive().then(placed(scale(), ICBMCommands::spread)))))));
        root.then(Commands.literal("remove")
            .then(remove("all", ICBMCommands::isOurs))
            .then(remove("missiles", e -> e instanceof MissileEntity))
            .then(remove("explosions", e -> e instanceof PrimedExplosiveEntity || e instanceof BlastEntity)));
        root.then(Commands.literal("lag")
            .executes(c -> remove(c, ICBMCommands::isOurs, LAG_RADIUS))
            .then(radius().executes(c -> remove(c, ICBMCommands::isOurs, IntegerArgumentType.getInteger(c, "radius")))));
        event.getDispatcher().register(root);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> explosive() {
        return Commands.argument("explosive", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Explosive.values()).map(Explosive::getSerializedName), b));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> scale() {
        return Commands.argument("scale", FloatArgumentType.floatArg(0.01F));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> radius() {
        return Commands.argument("radius", IntegerArgumentType.integer(1));
    }

    /** Lets a position and a dimension follow. Without them it happens where the sender is. */
    private static ArgumentBuilder<CommandSourceStack, ?> placed(ArgumentBuilder<CommandSourceStack, ?> node, Action action) {
        return node.executes(c -> action.run(c, c.getSource().getLevel(), c.getSource().getPosition()))
            .then(Commands.argument("position", Vec3Argument.vec3())
                .executes(c -> action.run(c, c.getSource().getLevel(), Vec3Argument.getVec3(c, "position")))
                .then(Commands.argument("dimension", DimensionArgument.dimension())
                    .executes(c -> action.run(c, DimensionArgument.getDimension(c, "dimension"), Vec3Argument.getVec3(c, "position")))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> remove(String name, Predicate<Entity> filter) {
        return Commands.literal(name)
            .executes(c -> remove(c, filter, -1))
            .then(radius().executes(c -> remove(c, filter, IntegerArgumentType.getInteger(c, "radius"))));
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        CommandNode<CommandSourceStack> root = context.getRootNode().getChild("icbm");
        for (String usage : source.dispatcher().getAllUsage(root, source, true)) {
            source.sendSuccess(() -> Component.literal("/icbm " + usage), false);
        }
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        String names = Arrays.stream(Explosive.values()).map(Explosive::getSerializedName).sorted().collect(Collectors.joining(", "));
        context.getSource().sendSuccess(() -> Component.translatable("commands.icbm_evo.blast.list", names), false);
        return Explosive.values().length;
    }

    private static Explosive getExplosive(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "explosive");
        Explosive explosive = Explosive.byName(name);
        if (explosive == null) {
            throw UNKNOWN_EXPLOSIVE.create(name);
        }
        return explosive;
    }

    private static int trigger(CommandContext<CommandSourceStack> context, ServerLevel level, Vec3 pos) throws CommandSyntaxException {
        Explosive explosive = getExplosive(context);
        float scale = FloatArgumentType.getFloat(context, "scale");
        if (!explosive.detonate(BlastContext.at(level, pos).from(null, context.getSource().getEntity()).scaled(scale))) {
            throw BLOCKED.create();
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.icbm_evo.blast.triggered", explosive.getSerializedName(), scale, (int) pos.x, (int) pos.y, (int) pos.z), true);
        return 1;
    }

    /** Sets off a square of blasts, "count" to each side of the middle one. */
    private static int spread(CommandContext<CommandSourceStack> context, ServerLevel level, Vec3 pos) throws CommandSyntaxException {
        Explosive explosive = getExplosive(context);
        float scale = FloatArgumentType.getFloat(context, "scale");
        int count = IntegerArgumentType.getInteger(context, "count"), distance = IntegerArgumentType.getInteger(context, "distance");
        int triggered = 0;
        for (int x = -count; x <= count; x++) {
            for (int z = -count; z <= count; z++) {
                if (explosive.detonate(BlastContext.at(level, pos.add((double) x * distance, 0, (double) z * distance)).from(null, context.getSource().getEntity()).scaled(scale))) {
                    triggered++;
                }
            }
        }
        if (triggered == 0) {
            throw BLOCKED.create();
        }
        int total = triggered;
        context.getSource().sendSuccess(() -> Component.translatable("commands.icbm_evo.blast.spread", total, explosive.getSerializedName(), scale), true);
        return total;
    }

    private static boolean isOurs(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals(ICBMEvo.MOD_ID);
    }

    /** A radius of -1 means the whole dimension. */
    private static int remove(CommandContext<CommandSourceStack> context, Predicate<Entity> filter, int radius) {
        Vec3 center = context.getSource().getPosition();
        List<Entity> found = new ArrayList<>();
        for (Entity entity : context.getSource().getLevel().getAllEntities()) {
            if (filter.test(entity) && (radius < 0 || entity.position().closerThan(center, radius))) {
                found.add(entity);
            }
        }
        for (Entity entity : found) {
            if (entity instanceof BlastEntity blast) {
                blast.cancel();
            } else {
                entity.discard();
            }
        }
        context.getSource().sendSuccess(() -> radius < 0 ? Component.translatable("commands.icbm_evo.removed.all", found.size())
            : Component.translatable("commands.icbm_evo.removed", found.size(), radius), true);
        return found.size();
    }

    private ICBMCommands() {
    }
}
