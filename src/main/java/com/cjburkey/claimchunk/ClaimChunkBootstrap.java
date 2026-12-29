package com.cjburkey.claimchunk;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

@SuppressWarnings({"UnstableApiUsage", "unused"})
public class ClaimChunkBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {
        CCLog.init(context.getLogger());

        context.getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> {
                            event.registrar()
                                    .register(ClaimChunkCommands.newClaimChunkRootCommand());
                            CCLog.info("Registered command");
                        });
    }

    @Override
    public @NonNull JavaPlugin createPlugin(@NotNull PluginProviderContext context) {
        return new ClaimChunkPlugin(context.getDataDirectory());
    }
}
