package com.cjburkey.claimchunk;

import com.cjburkey.claimchunk.api.IClaimChunkPlugin;
import com.cjburkey.claimchunk.api.layer.ClaimChunkLayerHandler;
import com.cjburkey.claimchunk.chunk.*;
import com.cjburkey.claimchunk.cmd.*;
import com.cjburkey.claimchunk.config.ClaimChunkWorldProfileHandler;
import com.cjburkey.claimchunk.config.ccconfig.*;
import com.cjburkey.claimchunk.data.data020.CachingDataHandler;
import com.cjburkey.claimchunk.data.data020.DBConnection;
import com.cjburkey.claimchunk.data.data020.DBInterface;
import com.cjburkey.claimchunk.data.newdata.*;
import com.cjburkey.claimchunk.data.sqlite.SqLiteDataHandler;
import com.cjburkey.claimchunk.event.*;
import com.cjburkey.claimchunk.flag.FlagHandler;
import com.cjburkey.claimchunk.flag.effect.FlagEffectTypeHandler;
import com.cjburkey.claimchunk.flag.effects.BreakBlockEffect;
import com.cjburkey.claimchunk.gui.CCGuiHandler;
import com.cjburkey.claimchunk.i18n.V2JsonMessages;
import com.cjburkey.claimchunk.integration.worldguard.WorldGuardHandler;
import com.cjburkey.claimchunk.layer.LWCInitLayer;
import com.cjburkey.claimchunk.layer.PlaceholderInitLayer;
import com.cjburkey.claimchunk.layer.PrereqsInitLayer;
import com.cjburkey.claimchunk.player.*;
import com.cjburkey.claimchunk.rank.RankHandler;
import com.cjburkey.claimchunk.service.prereq.claim.*;
import com.cjburkey.claimchunk.smartcommand.CCBukkitCommand;
import com.cjburkey.claimchunk.update.*;

import lombok.Getter;

import org.bstats.MetricsBase;
import org.bstats.bukkit.Metrics;
import org.bukkit.*;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.lang.reflect.Field;
import java.sql.SQLException;

public final class ClaimChunk extends JavaPlugin implements IClaimChunkPlugin {

    /**
     * External quick access to the main ClaimChunk class.
     *
     * <p>A plugin can only exist in one instance on any given server so it's ok to have a static
     * instance I think. We don't actually internally use this
     */
    @Getter private static ClaimChunk instance;

    // Set once ClaimChunk has registered the `chunk-claim` flag with WorldGuard.
    private static boolean worldGuardRegisteredFlag = false;

    // The configuration file
    private ClaimChunkConfig config;
    // The current version of the plugin
    @Getter private SemVer version;
    // The latest available version of the plugin available online
    @Nullable @Getter private SemVer availableVersion;
    // Whether an update is currently available
    private boolean updateAvailable;

    // The current data handler
    private IClaimChunkDataHandler dataHandler;

    // Whether the plugin should use an economy plugin
    private boolean useEcon = false;
    // An instance of the ClaimChunk economy handler
    @Getter private Econ economy;

    // An instance of the chunk handler
    @Getter private ChunkHandler chunkHandler;
    // An instance of the player handler
    @Getter private PlayerHandler playerHandler;
    // An instance of the rank handler
    @Getter private RankHandler rankHandler;
    // An instance of the world permissions manager
    private ClaimChunkWorldProfileHandler profileManager;
    // The main /chunk command
    @Getter CCBukkitCommand mainCommand;
    // The main handler (may not always be here, please don't rely on this)
    @Getter private MainHandler mainHandler;
    @Getter private ChunkOutlineHandler chunkOutlineHandler;
    @Getter private CCGuiHandler guiHandler;

    // An instance of the class responsible for handling all localized messages
    @Getter private V2JsonMessages messages;

    // A list that contains all the players that are in admin mode.
    @Getter private final AdminOverride adminOverrideHandler = new AdminOverride();

