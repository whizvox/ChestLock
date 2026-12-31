package me.whizvox.chestlock;

import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.ComponentUtil;
import me.whizvox.chestlock.util.PlayerUtil;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;

import java.util.Map;

public class ChestLockEventListeners implements Listener {

  private static <T extends Cancellable> void attemptAccess(T event, Player player, BlockLocation loc) {
    if (!player.hasPermission("chestlock.bypass")) {
      var result = ChestLock.getInstance().getLocksManager().canAccess(player, loc);
      if (!result.access()) {
        player.sendMessage(ComponentUtil.translatable(
            "chestlock.container.denied",
            Map.of("player", PlayerUtil.getPlayerName(result.entry().orElseThrow().owner()))
        ));
        event.setCancelled(true);
      }
    }
  }

  @EventHandler
  public void onOpenInventory(InventoryOpenEvent event) {
    if (event.getPlayer() instanceof Player player && event.getInventory().getHolder() instanceof Container container) {
      var loc = BlockLocation.of(container.getLocation());
      attemptAccess(event, player, loc);
    }
  }

  @EventHandler
  public void onBreakBlock(BlockBreakEvent event) {
    if (event.getBlock().getState() instanceof Container container) {
      var loc = BlockLocation.of(container.getLocation());
      attemptAccess(event, event.getPlayer(), loc);
    }
  }

}
