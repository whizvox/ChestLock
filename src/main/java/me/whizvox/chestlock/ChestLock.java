package me.whizvox.chestlock;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import me.whizvox.chestlock.command.ChestLockCommand;
import me.whizvox.chestlock.util.ReloadableMiniMessageTranslator;
import me.whizvox.chestlock.util.LogUtil;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.KeyPattern;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IllformedLocaleException;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

@NotNullByDefault
public final class ChestLock extends JavaPlugin {

  private static final Locale DEFAULT_LOCALE = Locale.forLanguageTag("en-US");

  private final Gson gson = new Gson();
  private final ReloadableMiniMessageTranslator translator = new ReloadableMiniMessageTranslator(
      key("main"),
      DEFAULT_LOCALE
  );
  private String versionReleaseDateTime = "(unknown)";

  private void reloadLanguageFiles() {
    getLogger().info("Reloading language files");
    translator.clear();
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

  public void reload() {
    getLogger().info("Reloading plugin");
    reloadLanguageFiles();
    getLogger().info("Reload complete");
  }

  public String getVersionReleaseDateTime() {
    return versionReleaseDateTime;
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
    getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
        ChestLockCommand.register(event.registrar())
    );
  }

  @Override
  public void onDisable() {
    // Plugin shutdown logic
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