    // TODO: NEW STUFF
    @Getter CCFiles files;
    @Getter final FlagEffectTypeHandler flagEffectTypeHandler = new FlagEffectTypeHandler();
    @Getter final FlagHandler flagHandler = new FlagHandler();
    @Getter DBInterface dbInterface;
    @Getter CachingDataHandler newDataHandlerRenameLater;

    // The modular plugin initialization system section.
    // The way this works is relative simple:
    // ClaimChunk will be split into different pieces, many of which should be toggleable in the
    // config.
    // TODO: blah blah
    private final ClaimChunkLayerHandler modularLayerHandler = new ClaimChunkLayerHandler(this);
    @Getter private final PrereqsInitLayer prereqHandlerLayer = new PrereqsInitLayer();
    @Getter private final PlaceholderInitLayer placeholderLayer = new PlaceholderInitLayer();
    @Getter private final LWCInitLayer lwcInitLayer = new LWCInitLayer();

    public ClaimChunk() {}

    @Override
    public void onLoad() {
        // Assign the global instance to this instance of the plugin
        instance = this;

        // Initialize static utilities
        Utils.init(this);

        // Get references to all the files/folders we'll need to use
        files = new CCFiles(getDataFolder());

        // Enable debug messages, if its enabled in config
        if (getConfig().getBoolean("log.debug")) {
            Utils.overrideDebugEnable();
        } else {
            Utils.overrideDebugDisable();
        }

        // Get the current plugin version
        version = SemVer.fromString(getDescription().getVersion());
        if (version.marker() != null) {
            Utils.debug("Plugin version is nonstandard release %s", version);
        }

        // Load the config
        setupConfig();
        Utils.debug("Config set up.");

        // Load flags
        initializeFlags();

        // Load default initialization layers
        initLayers();

        // Initialize the world profile manager
        profileManager =
                new ClaimChunkWorldProfileHandler(
                        this, files.worldsFolder, new CCConfigParser(), new CCConfigWriter());

        // Initialize the chunk particle outline system
        Particle particle;
        try {
            particle = Particle.valueOf(config.getChunkOutlineParticle());
        } catch (Exception e) {
            particle = Particle.SMOKE;
        }
        chunkOutlineHandler =
                new ChunkOutlineHandler(
                        this,
                        particle,
                        20 / config.getChunkOutlineSpawnPerSec(),
                        config.getChunkOutlineHeightRadius(),
                        config.getChunkOutlineParticlesPerSpawn());

        // Check if the WorldGuard flag has already been registered
        if (!worldGuardRegisteredFlag) {
            // Enable WorldGuard support if possible
            if (WorldGuardHandler.init(this)) {
                worldGuardRegisteredFlag = true;
                Utils.log("WorldGuard support enabled.");
            } else {
                Utils.log(
                        "WorldGuard support not enabled because the WorldGuard plugin was not"
                                + " found.");
            }
        } else {
            Utils.log("Skipped registering WorldGuard flag, it's already initialized");
        }
    }

    private void initializeFlags() {
        flagEffectTypeHandler.addFlagEffectType(new BreakBlockEffect());
        loadFlagFiles();
    }

