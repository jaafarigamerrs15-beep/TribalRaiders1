package ir.tribalraiders.config;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.model.TribeType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class ConfigManager {

    private final TribalRaidersPlugin plugin;
    private FileConfiguration tribesConfig;
    private FileConfiguration relationsConfig;
    private FileConfiguration lootConfig;
    private FileConfiguration missionsConfig;

    public ConfigManager(TribalRaidersPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        tribesConfig = loadCustom("tribes.yml");
        relationsConfig = loadCustom("relations.yml");
        lootConfig = loadCustom("loot.yml");
        missionsConfig = loadCustom("missions.yml");
    }

    private FileConfiguration loadCustom(String fileName) {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            plugin.saveResource(fileName, false);
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    public FileConfiguration main() { return plugin.getConfig(); }
    public FileConfiguration tribes() { return tribesConfig; }
    public FileConfiguration relations() { return relationsConfig; }
    public FileConfiguration loot() { return lootConfig; }
    public FileConfiguration missions() { return missionsConfig; }

    public boolean isDebug() {
        return main().getBoolean("debug", false);
    }

    public void setDebug(boolean enabled) {
        main().set("debug", enabled);
        plugin.saveConfig();
    }

    public String getRelation(TribeType a, TribeType b) {
        if (a == b) return "ALLY";
        return relationsConfig.getString("relations." + a.name() + "." + b.name(), "ENEMY").toUpperCase();
    }

    public boolean areEnemies(TribeType a, TribeType b) {
        return "ENEMY".equalsIgnoreCase(getRelation(a, b));
    }

    public boolean isTribeEnabled(TribeType tribe) {
        return tribesConfig.getBoolean("tribes." + tribe.name() + ".enabled", true);
    }
}
