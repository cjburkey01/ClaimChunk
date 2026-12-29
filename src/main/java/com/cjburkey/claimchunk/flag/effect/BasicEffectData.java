package com.cjburkey.claimchunk.flag.effect;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.flag.ConfigMapHelper;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Represents basic information relevant for all flag effects.
 *
 * @since 0.2.0
 */
public class BasicEffectData {

    /**
     * If {@code true}, this effect is only active when the flag is enabled. Otherwise, if {@code
     * false}, the effect is only active when the flag is disabled.
     */
    public final boolean whenEnabled;

    private BasicEffectData(boolean whenEnabled) {
        this.whenEnabled = whenEnabled;
    }

    /**
     * Parse basic flag data from a flag effect configuration section.
     *
     * @param effectConfigSection A single effect entry's map.
     * @return An instance of this class containing the parsed data, or {@code null} if a parsing
     *     error occurred.
     */
    public static @Nullable BasicEffectData readFromEffectConfig(
            @NotNull Map<?, ?> effectConfigSection) {
        boolean whenEnabled;

        var whenStr = ConfigMapHelper.getStr(effectConfigSection, "when");
        if (whenStr == null || whenStr.equalsIgnoreCase("enabled")) {
            whenEnabled = true;
        } else if (whenStr.equalsIgnoreCase("disabled")) {
            whenEnabled = false;
        } else {
            CCLog.error("Invalid option for \"when\" (\"{}\") while parsing flag effects", whenStr);
            return null;
        }

        return new BasicEffectData(whenEnabled);
    }
}
