package com.cjburkey.claimchunk;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

@SuppressWarnings({"UnstableApiUsage", "unused"})
public class ClaimChunkBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {
        CCLog.init(context.getLogger());

        context.getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> {
                            event.registrar().register(NewCommands.newClaimChunkRootCommand());
                            CCLog.info("Registered command");
                        });
    }
}
