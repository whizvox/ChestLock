package me.whizvox.chestlock.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.whizvox.chestlock.ChestLock;
import me.whizvox.chestlock.util.ComponentUtil;
import me.whizvox.chestlock.util.PlayerUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.FluidCollisionMode;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;

import java.util.Map;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;

public class LockCommand {

  public static int lockContainer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    Player player = context.getSource().getPlayerOrThrow();
    var hitResult = player.rayTraceBlocks(5.0, FluidCollisionMode.NEVER);
    if (hitResult != null) {
      // TODO Allow the configuration of the types of containers a player is allowed to lock
      if (hitResult.getHitBlock() != null && hitResult.getHitBlock().getState() instanceof Container container) {
        var result = ChestLock.getInstance().getLocksManager().lock(player, container);
        if (result.success()) {
          player.sendMessage(Component.translatable("chestlock.lock.success"));
        } else if (result.entry().owner().equals(player.getUniqueId())) {
          player.sendMessage(Component.translatable("chestlock.lock.fail.self"));
        } else {
          player.sendMessage(ComponentUtil.translatable("chestlock.lock.fail.other",
              Map.of("player", PlayerUtil.getPlayerName(result.entry().owner()))
          ));
        }
      } else {
        player.sendMessage(Component.translatable("chestlock.lock.notLooking"));
      }
    }
    return SINGLE_SUCCESS;
  }

  public static void register(Commands commands) {
    commands.register(Commands.literal("lock")
        .requires(source -> source.getSender().hasPermission("chestlock.lock"))
        .executes(LockCommand::lockContainer)
        .build()
    );
  }

}
