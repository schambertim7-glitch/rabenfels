package de.rabenfels.flut;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Test- und Admin-Befehle (nur fuer Operatoren). */
public final class TsunamiCommand {
    private TsunamiCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tsunami")
                .requires(src -> src.hasPermission(2));

        LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn");
        for (TsunamiType type : TsunamiType.values()) {
            spawn.then(Commands.literal(type.id).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                TsunamiManager.spawn(player.serverLevel(), type, player.getX(), player.getZ());
                ctx.getSource().sendSuccess(() -> Component.literal(type.displayName + " gestartet."), true);
                return 1;
            }));
        }
        root.then(spawn);

        root.then(Commands.literal("clear").executes(ctx -> {
            TsunamiManager.clearAll(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(() -> Component.literal("Alle Wellen entfernt."), true);
            return 1;
        }));

        root.then(Commands.literal("roll").executes(ctx -> {
            String result = TsunamiManager.rollNow(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(() -> Component.literal(result), true);
            return 1;
        }));

        root.then(Commands.literal("status").executes(ctx -> {
            for (String line : TsunamiManager.describe(ctx.getSource().getServer())) {
                ctx.getSource().sendSuccess(() -> Component.literal(line), false);
            }
            return 1;
        }));

        dispatcher.register(root);
    }
}
