package me.whizvox.chestlock.util;

import org.bukkit.block.Container;
import org.bukkit.entity.Player;

import java.util.Optional;

public class WorldUtil {

  public static Optional<Container> getPlayerLookingAtContainer(Player player) {
    var hit = player.rayTraceBlocks(5.0);
    if (hit != null && hit.getHitBlock() != null && hit.getHitBlock().getState() instanceof Container container) {
      return Optional.of(container);
    }
    return Optional.empty();
  }

}
