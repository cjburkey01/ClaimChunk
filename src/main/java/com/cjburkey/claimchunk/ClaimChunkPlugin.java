package com.cjburkey.claimchunk;

import com.cjburkey.claimchunk.data.data020.CachingDataHandler;
import com.cjburkey.claimchunk.data.data020.DBConnection;
import com.cjburkey.claimchunk.data.data020.DBInterface;
import com.cjburkey.claimchunk.flag.FlagHandler;
import com.cjburkey.claimchunk.flag.effect.FlagEffectTypeHandler;
import com.cjburkey.claimchunk.flag.effects.BreakBlockEffect;
import com.cjburkey.claimchunk.i18n.V3Messages;
import com.cjburkey.claimchunk.update.SemVer;
import com.cjburkey.claimchunk.update.UpdateChecker;

import lombok.Getter;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.TranslationStore;
import org.bstats.MetricsBase;
import org.bstats.bukkit.Metrics;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.Locale;

/**
 * The new plugin class for ClaimChunk. To get the global instance, use {@link JavaPlugin#getPlugin(Class)} like so: {@code var claimChunk = JavaPlugin.getPlugin(ClaimChunkPlugin.class)}
 *
 * @since 0.2.0
 */
public class ClaimChunkPlugin extends JavaPlugin {

    public final CCFiles files;

    // Initialized in onLoad

    @Getter private SemVer version;
    @Getter private ClaimChunkConfig ccConfig;
    @Getter private @Nullable SemVer availableVersion;
    @Getter private boolean updateAvailable;

    private ClaimChunkTranslator translator;
    @Getter private V3Messages messages;

    // Initialized in onEnable

    @Getter private DBInterface databaseInterface;
    @Getter private CachingDataHandler dataHandler;

    @Getter private FlagEffectTypeHandler flagEffectTypeHandler;
    @Getter private FlagHandler flagHandler;

    public ClaimChunkPlugin(@NotNull Path dataDirectory) {
        files = new CCFiles(dataDirectory);
    }

    @Override
    public void onLoad() {
        // Load config and check debug status
        CCLog.info("Loading config");
        if (!initConfigFile()) {
            disablePlugin();
            return;
        }
        if (ccConfig.getDebugSpam()) {
            CCLog.setDebugEnabled(true);
            CCLog.debug("Debug logging has been enabled!");
        }

        // Parse version from plugin.yml
        try {
            version = SemVer.fromString(getPluginMeta().getVersion());
        } catch (Exception e) {
            CCLog.errorThrown("Failed to parse version from config as a valid semantic version", e);
            disablePlugin();
            return;
        }
        if (version.marker() != null && !version.marker().contains("FIX")) {
            CCLog.debug("Plugin version is nonstandard release {}", version);
        }
        CCLog.info("Running ClaimChunk {}", version);
    }

    @Override
    public void onEnable() {
        CCLog.info("Loading translations");
        if (!initializeMessages()) {
            disablePlugin();
            return;
        }

        CCLog.info("Initializing data handler");
        if (!initDataHandler()) {
            disablePlugin();
            return;
        }

        CCLog.info("Initializing flags");
        initializeFlags();

        CCLog.info("Initializing update checker");
        initializeUpdateChecker();

        CCLog.info("Initializing anonymous data collection");
        initAnonymousData();
    }

    @Override
    public void onDisable() {
        CCLog.info("Closing any active database connection");
        if (databaseInterface != null) {
            databaseInterface.db().close();
        }

        CCLog.info("Cleaning up translations");
        if (translator != null) {
            GlobalTranslator.translator().removeSource(translator);
        }

        CCLog.info("ClaimChunk has been fully disabled!");
    }

    private void disablePlugin() {
        getServer().getPluginManager().disablePlugin(this);
    }

