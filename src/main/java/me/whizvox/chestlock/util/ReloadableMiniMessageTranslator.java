package me.whizvox.chestlock.util;

import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslator;
import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

@NotNullByDefault
public class ReloadableMiniMessageTranslator extends MiniMessageTranslator {

  /** The name of this translator */
  private final Key name;

  /** The store for all registered translations */
  private final Map<Locale, Map<String, String>> translations;

  /** The locale to use if a client is requesting a translation for a language that is not registered */
  private Locale fallbackLocale;

  /** Easy-to-access store of translations corresponding to the fallback locale */
  private Map<String, String> fallbackTranslations;

  /** Flag to keep track of whether {@link #fallbackTranslations} has been initialized */
  private boolean isFallbackInitialized;

  public ReloadableMiniMessageTranslator(Key name, Locale fallbackLocale) {
    this.name = name;
    this.fallbackLocale = fallbackLocale;
    fallbackTranslations = Map.of();
    translations = new Object2ObjectArrayMap<>();
    isFallbackInitialized = false;
  }

  private Map<String, String> getTranslations(Locale locale) {
    var tl = translations.get(locale);
    if (tl != null) {
      return tl;
    }
    tl = translations.get(Locale.of(locale.getLanguage()));
    if (tl != null) {
      return tl;
    }
    if (!isFallbackInitialized) {
      setFallbackLocale(fallbackLocale);
    }
    return fallbackTranslations;
  }

  public Locale getFallbackLocale() {
    return fallbackLocale;
  }

  public void setFallbackLocale(Locale fallbackLocale) {
    this.fallbackLocale = fallbackLocale;
    fallbackTranslations = translations.get(fallbackLocale);
    if (fallbackTranslations != null) {
      isFallbackInitialized = true;
    } else {
      fallbackTranslations = Map.of();
      isFallbackInitialized = false;
    }
  }

  public void register(Locale locale, String key, String translation) {
    translations.computeIfAbsent(locale, _ -> new Object2ObjectOpenHashMap<>()).put(key, translation);
  }

  public void registerAll(Locale locale, Map<String, String> translations) {
    this.translations.computeIfAbsent(locale, _ -> new Object2ObjectOpenHashMap<>()).putAll(translations);
  }

  public void clear() {
    translations.clear();
    fallbackTranslations = Map.of();
    isFallbackInitialized = false;
  }

  @Override
  protected @Nullable String getMiniMessageString(String key, Locale locale) {
    return getTranslations(locale).get(key);
  }

  @Override
  public Key name() {
    return name;
  }

}
