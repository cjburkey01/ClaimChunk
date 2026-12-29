package com.cjburkey.claimchunk;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Provides convenience methods for logging :)
 *
 * @since 0.2.0
 */
@SuppressWarnings("unused")
public class CCLog {

    private static ComponentLogger logger;
    private static boolean debugSpam = false;
    private static final String debugPrefix = "[Debug] ";

    static void init(@NotNull ComponentLogger logger) {
        CCLog.logger = logger;
    }

    public static void setDebugEnabled(boolean enabled) {
        debugSpam = enabled;
    }

    public static void debug(@NotNull String msg) {
        if (debugSpam) {
            Objects.requireNonNull(logger)
                    .info(Component.text(debugPrefix).append(Component.text(msg)));
        }
    }

    public static void debug(@NotNull String msg, @NotNull Object... args) {
        if (debugSpam) {
            Objects.requireNonNull(logger)
                    .info(Component.text(debugPrefix).append(Component.text(msg)), args);
        }
    }

    public static void debugThrown(@NotNull String msg, @NotNull Throwable thrown) {
        if (debugSpam) {
            Objects.requireNonNull(logger)
                    .info(Component.text(debugPrefix).append(Component.text(msg)), thrown);
        }
    }

    public static void info(@NotNull String msg) {
        Objects.requireNonNull(logger).info(Component.text(msg));
    }

    public static void info(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).info(Component.text(msg), args);
    }

    public static void infoThrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).info(Component.text(msg), thrown);
    }

    public static void warn(@NotNull String msg) {
        Objects.requireNonNull(logger).warn(Component.text(msg));
    }

    public static void warn(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).warn(Component.text(msg), args);
    }

    public static void warnThrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).warn(Component.text(msg), thrown);
    }

    public static void error(@NotNull String msg) {
        Objects.requireNonNull(logger).error(Component.text(msg));
    }

    public static void error(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).error(Component.text(msg), args);
    }

    public static void errorThrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).error(Component.text(msg), thrown);
    }
}
