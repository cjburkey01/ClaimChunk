package com.cjburkey.claimchunk.data.data020;

import org.jetbrains.annotations.NotNull;

/**
 * A particular permission's state.
 *
 * @param permissionKey The permission chunk, target, and flag name.
 * @param enabled Whether this flag is enabled or disabled.
 * @since 0.2.0
 */
public record LoadedPermission(@NotNull PermissionKey permissionKey, boolean enabled) {}
