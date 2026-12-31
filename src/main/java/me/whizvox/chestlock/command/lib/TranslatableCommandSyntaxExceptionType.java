package me.whizvox.chestlock.command.lib;

import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import me.whizvox.chestlock.util.ComponentUtil;

import java.util.Map;

public record TranslatableCommandSyntaxExceptionType(String key) implements CommandExceptionType {

  private Message translate(Map<String, Object> args) {
    return MessageComponentSerializer.message().serialize(ComponentUtil.translatable(key, args));
  }

  public CommandSyntaxException create(Map<String, Object> args, ImmutableStringReader reader) {
    return new CommandSyntaxException(this, translate(args), reader.getString(), reader.getCursor());
  }

  public CommandSyntaxException create(Map<String, Object> args) {
    return new CommandSyntaxException(this, translate(args));
  }

  public CommandSyntaxException create() {
    return create(Map.of());
  }

}
