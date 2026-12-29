package com.cjburkey.claimchunk;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public class ClaimChunkTranslator extends MiniMessageTranslator {

    private final Key name;
    private final HashMap<Locale, Properties> translations = new HashMap<>();

    public ClaimChunkTranslator() {
        this.name = Key.key("claimchunk", "translations");
    }

    @Override
    public @NotNull Key name() {
        return this.name;
    }

    public void loadTranslation(@NotNull Locale locale, @NotNull Path translationFilePath) {
            Properties props = new Properties();
            try (Reader reader = new InputStreamReader(Files.newInputStream(translationFilePath), StandardCharsets.UTF_8)) {
                props.load(reader);
                this.translations.put(locale, props);
            } catch (IOException e) {
                CCLog.errorThrown("Failed to read translation file", e);
            }

    }

    @Override
    protected @Nullable String getMiniMessageString(@NotNull String key, @NotNull Locale locale) {
        CCLog.debug("CALLED getMiniMessageString");

        Properties props = this.translations.get(locale);
        if (props != null && props.containsKey(key)) {
            return props.getProperty(key);
        }

        // Match based on language if there isn't a translation for the specific locale.
        for (Map.Entry<Locale, Properties> entry : this.translations.entrySet()) {
            if (entry.getKey().getLanguage().equals(locale.getLanguage()) && entry.getValue().containsKey(key)) {
                return entry.getValue().getProperty(key);
            }
        }

        // Default to en_US
        Properties fallback = this.translations.get(Locale.US);
        return fallback != null ? fallback.getProperty(key) : null;
    }
}