    private void uninitializeFlags() {
        flagHandler.clear();
        flagEffectTypeHandler.clear();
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
                Utils.err("Failed to load custom flag configuration file!");
                //noinspection CallToPrintStackTrace
                e.printStackTrace();
            } catch (InvalidConfigurationException e) {
                Utils.err("Failed to parse custom flag configuration file!");
                //noinspection CallToPrintStackTrace
                e.printStackTrace();
            }
        } else {
            try {
                var _ = files.customFlagFile.createNewFile();
            } catch (IOException e) {
                Utils.err("Failed to create empty custom flags file: %s", e.getMessage());
            }
        }

        // Load the default flags from the jar
        InputStream defaultFlagsJar = getResource("default-flags.yml");
        if (defaultFlagsJar == null) {
            Utils.err("Failed to locate the `default-flags.yml` resource in my jar file!");
            return;
        }
        var defaultFlagsConfig = new YamlConfiguration();
        defaultFlagsConfig.options().parseComments(true);
        try {
            defaultFlagsConfig.load(new InputStreamReader(defaultFlagsJar));
        } catch (IOException e) {
            Utils.err("Failed to load default-flags.yml resource: %s", e.getMessage());
        } catch (InvalidConfigurationException e) {
            Utils.err(
                    "Failed to parse built-in default-flags.yml file! THIS IS PROBABLY CJ'S"
                            + " FAULT!");
            Utils.err("Enable debug setting in config.yml to see the error");
            if (config.getDebugSpam()) {
                //noinspection CallToPrintStackTrace
                e.printStackTrace();
            }
        }
        // Write out the defaults for reference
        try {
            defaultFlagsConfig.save(files.defaultFlagsFile);
        } catch (IOException e) {
            Utils.err("Failed to write default-flags.yml file: %s", e.getMessage());
        }

        // Load defaults first
        if (shouldLoadDefaults) {
            flagHandler.loadFromConfig(flagEffectTypeHandler, defaultFlagsConfig);
            Utils.log("Loaded default flags");
        }
        if (customFlagConfig != null) {
            flagHandler.loadFromConfig(flagEffectTypeHandler, customFlagConfig);
            Utils.log("Custom flags loaded");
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
            Utils.warn(
                    "Failed to detect whether user has bStats enabled globally: " + e.getMessage());
        }

        // We're unsure, so assume it's enabled (even if it's not)
        // We don't do anything with this other than writing in the console
        // that data may be collected by the bStats metrics system :)
        return true;
    }

    @Override
    public void onEnable() {

        // Enable each layer
        modularLayerHandler.onEnable();

        // Check for an update
        initUpdateChecker();

        // Start data collection with bStats
        initAnonymousData();

        // Initialize the data handler and exit if it fails
        if (!initDataHandler()) {
            disable();
            return;
        }

        // Initialize all the variables
        // cmd = new CommandHandler(this);
        economy = new Econ();

        // Initialize the economy
        initEcon();
        // Add the economy prereq if it applies
        if (useEcon) {
            prereqHandlerLayer.getClaimPrereqChecker().prereqs.add(new EconPrereq());
            Utils.debug("Added economy claiming prerequisite.");
        }

        chunkHandler = new ChunkHandler(dataHandler, this);
        playerHandler = new PlayerHandler(dataHandler, this);

        // As of version 0.0.23, the `ranks.json` file will be located in
        // `/plugins/ClaimChunk` instead of `/plugins/ClaimChunk/data` to make
        // it more accessible. The rank handler will automatically copy the
        // file to the new location if an old one exists but the new one
        // doesn't. The old file *won't be deleted* but it won't be loaded
        // once the new one exists either.
        rankHandler = new RankHandler(files.ranksFile, this);

        // Initialize the messages displayed to the player
        initMessages();

        // Initialize all the subcommands
        setupNewCommands();
        Utils.debug("Commands set up.");

        // Register the event handlers we'll use
        setupEvents();
        Utils.debug("Events set up.");

        // Load the stored data
        try {
            dataHandler.load();
        } catch (Exception e) {
            Utils.err("Failed to load the data handler, ClaimChunk will be disabled!");
            Utils.err("Here is the error for reference:");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
            disable();
            return;
        }
        Utils.debug("Loaded chunk data.");

        // Load the rank file
        try {
            rankHandler.readFromDisk();
        } catch (Exception e) {
            Utils.err("Failed to load ranks! No ranks will be loaded!");
            Utils.err("Here is the error for reference:");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
        Utils.debug("Loaded rank data.");

        // If the server doesn't have a world named "world", we can remove it because we only used
        // it as a default during conversion.
        if (getServer().getWorlds().stream().map(World::getName).noneMatch("world"::equals)) {
            profileManager.removeProfile("world");
        }

        // Schedule the data saver
        scheduleDataSaver();
        Utils.debug("Scheduled data saving.");

        // Schedule the automatic unclaim task
        int check = config.getUnclaimCheckIntervalTicks();
        getServer()
                .getScheduler()
                .scheduleSyncRepeatingTask(this, this::handleAutoUnclaim, check, check);
        Utils.debug("Scheduled unclaimed chunk checker.");

        // Done!
        Utils.log("Initialization complete.");
    }

    private void initLayers() {
        // TODO: INSERT LAYERS FOR EACH OF THE MODULAR ELEMENTS OF THE PLUGIN.

        // Insert the prereq initialization layer.
        if (!modularLayerHandler.insertLayer(prereqHandlerLayer)) {
            Utils.err("Failed to add prereqs layer (somehow?)");
        }
        if (!modularLayerHandler.insertLayer(placeholderLayer)) {
            Utils.err("Failed to add placeholder layer (somehow?)");
        }
        if (!modularLayerHandler.insertLayer(lwcInitLayer)) {
            Utils.err("Failed to add LWC layer (somehow?)");
        }
    }

    private void initUpdateChecker() {
        if (config.getCheckForUpdates()) {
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
                Utils.err("Failed to get latest version of ClaimChunk from GitHub");
                return;
            }

            if (availableVersion.isNewerThan(version)) {
                // If the latest available version is newer than the current plugin version, the
                // server should be updated
                updateAvailable = true;
                Utils.log(
                        "An update for ClaimChunk is available! Your version: %s | Latest version:"
                                + " %s",
                        version, availableVersion);
            } else {
                Utils.log(
                        "You are using the latest version of ClaimChunk: %s (Online: %s)",
                        version, availableVersion);
            }
        } catch (Exception e) {
            Utils.err("Failed to check for update");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    private void initAnonymousData() {
        // bStats: https://bstats.org/
        if (config.getAnonymousMetrics()) {
            try {
                // Service ID obtained from https://bstats.org/what-is-my-plugin-id
                Metrics metrics = new Metrics(this, 5179);
                if (checkBStats(metrics)) {
                    Utils.debug("Enabled anonymous metrics collection with bStats.");
                } else {
                    Utils.debug("Anonymous metric collection is disabled in the bStats config.");
                }
            } catch (Exception e) {
                Utils.err("Failed to initialize anonymous metrics collection: %s", e.getMessage());
            }
        } else {
            Utils.debug("Disabled anonymous metrics collection.");
        }
    }

    private boolean initDataHandler() {
        // TODO: NEW DATA HANDLER
        try {
            dbInterface = new DBInterface(new DBConnection(files.newSqliteFile));
            newDataHandlerRenameLater = new CachingDataHandler(dbInterface);
            newDataHandlerRenameLater.loadPlayers();
            newDataHandlerRenameLater.loadGlobalPerms();
        } catch (SQLException e) {
            Utils.err("Failed to initialize new database handler! This is fatal!");
            throw new RuntimeException(e);
        }

        // TODO: REMOVE THESE

        // Initialize the data handler if another plugin hasn't substituted one already. I doubt
        // anyone would want to, but it's an option lol
        if (dataHandler == null) {
            File sqliteFile = new File(files.dataFolder, "/claimAndPlayerData.sqlite3");
            dataHandler = new SqLiteDataHandler(sqliteFile);
        }

        Utils.debug("Using data handler \"%s\"", dataHandler.getClass().getName());
        try {
            // Initialize the data handler
            if (!dataHandler.getHasInit()) dataHandler.init();
            return true;
        } catch (Exception e) {
            Utils.err(
                    "Failed to initialize data storage system \"%s\", disabling ClaimChunk.",
                    dataHandler.getClass().getName());
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
            Utils.err("CLAIMCHUNK WILL NOT WORK WITHOUT A VALID DATA STORAGE SYSTEM!");
            Utils.err(
                    "Please double check your config and make sure it's set to the correct data"
                            + " information to ensure ClaimChunk can operate normally");
        }
        System.exit(-1);
        return false;
    }

    private void initMessages() {
        try {
            // Try to load the messages json file
            messages = V2JsonMessages.load(files.messagesFile);
        } catch (IOException e) {
            Utils.err("Failed to load ClaimChunk/messages.json");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    private void initEcon() {
        // Check if the economy is enabled and Vault is present
        useEcon =
                config.getUseEconomy() && getServer().getPluginManager().getPlugin("Vault") != null;

        // Try to initialize the economy if it should exist
        if (useEcon) {
            // Try to set up the Vault economy
            if (economy.setupEconomy(this)) {
                // It was successful
                Utils.debug("Economy set up.");

                // Display the money format as an economy debug
                getServer()
                        .getScheduler()
                        .scheduleSyncDelayedTask(
                                this,
                                () -> Utils.debug("Money Format: %s", economy.format(99132.76d)),
                                0L); // Once everything is loaded.
                return;
            }

            // Vault failed to initialize its economy.
            Utils.err(
                    "The Vault economy could not be setup. Make sure that you have an economy"
                            + " plugin (like Essentials) installed. The economy feature has been"
                            + " disabled; chunk claiming and unclaiming will be free.");
            useEcon = false;
        }

        // Something prevented the economy from being enabled.
        Utils.log("Economy not enabled.");
    }

    private void handleAutoUnclaim() {
        int length = config.getAutomaticUnclaimSeconds();
        // Less than 1 will disable the check
        if (length < 1) return;

        // The current time
        long time = System.currentTimeMillis();

        for (Player player : getServer().getOnlinePlayers()) {
            // For every online player, set their most recent online time to the current time
            playerHandler.setLastJoinedTime(player.getUniqueId(), time);
        }

        for (SimplePlayerData player : playerHandler.getJoinedPlayers()) {
            // If the player has joined since time was recorded (that's 1s)
            boolean playerJoinedSinceTimeRecordUpdate = player.lastOnlineTime > 1000;
            // If the player hasn't been online recently enough
            boolean playerBeenOfflineTooLong = player.lastOnlineTime < (time - (1000L * length));

            if (playerJoinedSinceTimeRecordUpdate && playerBeenOfflineTooLong) {
                // Get a list of all the player's chunks
                ChunkPos[] claimedChunks = chunkHandler.getClaimedChunks(player.player);

                if (claimedChunks.length > 0) {
                    // Unclaim all of the player's chunks
                    for (ChunkPos chunk : claimedChunks) {
                        chunkHandler.unclaimChunk(
                                getServer().getWorld(chunk.world()), chunk.x(), chunk.z());
                    }

                    Utils.log(
                            "Unclaimed all chunks of player \"%s\" (%s)",
                            player.lastIgn, player.player);
                }
            }
        }
    }

    private void setupConfig() {
        if (!files.configFile.exists()) {
            getConfig().options().copyDefaults(true);
        } else {
            InputStream resourceStream = getResource("config.yml");
            if (resourceStream == null) {
                Utils.err("Failed to get config.yml from ClaimChunk jar");
                return;
            }
            // update config file
            FileConfiguration jarConfig =
                    YamlConfiguration.loadConfiguration(new InputStreamReader(resourceStream));
            reloadConfig();
            FileConfiguration tempConfig = getConfig();

            // add missing options
            for (String current : jarConfig.getKeys(true)) {
                if (!tempConfig.getKeys(true).contains(current)) {
                    tempConfig.set(current, jarConfig.get(current));
                }
            }
            // remove useless options
            for (String current : tempConfig.getKeys(true)) {
                if (!jarConfig.getKeys(true).contains(current)) {
                    if (!current.startsWith(".")) {
                        tempConfig.set(current, null);
                    }
                }
            }
        }
        saveConfig();
        config = new ClaimChunkConfig(getConfig());
    }

    private void setupEvents() {
        guiHandler = new CCGuiHandler();

        // Register all the event handlers
        getServer().getPluginManager().registerEvents(new PlayerConnectionHandler(this), this);
        getServer().getPluginManager().registerEvents(new PlayerMovementHandler(this), this);
        getServer().getPluginManager().registerEvents(new WorldProfileEventHandler(this), this);
        getServer().getPluginManager().registerEvents(guiHandler, this);
    }

    private void setupNewCommands() {
        // TODO: CONFIG THIS
        final String claimChunkCommandName = "chunk";
        final String[] claimChunkCommandAliases = new String[0];

        // Create and register the `/chunk` command with Bukkit
        mainCommand = new CCBukkitCommand(claimChunkCommandName, claimChunkCommandAliases, this);

        // An archaic class controlling a shit-ton of shit. Needs to be cleaned up during the API
        // change :/
        mainHandler = new MainHandler(this);
    }

    private void scheduleDataSaver() {
        // From minutes, calculate after how long in ticks to save data.
        int saveTimeTicks = config.getSaveDataIntervalInMinutes() * 1200;

        // Async because possible lag when saving and loading.
        getServer()
                .getScheduler()
                .runTaskTimerAsynchronously(this, this::taskSaveData, saveTimeTicks, saveTimeTicks);
    }

    private void taskSaveData() {
        try {
            // Save all the data
            dataHandler.save();

            // Reload ranks
            rankHandler.readFromDisk();

            // Unload all of the world profiles so they'll be loaded next time they're needed
            profileManager.unloadAllProfiles();
        } catch (Exception e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
            Utils.err("Couldn't reload data: \"%s\"", e.getMessage());
        }
    }

    public void disable() {
        getServer().getPluginManager().disablePlugin(this);
    }

    public ClaimChunkConfig getConfigHandler() {
        return config;
    }

    public ClaimChunkWorldProfileHandler getProfileHandler() {
        return profileManager;
    }

    public boolean useEconomy() {
        return useEcon;
    }

    public boolean isUpdateAvailable() {
        return availableVersion != null && updateAvailable;
    }

    @SuppressWarnings("unused")
    public void overrideDataHandler(IClaimChunkDataHandler dataHandler)
            throws DataHandlerAlreadySetException {
        // Don't allow plugins to override a data handler if it's already set
        // The data handler must be set before ClaimChunk's onEnable is called (onLoad is good)
        if (this.dataHandler != null) {
            throw new DataHandlerAlreadySetException(
                    dataHandler.getClass().getName(), this.dataHandler.getClass().getName());
        }

        // Update the data handler
        this.dataHandler = dataHandler;
    }

    @Override
    public void onDisable() {
        // Disable each layer
        modularLayerHandler.onDisable();

        // Unregister the command so it can be re-registered upon reload.
        if (mainCommand != null) {
            mainCommand.removeFromMap();
        }

        // Cancel repeating tasks (this is done automatically, right? but I do it just in case)
        Bukkit.getScheduler().cancelTasks(this);

        // Unsubscribe all of ClaimChunk's event listeners
        HandlerList.unregisterAll(this);

        // TODO: NEW DATA HANDLER
        dbInterface.db().close();

        uninitializeFlags();

        // TODO: REMOVE ME
        // Cleanup data handler
        if (dataHandler != null) {
            try {
                // Save all the data
                dataHandler.save();
                Utils.debug("Saved data.");

                // Cleanup the data handler
                dataHandler.exit();
                Utils.debug("Cleaned up.");
            } catch (Exception e) {
                Utils.err("Failed to clean up data handler!");
                //noinspection CallToPrintStackTrace
                e.printStackTrace();
            }

            // Allow swapping the external data handler (if the server is reloading)
            dataHandler = null;
        }

        // Unset everything to allow full reloads
        config = null;
        version = null;
        availableVersion = null;
        economy = null;
        chunkHandler = null;
        playerHandler = null;
        rankHandler = null;
        profileManager = null;
        chunkOutlineHandler = null;
        messages = null;
        mainHandler = null;

        Utils.log("Finished disable.");
    }

    public static class DataHandlerAlreadySetException extends Exception {

        @Serial private static final long serialVersionUID = 49857948732L;

        private DataHandlerAlreadySetException(
                String newDataHandlerName, String existingDataHandlerName) {
            super(
                    "The ClaimChunk data handler was already set to \""
                            + existingDataHandlerName
                            + "\" and it cannot be set to \""
                            + newDataHandlerName
                            + "\". This may be because ClaimChunk has already been enabled or"
                            + " another plugin sets it first.");
        }
    }
}
