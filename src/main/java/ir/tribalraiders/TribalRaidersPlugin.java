package ir.tribalraiders;

import ir.tribalraiders.ai.TribeAIManager;
import ir.tribalraiders.camp.CampBuilder;
import ir.tribalraiders.camp.CampManager;
import ir.tribalraiders.command.TribalCommand;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.entity.TribeEntityManager;
import ir.tribalraiders.item.EquipmentManager;
import ir.tribalraiders.item.MaskManager;
import ir.tribalraiders.listener.TribeListener;
import ir.tribalraiders.loot.LootManager;
import ir.tribalraiders.mission.MissionManager;
import ir.tribalraiders.raid.TerritoryRaidManager;
import ir.tribalraiders.reputation.ReputationManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class TribalRaidersPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private MaskManager maskManager;
    private EquipmentManager equipmentManager;
    private LootManager lootManager;
    private ReputationManager reputationManager;
    private MissionManager missionManager;
    private TribeEntityManager entityManager;
    private CampBuilder campBuilder;
    private CampManager campManager;
    private TribeAIManager aiManager;
    private TerritoryRaidManager raidManager;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.loadAll();

        this.maskManager = new MaskManager(this);
        this.equipmentManager = new EquipmentManager(this, maskManager);
        this.lootManager = new LootManager(this, configManager);
        this.reputationManager = new ReputationManager(this);
        this.missionManager = new MissionManager(this, configManager, reputationManager);
        this.entityManager = new TribeEntityManager(this, configManager, equipmentManager);
        this.campBuilder = new CampBuilder(this, configManager, lootManager);
        this.campManager = new CampManager(this, configManager, campBuilder, entityManager);
        this.aiManager = new TribeAIManager(this, configManager, entityManager, campManager, maskManager, reputationManager);
        this.raidManager = new TerritoryRaidManager(this, configManager, entityManager, maskManager, reputationManager);

        this.reputationManager.load();
        this.campManager.loadCamps();

        getServer().getPluginManager().registerEvents(
                new TribeListener(this, configManager, entityManager, maskManager, lootManager, reputationManager, missionManager, campManager),
                this
        );

        PluginCommand cmd = getCommand("tribal");
        if (cmd != null) {
            TribalCommand executor = new TribalCommand(
                    this, configManager, entityManager, campManager, maskManager, raidManager, reputationManager, missionManager
            );
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        this.campManager.startSpawnTask();
        this.aiManager.start();
        this.raidManager.start();

        getLogger().info("TribalRaiders v1.0.0 enabled successfully for Paper 1.21.10!");
    }

    @Override
    public void onDisable() {
        if (aiManager != null) aiManager.stop();
        if (raidManager != null) raidManager.stop();
        if (campManager != null) {
            campManager.stop();
            campManager.saveCamps();
        }
        if (reputationManager != null) reputationManager.save();
        getLogger().info("TribalRaiders disabled and all data saved.");
    }

    public void reloadAll() {
        configManager.loadAll();
        lootManager.reload();
        missionManager.reload();
    }
}
