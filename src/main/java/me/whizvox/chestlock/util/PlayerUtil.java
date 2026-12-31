package me.whizvox.chestlock.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.UUID;

public class PlayerUtil {

  public static Component getPlayerName(UUID id) {
    Player player = Bukkit.getPlayer(id);
    if (player != null) {
      return player.displayName();
    }
    OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(id);
    if (offlinePlayer.getName() != null) {
      return Component.text(offlinePlayer.getName());
    }
    return Component.text(id.toString()).color(NamedTextColor.RED);
  }

}
