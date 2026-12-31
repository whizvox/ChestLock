package me.whizvox.chestlock.command.lib;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@NotNullByDefault
public class OfflinePlayerArgumentType implements CustomArgumentType.Converted<OfflinePlayer, String> {

  private OfflinePlayerArgumentType() {}

  @Override
  public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
    Arrays.stream(Bukkit.getOfflinePlayers())
        .map(OfflinePlayer::getName)
        .filter(name -> name != null && name.toLowerCase().startsWith(builder.getRemainingLowerCase()))
        .sorted()
        .forEach(builder::suggest);
    return builder.buildFuture();
  }

  @Override
  public OfflinePlayer convert(String nativeType) throws CommandSyntaxException {
    if (nativeType.length() == 36) {
      try {
        UUID id = UUID.fromString(nativeType);
        OfflinePlayer player = Bukkit.getOfflinePlayer(id);
        if (player.getName() != null) {
          return player;
        }
      } catch (IllegalArgumentException ignored) {}
    }
    OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(nativeType);
    if (player != null) {
      return player;
    }
    throw new TranslatableCommandSyntaxExceptionType("argument.player.unknown").create();
  }

  @Override
  public ArgumentType<String> getNativeType() {
    return StringArgumentType.word();
  }

  public static OfflinePlayerArgumentType offlinePlayer() {
    return new OfflinePlayerArgumentType();
  }

  public static OfflinePlayer getOfflinePlayer(CommandContext<?> context, String name) {
    return context.getArgument(name, OfflinePlayer.class);
  }

}
