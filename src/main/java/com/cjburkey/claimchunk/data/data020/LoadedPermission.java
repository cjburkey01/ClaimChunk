package com.cjburkey.claimchunk.data.data020;

import org.jetbrains.annotations.NotNull;

public record LoadedPermission(@NotNull PermissionKey permissionKey, boolean enabled) {}
