package com.cjburkey.claimchunk.flag;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.flag.effect.FlagEffectTypeHandler;

import org.bukkit.configuration.Configuration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

/**
 * @since 0.2.0
 */
public class FlagHandler {

    private final HashMap<String, Flag> flags = new HashMap<>();

    public void loadFromConfig(
            @NotNull FlagEffectTypeHandler flagEffectTypeHandler, @NotNull Configuration config) {
        var flagsSection = config.getConfigurationSection("flags");
        if (flagsSection == null) {
            CCLog.warn("Flag file has no `flags:` section");
            return;
        }

        // Load each flag's section
        for (String flagName : flagsSection.getKeys(false)) {
            CCLog.debug("Loading flag \"%s\"", flagName);
            if (flags.containsKey(flagName)) {
                CCLog.info(
                        "Unsetting default flag \"%s\" as it appears in the custom-flags.yml",
                        flagName);
                flagEffectTypeHandler.removeFlagDataFromEffects(flagName);
                flags.remove(flagName);
                continue;
            }

            // Basic flag data
            var flagSection = flagsSection.getConfigurationSection(flagName);
            if (flagSection == null) {
                CCLog.error(
                        "Error: flags.%s doesn't exist as a section? Ensure the syntax matches what"
                                + " is shown in /plugins/ClaimChunk/flags/default-flags.yml",
                        flagName);
                continue;
            }
            var flagDescription = flagSection.getString("description");
            var enabledByDefault = flagSection.getBoolean("enable_by_default", false);

            // Load each effect for this flag
            var effectMaps = flagSection.getMapList("effects");
            if (effectMaps.isEmpty()) {
                CCLog.error("Error: flags.%s.effects is empty or missing!", flagName);
                continue;
            }
            for (var effectMap : effectMaps) {
                // Check which type this effect is
                var effectTypeStr = ConfigMapHelper.getStr(effectMap, "type");
                if (effectTypeStr == null) {
                    CCLog.error("Missing effect type for flag \"%s\"", flagName);
                    continue;
                }
                var effectType = flagEffectTypeHandler.getFlagEffectType(effectTypeStr);
                if (effectType == null) {
                    CCLog.error(
                            "Unknown effect type \"%s\" for flag \"%s\"", effectTypeStr, flagName);
                    continue;
                }

                // And register!
                effectType.addDataForFlag(flagName, effectMap);
            }

            flags.put(flagName, new Flag(flagName, flagDescription, enabledByDefault));
        }
    }

    public @Nullable Flag getFlagInfo(@NotNull String flagName) {
        return flags.get(flagName);
    }

    public void clear() {
        flags.clear();
    }
}
