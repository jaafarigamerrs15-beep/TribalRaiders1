package ir.tribalraiders.mission;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.model.TribeType;
import ir.tribalraiders.reputation.ReputationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MissionManager {

    private final ConfigManager config;
    private final ReputationManager reputationManager;
    private final Map<UUID, Map<String, Integer>> progress = new HashMap<>();

    public MissionManager(TribalRaidersPlugin plugin, ConfigManager config, ReputationManager reputationManager) {
        this.config = config;
        this.reputationManager = reputationManager;
    }

    public void reload() {}

    public void recordKill(Player player, TribeType tribe, boolean isBoss) {
        ConfigurationSection sec = config.missions().getConfigurationSection("missions");
        if (sec == null) return;

        for (String id : sec.getKeys(false)) {
            ConfigurationSection m = sec.getConfigurationSection(id);
            if (m == null) continue;
            String type = m.getString("type", "");
            TribeType targetTribe = TribeType.fromString(m.getString("tribe"));
            if (targetTribe != tribe) continue;

            boolean match = ("KILL_MEMBER".equalsIgnoreCase(type)) || ("KILL_BOSS".equalsIgnoreCase(type) && isBoss);
            if (!match) continue;

            int goal = m.getInt("target-amount", 1);
            Map<String, Integer> pMap = progress.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
            int cur = pMap.getOrDefault(id, 0) + 1;

            if (cur >= goal) {
                pMap.put(id, 0);
                TribeType repTribe = TribeType.fromString(m.getString("reward-reputation-tribe"));
                int repAmt = m.getInt("reward-reputation", 20);
                if (repTribe != null) reputationManager.addReputation(player.getUniqueId(), repTribe, repAmt);

                Material rewardMat = Material.matchMaterial(m.getString("reward-material", "IRON_INGOT"));
                int rewardAmt = m.getInt("reward-amount", 4);
                if (rewardMat != null) {
                    player.getInventory().addItem(new ItemStack(rewardMat, rewardAmt));
                }
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                player.sendMessage(Component.text("Mission Complete: " + m.getString("title", id) + "!", NamedTextColor.GREEN));
            } else {
                pMap.put(id, cur);
            }
        }
    }
}
