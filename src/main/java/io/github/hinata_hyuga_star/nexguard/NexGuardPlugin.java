package io.github.hinata_hyuga_star.nexguard;

import org.bukkit.plugin.java.JavaPlugin;

public final class NexGuardPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("NEXGUARD enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NEXGUARD disabled!");
    }
}
