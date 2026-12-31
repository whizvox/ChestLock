package me.whizvox.chestlock.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Supplier;

public class PlayerUtil {

  public static Component getPlayerName(OfflinePlayer offlinePlayer) {
    if (offlinePlayer instanceof Player player) {
      return player.displayName();
    }
    if (offlinePlayer.getName() != null) {
      return Component.text(offlinePlayer.getName());
    }
    return Component.text(offlinePlayer.getUniqueId().toString()).color(NamedTextColor.DARK_RED);
  }

  public static Component getPlayerName(UUID id) {
    Player player = Bukkit.getPlayer(id);
    if (player != null) {
      return player.displayName();
    }
    OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(id);
    if (offlinePlayer.getName() != null) {
      return Component.text(offlinePlayer.getName());
    }
    return Component.text(id.toString()).color(NamedTextColor.DARK_RED);
  }

  public static void sendMessageIfOnline(OfflinePlayer offlinePlayer, Supplier<Component> componentSupplier) {
    if (offlinePlayer instanceof Player player) {
      player.sendMessage(componentSupplier.get());
    }
  }

}
