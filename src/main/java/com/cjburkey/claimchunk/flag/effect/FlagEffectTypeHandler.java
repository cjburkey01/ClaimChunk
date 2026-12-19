package com.cjburkey.claimchunk.flag.effect;

import com.cjburkey.claimchunk.Utils;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

/**
 * This class keeps track of all possible effect types that we can use for flags. To register your
 * own, use the {@link #addFlagEffectType(FlagEffectType...)} method with 1 or more effect types to
 * register. Each effect type handles a certain type of event and determines whether to cancel basic
 * on registered flags and their enabled/disabled status.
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
    public final void addFlagEffectType(FlagEffectType... flagEffectTypes) {
        for (FlagEffectType flagEffectType : flagEffectTypes) {
            var existingEffectType =
                    this.flagEffectTypes.putIfAbsent(flagEffectType.effectTypeName, flagEffectType);
            if (existingEffectType == null) {
                Utils.debug("Registered flag effect \"%s\"", flagEffectType.effectTypeName);
            } else {
                Utils.warn(
                        "Flag effect type \"%s\" is already registered by class \"%s\", class"
                                + " trying to register: \"%s\"",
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
