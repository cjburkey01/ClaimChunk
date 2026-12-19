package com.cjburkey.claimchunk.flag.effect;

import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Flag effect type classes handle their relevant events and parsing options from the config.
 *
 * @since 0.2.0
 */
public abstract class FlagEffectType implements Listener {

    public final String effectTypeName;

    protected FlagEffectType(@NotNull String effectTypeName) {
        this.effectTypeName = effectTypeName;
    }

    /**
     * Called while parsing config options for the given flag name.
     *
     * @param flagName The name of the flag being parsed.
     * @param effectConfigSection The section of the config with the effect options.
     */
    public abstract void addDataForFlag(
            @NotNull String flagName, @NotNull Map<?, ?> effectConfigSection);

    /**
     * Remove the effect information for the given flag.
     *
     * @param flagName The name of the flag to purge.
     */
    public abstract void removeDataForFlag(@NotNull String flagName);
}
