package com.cjburkey.claimchunk;

import org.jetbrains.annotations.NotNull;

import java.io.File;

/**
 * @since 0.2.0
 */
public class CCFiles {

    public final File pluginFolder;
    public final File worldsFolder;
    public final File dataFolder;
    public final File flagFolder;

    public final File configFile;
    public final File ranksFile;
    public final File messagesFile;

    public final File newSqliteFile;

    public final File customFlagFile;
    public final File defaultFlagsFile;

    public CCFiles(@NotNull File pluginFolder) {
        this.pluginFolder = pluginFolder;
        worldsFolder = new File(pluginFolder, "worlds/");
        dataFolder = new File(pluginFolder, "data/");
        flagFolder = new File(pluginFolder, "flags/");
        var _ = worldsFolder.mkdirs();
        var _ = dataFolder.mkdirs();
        var _ = flagFolder.mkdirs();

        configFile = new File(pluginFolder, "config.yml");
        ranksFile = new File(pluginFolder, "ranks.json");
        messagesFile = new File(pluginFolder, "messages.json");

        newSqliteFile = new File(dataFolder, "data.sqlite3");

        customFlagFile = new File(flagFolder, "custom-flags.yml");
        defaultFlagsFile = new File(flagFolder, "default-flags.yml");
    }
}
