package me.whizvox.chestlock.json;

import com.google.gson.*;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import me.whizvox.chestlock.LocksManager;
import me.whizvox.chestlock.util.BlockLocation;

import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class LocksManagerSerializer implements JsonSerializer<LocksManager.Data>, JsonDeserializer<LocksManager.Data> {

  @Override
  public LocksManager.Data deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
    JsonObject root = json.getAsJsonObject();
    Map<BlockLocation, LocksManager.Lock> lockedContainers = new HashMap<>();
    root.getAsJsonArray("locks").forEach(entryJson -> {
      JsonObject lockObj = entryJson.getAsJsonObject();
      BlockLocation loc = context.deserialize(lockObj.get("location"), BlockLocation.class);
      Set<UUID> whitelist = new ObjectArraySet<>();
      if (lockObj.has("whitelist")) {
        lockObj.getAsJsonArray("whitelist").forEach(playerId -> whitelist.add(UUID.fromString(playerId.getAsString())));
      }
      var lock = new LocksManager.Lock(
          UUID.fromString(lockObj.get("owner").getAsString()),
          whitelist,
          context.deserialize(lockObj.get("when"), LocalDateTime.class)
      );
      lockedContainers.put(loc, lock);
    });
    Map<UUID, Set<UUID>> friends = new HashMap<>();
    root.getAsJsonArray("friends").forEach(entryJson -> {
      JsonObject entryObj = entryJson.getAsJsonObject();
      UUID playerId = UUID.fromString(entryObj.get("player").getAsString());
      Set<UUID> playerFriends = new ObjectArraySet<>();
      entryObj.getAsJsonArray("friends").forEach(friendIdJson ->
          playerFriends.add(UUID.fromString(friendIdJson.getAsString()))
      );
      friends.put(playerId, playerFriends);
    });
    return new LocksManager.Data(lockedContainers, friends);
  }

  @Override
  public JsonElement serialize(LocksManager.Data src, Type typeOfSrc, JsonSerializationContext context) {
    JsonObject root = new JsonObject();
    JsonArray lockedContainersArr = new JsonArray();
    src.locks().forEach((location, lock) -> {
      JsonObject lockObj = new JsonObject();
      lockObj.add("location", context.serialize(location));
      lockObj.addProperty("owner", lock.owner().toString());
      if (!lock.whitelist().isEmpty()) {
        JsonArray whitelistArr = new JsonArray();
        lock.whitelist().forEach(playerId -> whitelistArr.add(playerId.toString()));
        lockObj.add("whitelist", whitelistArr);
      }
      lockObj.add("when", context.serialize(lock.when()));
      lockedContainersArr.add(lockObj);
    });
    root.add("locks", lockedContainersArr);
    JsonArray friendsArr = new JsonArray();
    src.friends().forEach((playerId, friendIds) -> {
      JsonObject friendObj = new JsonObject();
      friendObj.addProperty("player", playerId.toString());
      JsonArray playerFriendsArr = new JsonArray();
      friendIds.forEach(friendId -> playerFriendsArr.add(friendId.toString()));
      friendObj.add("friends", playerFriendsArr);
      friendsArr.add(friendObj);
    });
    root.add("friends", friendsArr);
    return root;
  }

}
