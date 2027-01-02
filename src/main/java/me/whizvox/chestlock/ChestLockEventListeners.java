package me.whizvox.chestlock;

import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.ComponentUtil;
import me.whizvox.chestlock.util.LogUtil;
import me.whizvox.chestlock.util.PlayerUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.DoubleChestInventory;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.Objects;

public class ChestLockEventListeners implements Listener {

  private static <T extends Cancellable> void attemptAccess(T event, Player player, Container container, Runnable onAccessAllowed) {
    if (!player.hasPermission("chestlock.bypass")) {
      var result = ChestLock.getInstance().getLocksManager().canAccess(player, container);
      if (!result.access()) {
        player.sendMessage(ComponentUtil.translatable(
            "chestlock.container.denied",
            Map.of("player", PlayerUtil.getPlayerName(result.lock().orElseThrow().owner()))
        ));
        event.setCancelled(true);
        return;
      }
    }
    onAccessAllowed.run();
  }

  @EventHandler
  public void onOpenInventory(InventoryOpenEvent event) {
    if (event.getPlayer() instanceof Player player && event.getInventory().getHolder() instanceof Container container) {
      attemptAccess(event, player, container, () -> {});
    }
  }

  @EventHandler
  public void onBreakBlock(BlockBreakEvent event) {
    ChestLock plugin = ChestLock.getInstance();
    if (event.getBlock().getState() instanceof Container container) {
      attemptAccess(event, event.getPlayer(), container, () -> {
        if (!(container.getInventory() instanceof DoubleChestInventory doubleChestInv)) {
          plugin.getLocksManager().unlock(container).ifPresent(entry -> {
            if (entry.owner().equals(event.getPlayer().getUniqueId())) {
              event.getPlayer().sendMessage(Component.translatable("chestlock.container.break"));
            } else {
              event.getPlayer().sendMessage(ComponentUtil.translatable(
                  "chestlock.container.break.other",
                  Map.of("player", PlayerUtil.getPlayerName(entry.owner()))
              ));
            }
          });
        } else {
          /* Special logic for breaking one half of a double chest:
          If broken block is one half of a double chest:
            Find the other half
            If the broken block is the left side:
                Move the lock to the right side
            (do nothing otherwise) */
          Container otherHalf;
          Container left = Objects.requireNonNull((Container) doubleChestInv.getLeftSide().getHolder());
          Container right = Objects.requireNonNull((Container) doubleChestInv.getRightSide().getHolder());
          if (container.getLocation().equals(left.getLocation())) {
            otherHalf = right;
          } else {
            otherHalf = left;
          }
          if (otherHalf == right) {
            BlockLocation leftLoc = BlockLocation.of(left.getLocation());
            BlockLocation rightLoc = BlockLocation.of(right.getLocation());
            var result = plugin.getLocksManager().moveLock(leftLoc, rightLoc);
            if (result == LocksManager.MoveResult.CONFLICT) {
              plugin.getLogger().log(LogUtil.warning(null, "Could not move lock, there's already one there: old={0}, new={0}", rightLoc, leftLoc));
            } // the NOT_FOUND conditional will trigger if there was no lock there at all
          }
        }
      });
    }
  }

  @EventHandler
  public void onPlaceBlock(BlockPlaceEvent event) {
    var plugin = ChestLock.getInstance();
    Player player = event.getPlayer();
    if (event.getBlock().getState() instanceof Container container) {
      // can't use the same logic as in #onBreakBlock, as the DoubleChestInventory has not been formed yet
      if (container.getBlockData() instanceof Chest chest && chest.getType() != Chest.Type.SINGLE) {
        /* Special procedure for double chests:
        Check if there's a lock on the other side
        If there's no lock:
            If auto lock is on:
                Find the left side and lock it
        Else:
            If the player is the owner:
                If placed block is left side:
                    Move lock to left side
                (do nothing if placed block is right side)
            Else:
                Cancel the event */
        // where the other half is according to the chest's facing direction. which is fine, except
        // DoubleChestInventory#getLeftSide() and #getRightSide() return the inverse of this! why?????? so we keep
        // consistency with that logic instead.
        boolean isLeft = chest.getType() == Chest.Type.RIGHT;
        Vector offset = switch (chest.getFacing()) {
          case NORTH -> new Vector(1, 0, 0);
          case EAST -> new Vector(0, 0, 1);
          case SOUTH -> new Vector(-1, 0, 0);
          case WEST -> new Vector(0, 0, -1);
          default -> throw new IllegalStateException("Chest facing direction is impossible: location=%s, facing=%s".formatted(container.getLocation(), chest.getFacing()));
        };
        if (isLeft) {
          offset.multiply(-1);
        }
        BlockState otherHalf = container.getWorld().getBlockState(container.getLocation().clone().add(offset));
        plugin.getLocksManager().get(otherHalf).ifPresentOrElse(lock -> {
          if (lock.owner().equals(player.getUniqueId())) {
            if (isLeft) {
              BlockLocation leftLoc = BlockLocation.of(container.getLocation());
              BlockLocation rightLoc = BlockLocation.of(otherHalf.getLocation());
              var result = plugin.getLocksManager().moveLock(rightLoc, leftLoc);
              if (result == LocksManager.MoveResult.CONFLICT) {
                plugin.getLogger().log(LogUtil.warning(null, "Could not move lock, there's already one there: old={0}, new={0}", rightLoc, leftLoc));
              } else if (result == LocksManager.MoveResult.NOT_FOUND) {
                plugin.getLogger().log(LogUtil.warning(null, "Could not move lock, somehow could not find it: old={0}, new={0}", rightLoc, leftLoc));
              }
            }
          } else {
            event.setCancelled(true);
            player.sendMessage(ComponentUtil.translatable(
                "chestlock.container.denied",
                Map.of("player", PlayerUtil.getPlayerName(lock.owner()))
            ));
          }
        }, () -> {
          if (plugin.hasAutoModeEnabled(player)) {
            plugin.getLocksManager().lock(player, isLeft ? container : otherHalf);
            player.sendMessage(Component.translatable("chestlock.container.lock.success"));
          }
        });
      } else if (plugin.hasAutoModeEnabled(player)) {
        plugin.getLocksManager().lock(player, container);
        player.sendMessage(Component.translatable("chestlock.container.lock.success"));
      }
    }
  }

}
