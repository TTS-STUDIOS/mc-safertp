package com.ttsstudio.safertp.command;

import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

public final class WorldPermission {

    static final String PREFIX = "safertp.world.";

    private WorldPermission() {
    }

    public static Permission of(String worldName) {
        return new Permission(PREFIX + worldName, "Use /rtp in " + worldName, PermissionDefault.TRUE);
    }

    public static String ensureRegistered(PluginManager pluginManager, String worldName) {
        String node = PREFIX + worldName;
        if (pluginManager.getPermission(node) == null) {
            pluginManager.addPermission(of(worldName));
        }
        return node;
    }
}
