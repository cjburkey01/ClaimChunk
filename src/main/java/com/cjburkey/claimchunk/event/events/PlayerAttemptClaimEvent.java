package com.cjburkey.claimchunk.event.events;

import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Event fired when a player tries to claim a chunk. If this event is canceled, the chunk will not
 * end up being claimed. No message will be sent to the player if this event is canceled, so make
 * sure to send them a message to explain why the claim was denied.
 *
 * @since 0.2.0
 */
public class PlayerAttemptClaimEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS_LIST = new HandlerList();

    private boolean cancelled = false;

    public final Player claimingPlayer;
    public final Chunk chunk;

    public PlayerAttemptClaimEvent(Player claimingPlayer, Chunk chunk) {
        this.claimingPlayer = claimingPlayer;
        this.chunk = chunk;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLERS_LIST;
    }

    @SuppressWarnings("unused")
    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLERS_LIST;
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }
}
