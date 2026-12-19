package com.cjburkey.claimchunk.flag;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Information relating to a particular flag.
 *
 * @param name The name of the flag, as defined in the config file.
 * @param description A user-friendly description of the flag. This should explain what
 *     enabling/disabling the flag does.
 * @param enabledByDefault Whether this flag is enabled-by-default for users who have not explicitly
 *     set it.
 */
public record Flag(@NotNull String name, @Nullable String description, boolean enabledByDefault) {}
