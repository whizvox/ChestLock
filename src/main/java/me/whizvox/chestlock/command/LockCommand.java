package me.whizvox.chestlock.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.whizvox.chestlock.ChestLock;
import me.whizvox.chestlock.LocksManager;
import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.ComponentUtil;
import me.whizvox.chestlock.util.PlayerUtil;
import me.whizvox.chestlock.util.WorldUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Map;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;

public class LockCommand {

  public static int lockContainer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    Player player = context.getSource().getPlayerOrThrow();
    WorldUtil.getPlayerLookingAtContainer(player).ifPresentOrElse(container -> {
      // TODO Allow the configuration of the types of containers a player is allowed to lock
      var result = ChestLock.getInstance().getLocksManager().lock(player, container);
      if (result.success()) {
        player.sendMessage(Component.translatable("chestlock.container.lock.success"));
      } else if (result.entry().owner().equals(player.getUniqueId())) {
        player.sendMessage(Component.translatable("chestlock.container.lock.fail.self"));
      } else {
        player.sendMessage(ComponentUtil.translatable("chestlock.container.lock.fail.other",
            Map.of("player", PlayerUtil.getPlayerName(result.entry().owner()))
        ));
      }
    }, () -> player.sendMessage(Component.translatable("chestlock.container.notFound")));
    return SINGLE_SUCCESS;
  }

  public static int unlockContainer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    Player player = context.getSource().getPlayerOrThrow();
    WorldUtil.getPlayerLookingAtContainer(player).ifPresentOrElse(container -> {
      BlockLocation loc = BlockLocation.of(container.getLocation());
      LocksManager locks = ChestLock.getInstance().getLocksManager();
      locks.get(loc).ifPresentOrElse(entry -> {
        boolean isOwner = entry.owner().equals(player.getUniqueId());
        // player is allowed to remove the lock if one of the following conditions is true:
        // 1. they are the owner
        // 2. they're on the whitelist for that container
        // 3. they're a friend of the owner
        // 4. they have a permission to unlock other people's stuff (should be reserved for admins)
        if (isOwner || entry.whitelist().contains(player.getUniqueId()) ||
            locks.isFriend(entry.owner(), player.getUniqueId()) ||
            player.hasPermission("chestlock.lock.remove.others")) {
          if (locks.unlock(loc).isPresent()) {
            if (entry.owner().equals(player.getUniqueId())) {
              player.sendMessage(Component.translatable("chestlock.container.unlock.success.self"));
            } else {
              player.sendMessage(ComponentUtil.translatable("chestlock.container.unlock.success.other", Map.of(
                  "player", PlayerUtil.getPlayerName(entry.owner())
              )));
            }
          } else {
            player.sendMessage(Component.translatable("chestlock.container.unlock.fail.unknown"));
          }
        } else {
          player.sendMessage(Component.translatable("chestlock.container.unlock.fail.noPermission"));
        }
      }, () -> player.sendMessage(Component.translatable("chestlock.container.unlock.fail.notLocked")));
    }, () -> player.sendMessage(Component.translatable("chestlock.container.notFound")));
    return SINGLE_SUCCESS;
  }

  public static void register(Commands commands) {
    commands.register(Commands.literal("lock")
        .requires(source -> source.getSender().hasPermission("chestlock.lock"))
        .then(Commands.literal("remove")
            .executes(LockCommand::unlockContainer)
        )
        .executes(LockCommand::lockContainer)
        .build()
    );
  }

}
