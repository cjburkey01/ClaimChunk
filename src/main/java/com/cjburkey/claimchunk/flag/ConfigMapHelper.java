package com.cjburkey.claimchunk.flag;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Helper methods for interacting with the non-generic maps returned by the {@link
 * org.bukkit.configuration.file.YamlConfiguration}.
 *
 * @since 0.2.0
 */
public class ConfigMapHelper {

    public static @Nullable String getStr(@NotNull Map<?, ?> map, @NotNull String path) {
        if (map.get(path) instanceof String str) {
            return str;
        }
        return null;
    }

    public static int getInt(@NotNull Map<?, ?> map, @NotNull String path, int def) {
        if (map.get(path) instanceof Integer i) {
            return i;
        }
        return def;
    }

    public static boolean getBool(@NotNull Map<?, ?> map, @NotNull String path, boolean def) {
        if (map.get(path) instanceof Boolean b) {
            return b;
        }
        return def;
    }
}
