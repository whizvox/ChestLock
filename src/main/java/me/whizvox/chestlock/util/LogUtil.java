package me.whizvox.chestlock.util;

import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.util.logging.Level;
import java.util.logging.LogRecord;

@NotNullByDefault
public class LogUtil {

  public static LogRecord log(Level level, @Nullable Throwable throwable, String message, Object... params) {
    LogRecord rec = new LogRecord(level, message);
    rec.setLoggerName("ChestLock");
    rec.setParameters(params);
    rec.setThrown(throwable);
    return rec;
  }

  public static LogRecord severe(@Nullable Throwable throwable, String message, Object... params) {
    return log(Level.SEVERE, throwable, message, params);
  }

  public static LogRecord warning(@Nullable Throwable throwable, String message, Object... params) {
    return log(Level.WARNING, throwable, message, params);
  }

  public static LogRecord info(String message, Object... params) {
    return log(Level.INFO, null, message, params);
  }

}
