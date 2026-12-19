package com.cjburkey.claimchunk.flag.effects;

import com.cjburkey.claimchunk.Utils;
import com.cjburkey.claimchunk.flag.effect.BasicEffectData;
import com.cjburkey.claimchunk.flag.effect.FlagEffectType;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @since 0.2.0
 */
public class BreakBlockEffect extends FlagEffectType {

    private final HashMap<String, List<BreakEffectData>> flagEffects = new HashMap<>();

    public BreakBlockEffect() {
        super("prevent_break_block");
    }

    @Override
    public void addDataForFlag(@NotNull String flagName, @NotNull Map<?, ?> effectConfigSection) {
        var effectData = BreakEffectData.readFromEffectConfig(effectConfigSection);
        if (effectData == null) {
            Utils.debug("Skipping flag data \"%s\" because of parsing error", flagName);
            return;
        }
        flagEffects.computeIfAbsent(flagName, _ -> new ArrayList<>()).add(effectData);
        Utils.debug("Added block break effect for flag \"%s\"", flagName);
    }

    @Override
    public void removeDataForFlag(@NotNull String flagName) {
        flagEffects.remove(flagName);
    }

    private record BreakEffectData(BasicEffectData basicEffectData) {
        private BreakEffectData(@NotNull BasicEffectData basicEffectData) {
            this.basicEffectData = basicEffectData;
        }

        static @Nullable BreakEffectData readFromEffectConfig(
                @NotNull Map<?, ?> effectConfigSection) {
            var basicEffectData = BasicEffectData.readFromEffectConfig(effectConfigSection);
            if (basicEffectData == null) {
                return null;
            }

            // TODO: READ INFO

            return new BreakEffectData(basicEffectData);
        }
    }
}
