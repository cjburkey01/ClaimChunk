package com.cjburkey.claimchunk.flag.effect;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.ClaimChunkPlugin;

import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

/**
 * This class keeps track of all possible effect types that we can use for flags. To register your
 * own, use the {@link #addFlagEffectType(ClaimChunkPlugin, FlagEffectType...)} method with 1 or
 * more effect types to register. Each effect type handles a certain type of event and determines
 * whether to cancel basic on registered flags and their enabled/disabled status.
 *
 * @since 0.2.0
 */
public class FlagEffectTypeHandler {

    private final HashMap<String, FlagEffectType> flagEffectTypes = new HashMap<>();

    /**
     * Register a flag effect type.
     *
     * @param flagEffectTypes One or more flag effect types.
     */
    public final void addFlagEffectType(
            @NotNull ClaimChunkPlugin plugin,
            @NotNull FlagEffectType @NotNull ... flagEffectTypes) {
        for (FlagEffectType flagEffectType : flagEffectTypes) {
            var existingEffectType =
                    this.flagEffectTypes.putIfAbsent(flagEffectType.effectTypeName, flagEffectType);
            if (existingEffectType == null) {
                Bukkit.getPluginManager().registerEvents(flagEffectType, plugin);
                CCLog.debug("Registered flag effect \"{}\"", flagEffectType.effectTypeName);
            } else {
                CCLog.warn(
                        "Flag effect type \"{}\" is already registered by class \"{}\", class"
                                + " trying to register: \"{}\"",
                        flagEffectType.effectTypeName,
                        existingEffectType.getClass().getCanonicalName(),
                        flagEffectType.getClass().getCanonicalName());
            }
        }
    }

    /**
     * Get the instance representing the given effect name as written in the flags config file.
     *
     * @param flagEffectTypeName The name of the flag effect type.
     * @return The flag effect type instance, or {@code null} if there isn't an effect registered by
     *     that name.
     */
    public @Nullable FlagEffectType getFlagEffectType(@NotNull String flagEffectTypeName) {
        return flagEffectTypes.get(flagEffectTypeName);
    }

    /**
     * Remove all flag effects. This is called during cleanup to ensure reloading doesn't break
     * anything.
     */
    public void clear() {
        flagEffectTypes.clear();
    }

    /**
     * Remove all the information associated with the given flag stored in each effect type
     * instance. This is only called (for now) when a custom flag overrides a default flag by the
     * same name; the default flag is un-registered.
     *
     * @param flagName The name of the flag to purge.
     */
    public void removeFlagDataFromEffects(@NotNull String flagName) {
        flagEffectTypes
                .values()
                .forEach(flagEffectType -> flagEffectType.removeDataForFlag(flagName));
    }
}
