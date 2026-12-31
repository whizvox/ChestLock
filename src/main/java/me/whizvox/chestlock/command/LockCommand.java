package me.whizvox.chestlock.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.whizvox.chestlock.ChestLock;
import net.kyori.adventure.text.Component;
import org.bukkit.FluidCollisionMode;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;

public class LockCommand {

  public static int lockContainer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    Player player = context.getSource().getPlayerOrThrow();
    var result = player.rayTraceBlocks(5.0, FluidCollisionMode.NEVER);
    if (result != null) {
      // TODO Allow the configuration of the types of containers a player is allowed to lock
      if (result.getHitBlock() != null && result.getHitBlock().getState() instanceof Container container) {
        boolean success = ChestLock.getInstance().getLocksManager().lock(player, container);
        player.sendMessage(Component.translatable("chestlock.lock." + (success ? "success" : "fail")));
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
