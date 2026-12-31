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
  private final Map<BlockLocation, BlockLocation> reverseLinkedContainers;

  private boolean modified;

  public LocksManager() {
    lockedContainers = new Object2ObjectOpenHashMap<>();
    linkedContainers = new Object2ObjectOpenHashMap<>();
    friends = new Object2ObjectOpenHashMap<>();
    playerLookupMap = new Object2ObjectOpenHashMap<>();
    reverseLinkedContainers = new Object2ObjectOpenHashMap<>();
    modified = false;
  }

  private void markModified() {
    modified = true;
  }

  private LockResult actuallyLock(Player player, Container container, @Nullable BlockLocation linkedLocation) {
    var loc = BlockLocation.of(container.getLocation());
    LockedContainerEntry otherEntry = lockedContainers.get(loc);
    BlockLocation link = linkedContainers.get(loc);
    if (otherEntry == null && link != null) {
      otherEntry = lockedContainers.get(link);
      if (otherEntry == null) {
        ChestLock.getInstance().getLogger().log(LogUtil.warning(null, "Found a missing link at {0} to {1}. Will delete now.", loc, link));
        linkedContainers.remove(loc);
        reverseLinkedContainers.remove(link);
      }
    }
    if (otherEntry == null) {
      var entry = new LockedContainerEntry(player.getUniqueId(), new ArrayList<>(), LocalDateTime.now(ZoneOffset.UTC));
      doConcurrently(() -> {
        lockedContainers.put(loc, entry);
        if (linkedLocation == null) {
          ChestLock.getInstance().getLogger().log(LogUtil.info("Attached lock to container: player={0} ({1}), location={2}", player.getName(), player.getUniqueId(), loc));
        } else {
          linkedContainers.put(linkedLocation, loc);
          reverseLinkedContainers.put(loc, linkedLocation);
          ChestLock.getInstance().getLogger().log(LogUtil.info("Attached lock to container with link: player={0} ({1}), location={2}, link={3}", player.getName(), player.getUniqueId(), loc, linkedLocation));
        }
        markModified();
      });
      return new LockResult(true, entry);
    }
    return new LockResult(false, otherEntry);
  }

  public int getLockCount() {
    return lockedContainers.size();
  }

  public boolean isModified() {
    return modified;
  }

  public Optional<LockedContainerEntry> get(BlockLocation loc) {
    LockedContainerEntry entry = lockedContainers.get(loc);
    BlockLocation link;
    if (entry == null) {
      link = linkedContainers.get(loc);
      if (link == null) {
        return Optional.empty();
      }
      entry = lockedContainers.get(link);
      if (entry != null) {
        return Optional.of(entry);
      }
      ChestLock.getInstance().getLogger().log(LogUtil.warning(null, "Found a missing link at {0} to {1}. Will delete now.", loc, link));
      linkedContainers.remove(loc);
      reverseLinkedContainers.remove(link);
      return Optional.empty();
    }
    return Optional.of(entry);
  }

  public boolean isFriend(UUID owner, UUID player) {
    return friends.getOrDefault(owner, List.of()).contains(player);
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
    linkedContainers.forEach((loc, link) -> reverseLinkedContainers.put(link, loc));
    data.friends.forEach((playerId, friendIds) -> friends.put(playerId, new ArrayList<>(friendIds)));
    lockedContainers.forEach((loc, entry) ->
        playerLookupMap.computeIfAbsent(entry.owner, _ -> new Object2ObjectOpenHashMap<>()).put(loc, entry)
    );
    markModified();
  }

  public LockResult lock(Player player, Container container) {
    if (!(container instanceof Chest chest) || !(chest.getInventory() instanceof DoubleChestInventory inv)) {
      return actuallyLock(player, container, null);
    }
    Container con1 = Objects.requireNonNull((Container) inv.getLeftSide().getHolder());
    Container con2 = Objects.requireNonNull((Container) inv.getRightSide().getHolder());
    return actuallyLock(player, con1, BlockLocation.of(con2.getLocation()));
  }

  public Optional<LockedContainerEntry> unlock(BlockLocation location) {
    LockedContainerEntry entry = lockedContainers.get(location);
    BlockLocation link;
    if (entry == null) {
      link = linkedContainers.get(location);
      if (link == null) {
        return Optional.empty();
      }
      entry = lockedContainers.get(link);
      if (entry == null) {
        ChestLock.getInstance().getLogger().log(LogUtil.warning(null, "Found a missing link at {0} to {1}. Will delete now.", location, link));
        linkedContainers.remove(location);
        reverseLinkedContainers.remove(link);
        return Optional.empty();
      } else {
        BlockLocation temp = link;
        link = location;
        location = temp;
      }
    } else {
      // this one line is the only reason why this map exists, otherwise would necessitate a linear search
      link = reverseLinkedContainers.get(location);
    }
    lockedContainers.remove(location);
    linkedContainers.remove(link);
    reverseLinkedContainers.remove(location);
    return Optional.of(entry);
  }

  public record LockedContainerEntry(UUID owner,
                                     List<UUID> whitelist,
                                     LocalDateTime when) {
  }

  public record LockResult(boolean success,
                           LockedContainerEntry entry) {
  }

  public record Data(Map<BlockLocation, LockedContainerEntry> lockedContainers,
                     Map<BlockLocation, BlockLocation> linkedContainers,
                     Map<UUID, List<UUID>> friends) {
  }

}
