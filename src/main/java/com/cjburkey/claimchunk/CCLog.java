package com.cjburkey.claimchunk;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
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

    static void init(@NotNull ComponentLogger logger) {
        CCLog.logger = logger;
    }

    public static void setDebugEnabled(boolean enabled) {
        var level = enabled ? Level.DEBUG : Level.INFO;
        Configurator.setLevel(Objects.requireNonNull(logger).getName(), level);
    }

    public static void debug(@NotNull String msg) {
        Objects.requireNonNull(logger).debug(Component.text(msg));
    }

    public static void debug(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).debug(Component.text(msg), args);
    }

    public static void debug_thrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).debug(Component.text(msg), thrown);
    }

    public static void info(@NotNull String msg) {
        Objects.requireNonNull(logger).info(Component.text(msg));
    }

    public static void info(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).info(Component.text(msg), args);
    }

    public static void info_thrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).info(Component.text(msg), thrown);
    }

    public static void warn(@NotNull String msg) {
        Objects.requireNonNull(logger).warn(Component.text(msg));
    }

    public static void warn(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).warn(Component.text(msg), args);
    }

    public static void warn_thrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).warn(Component.text(msg), thrown);
    }

    public static void error(@NotNull String msg) {
        Objects.requireNonNull(logger).error(Component.text(msg));
    }

    public static void error(@NotNull String msg, @NotNull Object... args) {
        Objects.requireNonNull(logger).error(Component.text(msg), args);
    }

    public static void error_thrown(@NotNull String msg, @NotNull Throwable thrown) {
        Objects.requireNonNull(logger).error(Component.text(msg), thrown);
    }
}
