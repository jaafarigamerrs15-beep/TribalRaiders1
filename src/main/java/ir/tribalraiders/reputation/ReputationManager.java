package ir.tribalraiders.reputation;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.model.TribeType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ReputationManager {

    private final TribalRaidersPlugin plugin;
    private final File file;
    private final Map<UUID, Map<TribeType, Integer>> repMap = new HashMap<>();

    public ReputationManager(TribalRaidersPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        repMap.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = yml.getConfigurationSection("players");
        if (players == null) return;

        for (String uuidStr : players.getKeys(false)) {
            UUID uuid = UUID.fromString(uuidStr);
            Map<TribeType, Integer> map = new EnumMap<>(TribeType.class);
            for (TribeType t : TribeType.values()) {
                map.put(t, players.getInt(uuidStr + ".reputation." + t.name(), 0));
            }
            repMap.put(uuid, map);
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, Map<TribeType, Integer>> entry : repMap.entrySet()) {
            String base = "players." + entry.getKey() + ".reputation.";
            for (Map.Entry<TribeType, Integer> te : entry.getValue().entrySet()) {
                yml.set(base + te.getKey().name(), te.getValue());
            }
        }
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save players.yml: " + e.getMessage());
        }
    }

    public int getReputation(UUID player, TribeType tribe) {
        return repMap.computeIfAbsent(player, k -> new EnumMap<>(TribeType.class)).getOrDefault(tribe, 0);
    }

    public void addReputation(UUID player, TribeType tribe, int delta) {
        Map<TribeType, Integer> map = repMap.computeIfAbsent(player, k -> new EnumMap<>(TribeType.class));
        map.put(tribe, map.getOrDefault(tribe, 0) + delta);
    }

    public boolean isAllied(UUID player, TribeType tribe) {
        int threshold = plugin.getConfig().getInt("reputation.ally-threshold", 50);
        return getReputation(player, tribe) >= threshold;
    }

    public boolean isNeutral(UUID player, TribeType tribe) {
        int threshold = plugin.getConfig().getInt("reputation.neutral-threshold", 10);
        return getReputation(player, tribe) >= threshold;
    }
}
