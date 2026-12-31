package me.whizvox.chestlock.util;

import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record BlockLocation(int x, int y, int z, Key world) {

  public BlockLocation(int x, int y, int z, World world) {
    this(x, y, z, world.getKey());
  }

  public BlockLocation(Location loc) {
    this(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), loc.getWorld().getKey());
  }

  public World getWorld() {
    return Bukkit.getWorld(world);
  }

  public Location toLocation() {
    return new Location(getWorld(), x, y, z);
  }

  public static BlockLocation of(Location loc) {
    return new BlockLocation(loc);
  }

}
