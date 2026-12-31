package me.whizvox.chestlock.json;

import com.google.gson.*;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.lang.reflect.Type;

public class LocationSerializer implements JsonSerializer<Location>, JsonDeserializer<Location> {

  @SuppressWarnings("PatternValidation")
  @Override
  public Location deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
    JsonObject root = json.getAsJsonObject();
    double x = root.get("x").getAsDouble();
    double y = root.get("y").getAsDouble();
    double z = root.get("z").getAsDouble();
    float yaw = root.get("yaw").getAsFloat();
    float pitch = root.get("pitch").getAsFloat();
    String worldName = root.get("world").getAsString();
    World world = Bukkit.getWorld(Key.key(worldName));
    return new Location(world, x, y, z, yaw, pitch);
  }

  @Override
  public JsonElement serialize(Location src, Type typeOfSrc, JsonSerializationContext context) {
    JsonObject root = new JsonObject();
    root.addProperty("x", src.x());
    root.addProperty("y", src.y());
    root.addProperty("z", src.z());
    root.addProperty("yaw", src.getYaw());
    root.addProperty("pitch", src.getPitch());
    root.addProperty("world", src.getWorld().getKey().toString());
    return root;
  }

}
