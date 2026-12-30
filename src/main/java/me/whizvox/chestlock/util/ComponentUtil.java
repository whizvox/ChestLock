package me.whizvox.chestlock.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@NotNullByDefault
public class ComponentUtil {

  @SuppressWarnings("PatternValidation")
  public static TranslatableComponent translatable(String key, Map<String, Object> arguments, boolean includePrefix) {
    if (arguments.isEmpty() && !includePrefix) {
      return Component.translatable(key);
    }
    List<ComponentLike> finalArguments = new ArrayList<>();
    if (includePrefix) {
      finalArguments.add(Argument.component("plugin_prefix", Component.translatable("chestlock.pluginPrefix")));
    }
    arguments.forEach((argKey, argValue) -> {
      if (argValue instanceof ComponentLike compLike) {
        finalArguments.add(Argument.component(argKey, compLike));
      } else {
        finalArguments.add(Argument.string(argKey, String.valueOf(argValue)));
      }
    });
    return Component.translatable(key, finalArguments);
  }

  public static TranslatableComponent translatable(String key, Map<String, Object> arguments) {
    return translatable(key, arguments, false);
  }

  public static TranslatableComponent translatable(String key) {
    return translatable(key, Map.of());
  }

  public static TranslatableComponent translatableWithPrefix(String key, Map<String, Object> arguments) {
    return translatable(key, arguments, true);
  }

  public static TranslatableComponent translatableWithPrefix(String key) {
    return translatableWithPrefix(key, Map.of());
  }

}
