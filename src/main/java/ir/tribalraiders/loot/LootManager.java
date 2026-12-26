package ir.tribalraiders.loot;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.model.TribeType;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class LootManager {

    private final ConfigManager config;

    public LootManager(TribalRaidersPlugin plugin, ConfigManager config) {
        this.config = config;
    }

    public void reload() {
        // Reloaded via ConfigManager
    }

    public void populateCampChest(Inventory inv, TribeType tribe) {
        List<String> entries = config.loot().getStringList("chests." + tribe.name());
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        for (String line : entries) {
            String[] parts = line.split(":");
            if (parts.length < 4) continue;
            Material mat = Material.matchMaterial(parts[0]);
            if (mat == null) continue;
            int min = parseInt(parts[1], 1);
            int max = parseInt(parts[2], min);
            double chance = parseDouble(parts[3], 0.5);

            if (rng.nextDouble() <= chance) {
                int amount = (max > min) ? rng.nextInt(min, max + 1) : min;
                int slot = rng.nextInt(inv.getSize());
                inv.setItem(slot, new ItemStack(mat, amount));
            }
        }
    }

    private int parseInt(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return def; }
    }

    private double parseDouble(String s, double def) {
        try { return Double.parseDouble(s.trim()); } catch (NumberFormatException e) { return def; }
    }
}
