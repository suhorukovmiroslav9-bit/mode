package com.elementalx.command;

import com.elementalx.disaster.DisasterManager;
import com.elementalx.disaster.DisasterType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import static net.minecraft.server.command.CommandManager.*;

public class DisasterCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(literal("disaster")
                    .requires(src -> src.hasPermissionLevel(2))

                    // /disaster start <type> [intensity] [radius]
                    .then(literal("start")
                            .then(argument("type", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        for (DisasterType t : DisasterType.values())
                                            builder.suggest(t.getId());
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> startDisaster(ctx.getSource(),
                                            StringArgumentType.getString(ctx, "type"), 1, 80))
                                    .then(argument("intensity", IntegerArgumentType.integer(0, 2))
                                            .executes(ctx -> startDisaster(ctx.getSource(),
                                                    StringArgumentType.getString(ctx, "type"),
                                                    IntegerArgumentType.getInteger(ctx, "intensity"), 80))
                                            .then(argument("radius", IntegerArgumentType.integer(10, 200))
                                                    .executes(ctx -> startDisaster(ctx.getSource(),
                                                            StringArgumentType.getString(ctx, "type"),
                                                            IntegerArgumentType.getInteger(ctx, "intensity"),
                                                            IntegerArgumentType.getInteger(ctx, "radius")))))))

                    // /disaster stop
                    .then(literal("stop")
                            .executes(ctx -> {
                                DisasterManager.INSTANCE.stopAllDisasters(ctx.getSource().getServer());
                                ctx.getSource().sendFeedback(() -> Text.literal("§aВсе стихийные бедствия остановлены."), true);
                                return 1;
                            }))

                    // /disaster random
                    .then(literal("random")
                            .executes(ctx -> {
                                DisasterManager.INSTANCE.startRandomDisaster(ctx.getSource().getServer());
                                ctx.getSource().sendFeedback(() -> Text.literal("§eЗапущено случайное бедствие!"), true);
                                return 1;
                            }))

                    // /disaster timer <minutes>
                    .then(literal("timer")
                            .then(argument("minutes", IntegerArgumentType.integer(0, 60))
                                    .executes(ctx -> {
                                        int min = IntegerArgumentType.getInteger(ctx, "minutes");
                                        DisasterManager.INSTANCE.setTimer(min * 60 * 20L);
                                        ctx.getSource().sendFeedback(() -> Text.literal(
                                                min == 0 ? "§aТаймер отключен." : "§aТаймер: §e" + min + " мин."), true);
                                        return 1;
                                    })))

                    // /disaster immunity <player> give|take
                    .then(literal("immunity")
                            .then(argument("player", StringArgumentType.word())
                                    .then(literal("give")
                                            .executes(ctx -> {
                                                String name = StringArgumentType.getString(ctx, "player");
                                                DisasterManager.INSTANCE.giveImmunity(name);
                                                ctx.getSource().sendFeedback(() ->
                                                        Text.literal("§a" + name + " получил иммунитет."), true);
                                                return 1;
                                            }))
                                    .then(literal("take")
                                            .executes(ctx -> {
                                                String name = StringArgumentType.getString(ctx, "player");
                                                DisasterManager.INSTANCE.takeImmunity(name);
                                                ctx.getSource().sendFeedback(() ->
                                                        Text.literal("§c" + name + " лишен иммунитета."), true);
                                                return 1;
                                            }))))

                    // /disaster list — show stats
                    .then(literal("list")
                            .executes(ctx -> {
                                DisasterManager.INSTANCE.getStats().forEach((type, count) ->
                                        ctx.getSource().sendFeedback(() ->
                                                Text.literal("§e" + type.getDisplayName() + ": §a" + count), false));
                                return 1;
                            }))
            );
        });
    }

    private static int startDisaster(ServerCommandSource source, String typeName, int intensity, int radius) {
        DisasterType type = DisasterType.fromId(typeName);
        if (type == null) {
            source.sendError(Text.literal("§cНеизвестное бедствие: " + typeName));
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition());
        DisasterManager.INSTANCE.startDisaster(source.getServer(), type, pos, intensity, radius);
        source.sendFeedback(() -> Text.literal("§eЗапущено: §c" + type.getDisplayName()), true);
        return 1;
    }
}