    private boolean initConfigFile() {
        if (!files.configFile.exists()) {
            getConfig().options().copyDefaults(true).parseComments(true);
            CCLog.info("Created default config.yml at {}", files.configFile);
        } else {
            // Load the jar config file into memory
            InputStream resourceStream = getResource("config.yml");
            if (resourceStream == null) {
                CCLog.error("Failed to get config.yml from ClaimChunk jar");
                return false;
            }
            FileConfiguration jarConfig =
                    YamlConfiguration.loadConfiguration(new InputStreamReader(resourceStream));
            reloadConfig();
            FileConfiguration tempConfig = getConfig();

            // Add missing options
            for (String current : jarConfig.getKeys(true)) {
                if (!tempConfig.getKeys(true).contains(current)) {
                    tempConfig.set(current, jarConfig.get(current));
                    CCLog.info("Adding new config option {}", current);
                }
            }
            // Remove useless options
            for (String current : tempConfig.getKeys(true)) {
                if (!jarConfig.getKeys(true).contains(current)) {
                    if (!current.startsWith(".")) {
                        tempConfig.set(current, null);
                        CCLog.info("Deleting obsolete config option {}", current);
                    }
                }
            }
        }
        saveConfig();
        ccConfig = new ClaimChunkConfig(getConfig());
        return true;
    }

    private boolean initializeMessages() {
        // TODO: COPY FROM JAR

//        translationStore = TranslationStore.messageFormat(Key.key("claimchunk", "translation"));
//        boolean success = true;
//
//        success = registerTranslation(Locale.US, "en_US");
//        // success &= registerTranslation(store, Locale.<OTHER>, "<OTHER>");
//
//        if (!success) {
//            return false;
//        }
//
//        GlobalTranslator.translator().addSource(translationStore);

        translator = new ClaimChunkTranslator();

        boolean success = true;
        success = registerTranslation(Locale.US, "en_US");
        // success &= registerTranslation(store, Locale.<OTHER>, "<OTHER>");

        if (!success) {
            return false;
        }

        GlobalTranslator.translator().addSource(translator);
        messages = new V3Messages(this);
        return true;
    }

    @SuppressWarnings("SameParameterValue")
    private boolean registerTranslation(@NotNull Locale locale, @NotNull String fileName) {
        // Sanity check
        var filePath = files.translationsFolderPath.resolve(fileName + ".properties");
        if (!Files.exists(filePath)) {
            CCLog.error("Failed to locate translation for locale {} at {}", locale, filePath);
            return false;
        }
        CCLog.info("Registering translation for locale {}", locale);
        translator.loadTranslation(locale, filePath);
        return true;
    }

    private void initializeFlags() {
        flagEffectTypeHandler = new FlagEffectTypeHandler();
        flagHandler = new FlagHandler();

        flagEffectTypeHandler.addFlagEffectType(this, new BreakBlockEffect());

        loadFlagFiles();
    }

    private void loadFlagFiles() {
        YamlConfiguration customFlagConfig = null;
        boolean shouldLoadDefaults = true;
        // Load custom flags if the server owner has created any
        if (files.customFlagFile.exists()) {
            try {
                var config = new YamlConfiguration();
                config.options().parseComments(true);
                config.load(files.customFlagFile);
                // Leave it null if we had an exception above
                shouldLoadDefaults = config.getBoolean("basic.use_defaults", true);
                customFlagConfig = config;
            } catch (IOException e) {
                CCLog.errorThrown("Failed to load custom flag configuration file!", e);
            } catch (InvalidConfigurationException e) {
                CCLog.errorThrown("Failed to parse custom flag configuration file!", e);
            }
        }

        // Load the default flags from the jar
        InputStream defaultFlagsJar = getResource("default-flags.yml");
        if (defaultFlagsJar == null) {
            CCLog.error("Failed to locate the `default-flags.yml` resource in my jar file!");
            return;
        }
        var defaultFlagsConfig = new YamlConfiguration();
        defaultFlagsConfig.options().parseComments(true);
        try {
            defaultFlagsConfig.load(new InputStreamReader(defaultFlagsJar));
        } catch (IOException e) {
            CCLog.errorThrown("Failed to load default-flags.yml resource", e);
        } catch (InvalidConfigurationException e) {
            CCLog.errorThrown(
                    "Failed to parse built-in default-flags.yml file! THIS IS PROBABLY CJ'S"
                            + " FAULT!",
                    e);
        }
        // Write out the defaults for reference
        try {
            defaultFlagsConfig.save(files.defaultFlagsFile);
        } catch (IOException e) {
            CCLog.errorThrown("Failed to write default-flags.yml file", e);
        }

        // Load defaults first
        if (shouldLoadDefaults) {
            flagHandler.loadFromConfig(flagEffectTypeHandler, defaultFlagsConfig);
            CCLog.info("Loaded default flags");
        }
        if (customFlagConfig != null) {
            flagHandler.loadFromConfig(flagEffectTypeHandler, customFlagConfig);
            CCLog.info("Custom flags loaded");
        }
    }

