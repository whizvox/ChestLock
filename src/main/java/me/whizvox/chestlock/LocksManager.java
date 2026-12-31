package me.whizvox.chestlock;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.LogUtil;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.DoubleChestInventory;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

@NotNullByDefault
public class LocksManager {

  private final Map<BlockLocation, LockedContainerEntry> lockedContainers;
  private final Map<BlockLocation, BlockLocation> linkedContainers;
  private final Map<UUID, List<UUID>> friends;
  private final Map<UUID, Map<BlockLocation, LockedContainerEntry>> playerLookupMap;

  private boolean modified;

  public LocksManager() {
    lockedContainers = new Object2ObjectOpenHashMap<>();
    linkedContainers = new Object2ObjectOpenHashMap<>();
    friends = new Object2ObjectOpenHashMap<>();
    playerLookupMap = new Object2ObjectOpenHashMap<>();
    modified = false;
  }

  private void markModified() {
    modified = true;
  }

  private boolean actuallyLock(Player player, Container container, @Nullable BlockLocation linkedLocation) {
    var loc = BlockLocation.of(container.getLocation());
    if (!lockedContainers.containsKey(loc) && !linkedContainers.containsKey(loc)) {
      var entry = new LockedContainerEntry(player.getUniqueId(), new ArrayList<>(), LocalDateTime.now(ZoneOffset.UTC));
      doConcurrently(() -> {
        lockedContainers.put(loc, entry);
        if (linkedLocation == null) {
          ChestLock.getInstance().getLogger().log(LogUtil.info("Attached lock to container: player={0} ({1}), location={2}", player.getName(), player.getUniqueId(), loc));
        } else {
          linkedContainers.put(linkedLocation, loc);
          ChestLock.getInstance().getLogger().log(LogUtil.info("Attached lock to container with link: player={0} ({1}), location={2}, link={3}", player.getName(), player.getUniqueId(), loc, linkedLocation));
        }
        markModified();
      });
      return true;
    }
    return false;
  }

  public int getLockCount() {
    return lockedContainers.size();
  }

  public boolean isModified() {
    return modified;
  }

  public Data serialize() {
    return new Data(
        Collections.unmodifiableMap(lockedContainers),
        Collections.unmodifiableMap(linkedContainers),
        Collections.unmodifiableMap(friends)
    );
  }

  public void markNotModified() {
    modified = false;
  }

  public void doConcurrently(Runnable runnable) {
    synchronized (this) {
      runnable.run();
    }
  }

  public void deserialize(Data data) {
    lockedContainers.clear();
    linkedContainers.clear();
    friends.clear();
    playerLookupMap.clear();
    data.lockedContainers.forEach((loc, entry) ->
        lockedContainers.put(loc, new LockedContainerEntry(entry.owner, new ArrayList<>(entry.whitelist), entry.when))
    );
    linkedContainers.putAll(data.linkedContainers);
    data.friends.forEach((playerId, friendIds) -> friends.put(playerId, new ArrayList<>(friendIds)));
    lockedContainers.forEach((loc, entry) ->
        playerLookupMap.computeIfAbsent(entry.owner, _ -> new Object2ObjectOpenHashMap<>()).put(loc, entry)
    );
    markModified();
  }

  public boolean lock(Player player, Container container) {
    if (!(container instanceof Chest chest) || !(chest.getInventory() instanceof DoubleChestInventory inv)) {
      return actuallyLock(player, container, null);
    }
    Container con1 = Objects.requireNonNull((Container) inv.getLeftSide().getHolder());
    Container con2 = Objects.requireNonNull((Container) inv.getRightSide().getHolder());
    return actuallyLock(player, con1, BlockLocation.of(con2.getLocation()));
  }

  public record LockedContainerEntry(UUID owner,
                                     List<UUID> whitelist,
                                     LocalDateTime when) {
  }

  public record Data(Map<BlockLocation, LockedContainerEntry> lockedContainers,
                     Map<BlockLocation, BlockLocation> linkedContainers,
                     Map<UUID, List<UUID>> friends) {
  }

}
