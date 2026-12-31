package me.whizvox.chestlock.json;

import com.google.gson.*;
import me.whizvox.chestlock.util.BlockLocation;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.lang.reflect.Type;

public class BlockLocationSerializer implements JsonSerializer<BlockLocation>, JsonDeserializer<BlockLocation> {

  @SuppressWarnings("PatternValidation")
  @Override
  public BlockLocation deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
    JsonObject root = json.getAsJsonObject();
    int x = root.get("x").getAsInt();
    int y = root.get("y").getAsInt();
    int z = root.get("z").getAsInt();
    String worldName = root.get("world").getAsString();
    World world = Bukkit.getWorld(Key.key(worldName));
    return new BlockLocation(x, y, z, world);
  }

  @Override
  public JsonElement serialize(BlockLocation src, Type typeOfSrc, JsonSerializationContext context) {
    JsonObject root = new JsonObject();
    root.addProperty("x", src.x());
    root.addProperty("y", src.y());
    root.addProperty("z", src.z());
    root.addProperty("world", src.getWorld().getKey().toString());
    return root;
  }

}