    private boolean initDataHandler() {
        try {
            databaseInterface = new DBInterface(new DBConnection(files.newSqliteFile));
            dataHandler = new CachingDataHandler(databaseInterface);
            dataHandler.loadPlayers();
            dataHandler.loadGlobalPerms();

            return true;
        } catch (Exception e) {
            CCLog.errorThrown("Failed to initialize data handler!", e);
        }
        return false;
    }

    private void initializeUpdateChecker() {
        if (ccConfig.getCheckForUpdates()) {
            // Wait 5 seconds before actually performing the update check
            getServer().getScheduler().runTaskLaterAsynchronously(this, this::doUpdateCheck, 100);
        }
    }

    private void doUpdateCheck() {
        try {
            // Get the latest online plugin version
            try {
                availableVersion = UpdateChecker.getLatestRelease("cjburkey01", "ClaimChunk");
            } catch (RuntimeException e) {
                CCLog.error("Failed to get latest version of ClaimChunk from GitHub");
                return;
            }

            if (availableVersion.isNewerThan(version)) {
                // If the latest available version is newer than the current plugin version, the
                // server should be updated
                updateAvailable = true;
                CCLog.info(
                        "An update for ClaimChunk is available! Your version: {} | Latest version:"
                                + " {}",
                        version,
                        availableVersion);
            } else {
                CCLog.info(
                        "You are using the latest version of ClaimChunk: {} (Online: {})",
                        version,
                        availableVersion);
            }
        } catch (Exception e) {
            CCLog.error("Failed to check for update");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    private void initAnonymousData() {
        // bStats: https://bstats.org/
        if (ccConfig.getAnonymousMetrics()) {
            try {
                // Service ID obtained from https://bstats.org/what-is-my-plugin-id
                Metrics metrics = new Metrics(this, 5179);
                if (checkBStats(metrics)) {
                    CCLog.debug("Enabled anonymous metrics collection with bStats.");
                } else {
                    CCLog.debug("Anonymous metric collection is disabled in the bStats config.");
                }
            } catch (Exception e) {
                CCLog.errorThrown("Failed to initialize anonymous metrics collection", e);
            }
        } else {
            CCLog.info("Anonymous metrics collection not enabled in config, skipping.");
        }
    }

    boolean checkBStats(Metrics metrics) {
        try {
            Field metricsBaseField = Metrics.class.getDeclaredField("metricsBase");
            metricsBaseField.setAccessible(true);
            MetricsBase metricsBase = (MetricsBase) metricsBaseField.get(metrics);

            Field metricsEnabledField = MetricsBase.class.getDeclaredField("enabled");
            metricsEnabledField.setAccessible(true);
            return metricsEnabledField.getBoolean(metricsBase);
        } catch (Exception e) {
            CCLog.warnThrown("Failed to detect whether user has bStats enabled globally: ", e);
        }

        // We're unsure, so assume it's enabled (even if it's not)
        // We don't do anything with this other than writing in the console
        // that data may be collected by the bStats metrics system :)
        return true;
    }
}
