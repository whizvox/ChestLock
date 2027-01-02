package me.whizvox.chestlock;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.LogUtil;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.DoubleChestInventory;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Supplier;

@NotNullByDefault
public class LocksManager {

  private final Map<BlockLocation, Lock> locks;
  private final Map<UUID, Set<UUID>> friends;
  private final Map<UUID, Map<BlockLocation, Lock>> playerLookup;

  private boolean modified;

  public LocksManager() {
    locks = new Object2ObjectOpenHashMap<>();
    friends = new Object2ObjectOpenHashMap<>();
    playerLookup = new Object2ObjectOpenHashMap<>();
    modified = false;
  }

  private BlockLocation getContainerLocation(BlockState blockState) {
    if (!(blockState instanceof Chest chest) || !(chest.getInventory() instanceof DoubleChestInventory inv)) {
      return BlockLocation.of(blockState.getLocation());
    }
    return BlockLocation.of(inv.getLeftSide().getLocation());
  }

  private void markModified() {
    modified = true;
  }

  public int getLockCount() {
    return locks.size();
  }

  public boolean isModified() {
    return modified;
  }

  public Optional<Lock> get(BlockState blockState) {
    if (blockState instanceof Container container) {
      return get(getContainerLocation(container));
    }
    return Optional.empty();
  }

  /**
   * Retrieves a lock according to its location, if it exists there.
   * <br>
   * <b>Note:</b> This should only be used if you don't have access to the actual {@link Block}. This is important
   * specifically because of double chests, since only the left side is "locked". This could result in an edge case
   * where a player needs to access a lock in a chunk that is not loaded and happens to hit the right side of a locked
   * double chest, which would erroneously return empty.
   * @param location The location of the lock
   * @return An optional containing the corresponding lock, or empty if there isn't one
   * @see #get(BlockState)
   */
  public Optional<Lock> get(BlockLocation location) {
    return Optional.ofNullable(locks.get(location));
  }

  public boolean isFriend(UUID owner, UUID player) {
    return friends.getOrDefault(owner, Set.of()).contains(player);
  }

  public Data serialize() {
    return new Data(
        Collections.unmodifiableMap(locks),
        Collections.unmodifiableMap(friends)
    );
  }

  public AccessResult canAccess(Player player, BlockState blockState) {
    UUID playerId = player.getUniqueId();
    return get(blockState)
        .map(entry -> {
          boolean allow = entry.owner.equals(playerId) || entry.whitelist.contains(playerId) ||
              isFriend(entry.owner, playerId);
          return new AccessResult(allow, Optional.of(entry));
        })
        .orElse(new AccessResult(true, Optional.empty()));
  }

  public void markNotModified() {
    modified = false;
  }

  public <T> T computeConcurrently(Supplier<T> supplier) {
    synchronized (this) {
      return supplier.get();
    }
  }

  public void doConcurrently(Runnable runnable) {
    computeConcurrently(() -> {
      runnable.run();
      return 0;
    });
  }

  public void deserialize(Data data) {
    doConcurrently(() -> {
      locks.clear();
      friends.clear();
      playerLookup.clear();
      data.locks.forEach((loc, entry) ->
          locks.put(loc, new Lock(entry.owner, new ObjectOpenHashSet<>(entry.whitelist), entry.when))
      );
      data.friends.forEach((playerId, friendIds) -> friends.put(playerId, new ObjectOpenHashSet<>(friendIds)));
      locks.forEach((loc, entry) ->
          playerLookup.computeIfAbsent(entry.owner, _ -> new Object2ObjectOpenHashMap<>()).put(loc, entry)
      );
      markModified();
    });
  }

  public LockResult lock(Player player, BlockState blockState) {
    return computeConcurrently(() -> {
      var location = getContainerLocation(blockState);
      Lock otherLock = locks.get(location);
      if (otherLock == null) {
        Lock lock = new Lock(player.getUniqueId(), new ObjectOpenHashSet<>(), LocalDateTime.now(ZoneOffset.UTC));
        doConcurrently(() -> {
          locks.put(location, lock);
        });
        ChestLock.getInstance().getLogger().log(LogUtil.info("Attached lock to container: player={0} ({1}), location={2}", player.getName(), player.getUniqueId(), location));
        markModified();
        return new LockResult(true, lock);
      }
      return new LockResult(false, otherLock);
    });
  }

  /**
   * Attempt to unlock a container
   * @param blockState The container to unlock
   * @return An optional which contains the old lock if successfully removed, otherwise will be empty if no lock was on
   * the specified container
   */
  public Optional<Lock> unlock(BlockState blockState) {
    return computeConcurrently(() -> {
      BlockLocation location = getContainerLocation(blockState);
      Lock removedLock = locks.remove(location);
      if (removedLock != null) {
        ChestLock.getInstance().getLogger().log(LogUtil.info("Removed lock at {0}", location));
        return Optional.of(removedLock);
      }
      return Optional.empty();
    });
  }

  /**
   * Moves the location of a lock. This should only be used when a double chest is formed and the left side is the
   * newly-placed block.
   * @param oldLocation The previous location of the lock
   * @param newLocation The updated location of the lock
   * @return {@link MoveResult#SUCCESS} if successful, {@link MoveResult#NOT_FOUND} if no lock was found at
   * <code>oldLocation</code>, or {@link MoveResult#CONFLICT} if a lock already exists at <code>newLocation</code>
   */
  public MoveResult moveLock(BlockLocation oldLocation, BlockLocation newLocation) {
    Lock lock = locks.get(oldLocation);
    if (lock != null) {
      if (locks.putIfAbsent(newLocation, lock) == null) {
        locks.remove(oldLocation);
        ChestLock.getInstance().getLogger().log(LogUtil.info("Moved lock from {0} to {1}", oldLocation, newLocation));
        return MoveResult.SUCCESS;
      }
      return MoveResult.CONFLICT;
    }
    return MoveResult.NOT_FOUND;
  }

  public boolean addFriend(UUID target, UUID friend) {
    return friends.computeIfAbsent(target, _ -> new ObjectOpenHashSet<>()).add(friend);
  }

  public boolean removeFriend(UUID target, UUID friend) {
    Set<UUID> playerFriends = this.friends.get(target);
    if (playerFriends != null) {
      return playerFriends.remove(friend);
    }
    return false;
  }

  public record Lock(UUID owner,
                     Set<UUID> whitelist,
                     LocalDateTime when) {
  }

  public record LockResult(boolean success,
                           Lock lock) {
  }

  public record AccessResult(boolean access,
                             Optional<Lock> lock) {
  }

  public enum MoveResult {
    /** Move was successful */
    SUCCESS,
    /** There was no lock at the previous location */
    NOT_FOUND,
    /** There was already a lock at the updated location */
    CONFLICT
  }

  public record Data(Map<BlockLocation, Lock> locks,
                     Map<UUID, Set<UUID>> friends) {
  }

}
