package me.whizvox.chestlock.command;

import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.whizvox.chestlock.ChestLock;
import me.whizvox.chestlock.util.ComponentUtil;

import java.util.Map;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;

public class ChestLockCommand {

  private static int version(CommandContext<CommandSourceStack> context) {
    context.getSource().getSender().sendMessage(ComponentUtil.translatableWithPrefix("chestlock.command.version",
        Map.of(
            "version", ChestLock.getInstance().getPluginMeta().getVersion(),
            "version_release_datetime", ChestLock.getInstance().getVersionReleaseDateTime()
        )
    ));
    return SINGLE_SUCCESS;
  }

  private static int reload(CommandContext<CommandSourceStack> context) {
    ChestLock.getInstance().reload();
    context.getSource().getSender().sendMessage(ComponentUtil.translatableWithPrefix("chestlock.command.reload"));
    return SINGLE_SUCCESS;
  }

  public static void register(Commands commands) {
    commands.register(Commands.literal("chestlock")
        .then(Commands.literal("version")
            .requires(source -> source.getSender().hasPermission("chestlock.command.version"))
            .executes(ChestLockCommand::version)
        )
        .then(Commands.literal("reload")
            .requires(source -> source.getSender().hasPermission("chestlock.command.reload"))
            .executes(ChestLockCommand::reload)
        )
        .build()
    );
  }

}
