package me.whizvox.chestlock.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.whizvox.chestlock.ChestLock;
import me.whizvox.chestlock.LocksManager;
import me.whizvox.chestlock.command.lib.OfflinePlayerArgumentType;
import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.ComponentUtil;
import me.whizvox.chestlock.util.PlayerUtil;
import me.whizvox.chestlock.util.WorldUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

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

  public static int addFriend(CommandContext<CommandSourceStack> context, OfflinePlayer friend, @Nullable OfflinePlayer target) throws CommandSyntaxException {
    if (target == null) {
      target = context.getSource().getPlayerOrThrow();
    }
    CommandSender sender = context.getSource().getSender();
    if (target != friend) {
      Component friendName = PlayerUtil.getPlayerName(friend);
      Component targetName = PlayerUtil.getPlayerName(target);
      boolean success = ChestLock.getInstance().getLocksManager().addFriend(target.getUniqueId(), friend.getUniqueId());
      // case 1: the sender is adding someone to their own list
      if (sender == target) {
        sender.sendMessage(ComponentUtil.translatable(
            "chestlock.friend.add." + (success ? "success" : "fail.alreadyOnList"),
            Map.of("player", PlayerUtil.getPlayerName(friend))
        ));
        if (success) {
          PlayerUtil.sendMessageIfOnline(friend, () -> ComponentUtil.translatable(
              "chestlock.friend.add.success.receiver",
              Map.of("player", targetName)
          ));
        }
      // case 2: the sender is adding someone to someone else's list
      } else if (sender != friend) {
        sender.sendMessage(ComponentUtil.translatable(
            "chestlock.friend.add." + (success ? "success" : "fail.alreadyOnList") + ".other",
            Map.of("player", friendName, "target", targetName)
        ));
        if (success) {
          PlayerUtil.sendMessageIfOnline(friend, () -> ComponentUtil.translatable(
              "chestlock.friend.add.success.receiver", Map.of("player", targetName)
          ));
          PlayerUtil.sendMessageIfOnline(target, () -> ComponentUtil.translatable(
              "chestlock.friend.add.success", Map.of("player", friendName)
          ));
        }
      // case 3: the sender is removing themselves from someone else's list
      } else {
        sender.sendMessage(ComponentUtil.translatable(
            "chestlock.friend.add.success.receiver", Map.of("player", targetName)
        ));
        PlayerUtil.sendMessageIfOnline(target, () -> ComponentUtil.translatable(
            "chestlock.friend.add.success", Map.of("player", friendName)
        ));
      }
    } else {
      sender.sendMessage(
          Component.translatable("chestlock.friend.add.fail.notSelf" + (sender == target ? "" : ".other"))
      );
    }
    return SINGLE_SUCCESS;
  }

  public static int removeFriend(CommandContext<CommandSourceStack> context, OfflinePlayer friend, @Nullable OfflinePlayer target) throws CommandSyntaxException {
    if (target == null) {
      target = context.getSource().getPlayerOrThrow();
    }
    CommandSender sender = context.getSource().getSender();
    if (target != friend) {
      Component friendName = PlayerUtil.getPlayerName(friend);
      Component targetName = PlayerUtil.getPlayerName(target);
      boolean success = ChestLock.getInstance().getLocksManager().removeFriend(target.getUniqueId(), friend.getUniqueId());
      // case 1: the sender is removing someone from their own list
      if (sender == target) {
        sender.sendMessage(ComponentUtil.translatable(
            "chestlock.friend.remove." + (success ? "success" : "fail.notFriend"),
            Map.of("player", friendName)
        ));
        if (success) {
          PlayerUtil.sendMessageIfOnline(friend, () -> ComponentUtil.translatable(
              "chestlock.friend.remove.success.receiver", Map.of("player", targetName)
          ));
        }
      // case 2: the sender is removing someone from someone else's list
      } else if (sender != friend) {
        sender.sendMessage(ComponentUtil.translatable(
            "chestlock.friend.remove." + (success ? "success" : "fail.notFriend") + ".other",
            Map.of("player", PlayerUtil.getPlayerName(friend), "target", targetName)
        ));
        if (success) {
          PlayerUtil.sendMessageIfOnline(friend, () -> ComponentUtil.translatable(
              "chestlock.friend.remove.success.receiver", Map.of("player", targetName)
          ));
          PlayerUtil.sendMessageIfOnline(target, () -> ComponentUtil.translatable(
              "chestlock.friend.remove.success", Map.of("player", friendName)
          ));
        }
      // case 3: the sender is removing themselves from someone else's list
      } else {
        sender.sendMessage(ComponentUtil.translatable(
            "chestlock.friend.remove.success.receiver", Map.of("player", targetName)
        ));
        if (success) {
          PlayerUtil.sendMessageIfOnline(target, () -> ComponentUtil.translatable(
              "chestlock.friend.remove.success", Map.of("player", friendName)
          ));
        }
      }
    } else {
      sender.sendMessage(
          Component.translatable("chestlock.friend.remove.fail.notSelf" + (sender == target ? "" : ".other"))
      );
    }
    return SINGLE_SUCCESS;
  }

  public static int toggleAuto(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    Player player = context.getSource().getPlayerOrThrow();
    boolean on = ChestLock.getInstance().toggleAutoMode(player);
    player.sendMessage(Component.translatable("chestlock.autoLock." + (on ? "on" : "off")));
    return SINGLE_SUCCESS;
  }

  public static void register(Commands commands) {
    commands.register(Commands.literal("lock")
        .requires(source -> source.getSender().hasPermission("chestlock.lock"))
        .then(Commands.literal("remove")
            .executes(LockCommand::unlockContainer)
        )
        .then(Commands.literal("friend")
            .then(Commands.argument("player", OfflinePlayerArgumentType.offlinePlayer())
                .then(Commands.argument("target", OfflinePlayerArgumentType.offlinePlayer())
                    .requires(source -> source.getSender().hasPermission("chestlock.friend.others"))
                    .executes(context -> addFriend(
                        context,
                        OfflinePlayerArgumentType.getOfflinePlayer(context, "player"),
                        OfflinePlayerArgumentType.getOfflinePlayer(context, "target")
                    ))
                )
                .requires(source -> source.getSender().hasPermission("chestlock.friend"))
                .executes(context -> addFriend(
                    context,
                    OfflinePlayerArgumentType.getOfflinePlayer(context, "player"),
                    null
                ))
            )
        )
        .then(Commands.literal("unfriend")
            .then(Commands.argument("player", OfflinePlayerArgumentType.offlinePlayer())
                .then(Commands.argument("target", OfflinePlayerArgumentType.offlinePlayer())
                    .requires(source -> source.getSender().hasPermission("chestlock.friend.others"))
                    .executes(context -> removeFriend(
                        context,
                        OfflinePlayerArgumentType.getOfflinePlayer(context, "player"),
                        OfflinePlayerArgumentType.getOfflinePlayer(context, "target")
                    ))
                )
                .requires(source -> source.getSender().hasPermission("chestlock.friend"))
                .executes(context -> removeFriend(
                    context,
                    OfflinePlayerArgumentType.getOfflinePlayer(context, "player"),
                    null
                ))
            )
        )
        .then(Commands.literal("auto")
            .requires(source -> source.getSender().hasPermission("chestlock.lock.auto"))
            .executes(LockCommand::toggleAuto)
        )
        .executes(LockCommand::lockContainer)
        .build()
    );
  }

}
