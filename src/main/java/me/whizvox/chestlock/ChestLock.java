package me.whizvox.chestlock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import me.whizvox.chestlock.command.ChestLockCommand;
import me.whizvox.chestlock.command.LockCommand;
import me.whizvox.chestlock.json.BlockLocationSerializer;
import me.whizvox.chestlock.json.LocalDateTimeSerializer;
import me.whizvox.chestlock.json.LocationSerializer;
import me.whizvox.chestlock.json.LocksManagerSerializer;
import me.whizvox.chestlock.util.BlockLocation;
import me.whizvox.chestlock.util.LogUtil;
import me.whizvox.chestlock.util.ReloadableMiniMessageTranslator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.KeyPattern;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@NotNullByDefault
public final class ChestLock extends JavaPlugin {

  private static final Locale DEFAULT_LOCALE = Locale.forLanguageTag("en-US");

  private final Gson gson = new GsonBuilder()
      .registerTypeAdapter(BlockLocation.class, new BlockLocationSerializer())
      .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeSerializer())
      .registerTypeAdapter(Location.class, new LocationSerializer())
      .registerTypeAdapter(LocksManager.Data.class, new LocksManagerSerializer())
      .setPrettyPrinting()
      .create();
  private final ReloadableMiniMessageTranslator translator = new ReloadableMiniMessageTranslator(
      key("main"),
      DEFAULT_LOCALE
  );
  private final LocksManager locksManager = new LocksManager();
  private String versionReleaseDateTime = "(unknown)";

  private @Nullable ScheduledTask saveLocksTask = null;
  private boolean isSaving = false;

  private Set<UUID> autoModeEnabled = new ObjectArraySet<>();

  private void reloadLanguageFiles() {
    getLogger().info("Reloading language files");
    translator.clear();
    // TODO fix issue where updating plugin with new translations will not update the pre-existing ones
    saveResource("lang/en-US.json", false);
    Path langDir = getDataPath().resolve("lang");
    AtomicInteger langFilesCount = new AtomicInteger();
    try (var walk = Files.walk(langDir, 1)) {
      walk
          .filter(path -> path.getFileName().toString().endsWith(".json"))
          .forEach(path -> {
            Locale locale;
            try {
              String fileName = path.getFileName().toString();
              locale = new Locale.Builder()
                  .setLanguageTag(fileName.substring(0, fileName.length() - 5))
                  .build();
            } catch (IllformedLocaleException e) {
              getLogger().log(LogUtil.warning(e, "Language file with invalid locale filename found at {0}", path));
              return;
            }
            try (var reader = new InputStreamReader(Files.newInputStream(path))) {
              JsonObject obj = gson.fromJson(reader, JsonObject.class);
              Map<String, String> translations = new Object2ObjectArrayMap<>();
              obj.entrySet().forEach(entry -> translations.put(entry.getKey(), entry.getValue().getAsString()));
              translator.registerAll(locale, translations);
              getLogger().log(LogUtil.info("Finished registering translations for {0}", locale));
              langFilesCount.getAndIncrement();
            } catch (IOException e) {
              getLogger().log(LogUtil.warning(e, "Could not read language file at {0}", path));
            }
          });
    } catch (IOException e) {
      getLogger().log(LogUtil.severe(e, "Could not walk through lang directory at {0}", langDir));
    }
    getLogger().log(LogUtil.info("Finished registering translations for {0} language(s)", langFilesCount));
  }

  private void saveLocks(boolean exceptionIfSaving) {
    if (exceptionIfSaving && isSaving) {
      throw new IllegalStateException("Could not save locks, as they're somehow still saving");
    }
    if (locksManager.isModified()) {
      locksManager.doConcurrently(() -> {
        isSaving = true;
        Path locksFile = getDataPath().resolve("locks.json");
        try (var writer = new OutputStreamWriter(Files.newOutputStream(locksFile))) {
          gson.toJson(locksManager.serialize(), writer);
          locksManager.markNotModified();
          getLogger().log(LogUtil.info("Locks file saved"));
        } catch (IOException e) {
          getLogger().log(LogUtil.warning(e, "Could not save locks file at {0}", locksFile));
        }
        isSaving = false;
      });
    }
  }

  private void loadLocks() {
    Path locksFile = getDataPath().resolve("locks.json");
    if (Files.exists(locksFile)) {
      try (var reader = new InputStreamReader(Files.newInputStream(locksFile))) {
        var data = gson.fromJson(reader, LocksManager.Data.class);
        locksManager.deserialize(data);
        getLogger().log(LogUtil.info("Loaded {0} locks", locksManager.getLockCount()));
      } catch (IOException e) {
        getLogger().log(LogUtil.severe(e, "Could not load locks file at {0}", locksFile));
      }
    }
    saveLocksTask = Bukkit.getAsyncScheduler().runAtFixedRate(this, _ -> saveLocks(true), 5, 5, TimeUnit.MINUTES);
  }

  public LocksManager getLocksManager() {
    return locksManager;
  }

  public String getVersionReleaseDateTime() {
    return versionReleaseDateTime;
  }

  public boolean hasAutoModeEnabled(Player player) {
    return autoModeEnabled.contains(player.getUniqueId());
  }

  public void reload() {
    reloadLanguageFiles();
    getLogger().info("Reload complete");
  }

  public boolean toggleAutoMode(Player player) {
    if (!autoModeEnabled.remove(player.getUniqueId())) {
      autoModeEnabled.add(player.getUniqueId());
      return true;
    }
    return false;
  }

  @Override
  public void onEnable() {
    try (var reader = getTextResource("version_release.txt")) {
      versionReleaseDateTime = Objects.requireNonNull(reader).readAllAsString();
    } catch (IOException e) {
      getLogger().log(LogUtil.warning(e, "Could not determine plugin version release datetime"));
    }
    reload();
    GlobalTranslator.translator().addSource(translator);
    loadLocks();
    getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
      Commands commands = event.registrar();
      ChestLockCommand.register(commands);
      LockCommand.register(commands);
    });
    getServer().getPluginManager().registerEvents(new ChestLockEventListeners(), this);
  }

  @Override
  public void onDisable() {
    saveLocks(false);
    if (saveLocksTask != null) {
      saveLocksTask.cancel();
      saveLocksTask = null;
    }
  }

  private @Nullable static ChestLock instance = null;

  public static ChestLock getInstance() {
    if (instance != null) {
      return instance;
    }
    instance = (ChestLock) Bukkit.getPluginManager().getPlugin("ChestLock");
    if (instance == null) {
      throw new IllegalStateException("Could not assign plugin instance singleton as it could not find itself");
    }
    return instance;
  }

  public static Key key(@KeyPattern.Value String path) {
    return Key.key("chestlock", path);
  }

}
