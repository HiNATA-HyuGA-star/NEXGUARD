package io.github.hinata_hyuga_star.nexguard;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class NexGuardPlugin extends JavaPlugin implements Listener {

    private final Map<UUID, Long> sessions = new HashMap<>();
    private final DateTimeFormatter format = DateTimeFormatter
            .ofPattern("dd-MM-yyyy hh:mm a")
            .withZone(ZoneId.of("Asia/Kolkata"));
    private File file;
    private YamlConfiguration data;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        file = new File(getDataFolder(), "players.yml");
        data = YamlConfiguration.loadConfiguration(file);
        getServer().getPluginManager().registerEvents(this, this);
        for (Player player : getServer().getOnlinePlayers()) {
            start(player);
        }
        getServer().getScheduler().runTaskTimer(this, this::saveAll, 6000L, 6000L);
        getLogger().info("NEXGUARD enabled!");
    }

    @Override
    public void onDisable() {
        if (data != null) {
            saveAll();
        }
        getLogger().info("NEXGUARD disabled!");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        start(event.getPlayer());
        save();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        addPlaytime(id);
        sessions.remove(id);
        data.set(id + ".lastLeave", System.currentTimeMillis());
        save();
    }

    private void start(Player player) {
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (!data.contains(id + ".firstJoin")) {
            data.set(id + ".firstJoin", now);
        }
        data.set(id + ".name", player.getName());
        data.set(id + ".lastJoin", now);
        data.set(id + ".joins", data.getInt(id + ".joins") + 1);
        sessions.put(id, now);
    }

    private void addPlaytime(UUID id) {
        Long started = sessions.get(id);
        if (started == null) {
            return;
        }
        long now = System.currentTimeMillis();
        data.set(id + ".playtime", data.getLong(id + ".playtime") + now - started);
        sessions.put(id, now);
    }

    private void saveAll() {
        for (UUID id : sessions.keySet()) {
            addPlaytime(id);
        }
        save();
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            getLogger().warning("Could not save players.yml: " + e.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            return false;
        }
        for (String key : data.getKeys(false)) {
            if (!args[0].equalsIgnoreCase(data.getString(key + ".name"))) {
                continue;
            }
            UUID id = UUID.fromString(key);
            addPlaytime(id);
            long minutes = data.getLong(key + ".playtime") / 60000;
            sender.sendMessage("§b--- NEXGUARD: " + data.getString(key + ".name") + " ---");
            sender.sendMessage("§7First join: §f" + date(key + ".firstJoin"));
            sender.sendMessage("§7Last join: §f" + date(key + ".lastJoin"));
            sender.sendMessage("§7Last leave: §f" + date(key + ".lastLeave"));
            sender.sendMessage("§7Total joins: §f" + data.getInt(key + ".joins"));
            sender.sendMessage("§7Playtime: §f" + minutes / 60 + "h " + minutes % 60 + "m");
            return true;
        }
        sender.sendMessage("§cPlayer data illa: " + args[0]);
        return true;
    }

    private String date(String path) {
        if (!data.contains(path)) {
            return "-";
        }
        return format.format(Instant.ofEpochMilli(data.getLong(path)));
    }
}
