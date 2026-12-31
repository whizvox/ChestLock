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
    Map<BlockLocation, LocksManager.LockedContainerEntry> lockedContainers = new HashMap<>();
    root.getAsJsonArray("lockedContainers").forEach(entryJson -> {
      JsonObject entryObj = entryJson.getAsJsonObject();
      BlockLocation loc = context.deserialize(entryObj.get("location"), BlockLocation.class);
      Set<UUID> whitelist = new ObjectArraySet<>();
      entryObj.getAsJsonArray("whitelist").forEach(playerId -> whitelist.add(UUID.fromString(playerId.getAsString())));
      var entry = new LocksManager.LockedContainerEntry(
          UUID.fromString(entryObj.get("owner").getAsString()),
          whitelist,
          context.deserialize(entryObj.get("when"), LocalDateTime.class)
      );
      lockedContainers.put(loc, entry);
    });
    Map<BlockLocation, BlockLocation> linkedContainers = new HashMap<>();
    root.getAsJsonArray("linkedContainers").forEach(entryJson -> {
      JsonObject entryObj = entryJson.getAsJsonObject();
      BlockLocation loc = context.deserialize(entryObj.get("location"), BlockLocation.class);
      BlockLocation link = context.deserialize(entryObj.get("link"), BlockLocation.class);
      linkedContainers.put(loc, link);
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
    return new LocksManager.Data(lockedContainers, linkedContainers, friends);
  }

  @Override
  public JsonElement serialize(LocksManager.Data src, Type typeOfSrc, JsonSerializationContext context) {
    JsonObject root = new JsonObject();
    JsonArray lockedContainersArr = new JsonArray();
    src.lockedContainers().forEach((location, entry) -> {
      JsonObject entryObj = new JsonObject();
      entryObj.add("location", context.serialize(location));
      entryObj.addProperty("owner", entry.owner().toString());
      JsonArray whitelistArr = new JsonArray();
      entry.whitelist().forEach(playerId -> whitelistArr.add(playerId.toString()));
      entryObj.add("whitelist", whitelistArr);
      entryObj.add("when", context.serialize(entry.when()));
      lockedContainersArr.add(entryObj);
    });
    root.add("lockedContainers", lockedContainersArr);
    JsonArray linkedContainersArr = new JsonArray();
    src.linkedContainers().forEach((loc, linkedLoc) -> {
      JsonObject linkObj = new JsonObject();
      linkObj.add("location", context.serialize(loc));
      linkObj.add("link", context.serialize(linkedLoc));
      linkedContainersArr.add(linkObj);
    });
    root.add("linkedContainers", linkedContainersArr);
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
