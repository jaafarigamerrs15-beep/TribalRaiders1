package ir.tribalraiders.camp;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.entity.TribeEntityManager;
import ir.tribalraiders.model.CampData;
import ir.tribalraiders.model.TribeType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class CampManager {

    private final TribalRaidersPlugin plugin;
    private final ConfigManager config;
    private final CampBuilder campBuilder;
    private final TribeEntityManager entityManager;

    private final Map<String, CampData> camps = new LinkedHashMap<>();
    private final File campsFile;
    private BukkitTask spawnTask;

    public CampManager(TribalRaidersPlugin plugin, ConfigManager config, CampBuilder campBuilder, TribeEntityManager entityManager) {
        this.plugin = plugin;
        this.config = config;
        this.campBuilder = campBuilder;
        this.entityManager = entityManager;
        this.campsFile = new File(plugin.getDataFolder(), "camps.yml");
    }

    public void loadCamps() {
        camps.clear();
        if (!campsFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(campsFile);
        ConfigurationSection sec = yml.getConfigurationSection("camps");
        if (sec == null) return;

        for (String id : sec.getKeys(false)) {
            ConfigurationSection c = sec.getConfigurationSection(id);
            if (c == null) continue;
            TribeType tribe = TribeType.fromString(c.getString("tribe"));
            if (tribe == null) continue;
            String world = c.getString("world", "world");
            int x = c.getInt("x");
            int y = c.getInt("y");
            int z = c.getInt("z");
            int radius = c.getInt("radius", 16);
            String bossStr = c.getString("boss");
            UUID bossUuid = (bossStr != null && !bossStr.isEmpty()) ? UUID.fromString(bossStr) : null;
            long created = c.getLong("createdAt", System.currentTimeMillis());
            camps.put(id, new CampData(id, tribe, world, x, y, z, radius, bossUuid, created));
        }
    }

    public void saveCamps() {
        YamlConfiguration yml = new YamlConfiguration();
        for (CampData camp : camps.values()) {
            String path = "camps." + camp.getId() + ".";
            yml.set(path + "tribe", camp.getTribe().name());
            yml.set(path + "world", camp.getWorldName());
            yml.set(path + "x", camp.getX());
            yml.set(path + "y", camp.getY());
            yml.set(path + "z", camp.getZ());
            yml.set(path + "radius", camp.getRadius());
            yml.set(path + "boss", camp.getBossUuid() != null ? camp.getBossUuid().toString() : "");
            yml.set(path + "createdAt", camp.getCreatedAt());
        }
        try {
            yml.save(campsFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save camps.yml: " + e.getMessage());
        }
    }

    public CampData createCamp(Location center, TribeType tribe) {
        String id = "camp_" + UUID.randomUUID().toString().substring(0, 8);
        int radius = config.tribes().getInt("tribes." + tribe.name() + ".camp-radius", 16);
        CampData data = new CampData(id, tribe, center.getWorld().getName(),
                center.getBlockX(), center.getBlockY(), center.getBlockZ(), radius, null, System.currentTimeMillis());
        camps.put(id, data);

        campBuilder.buildCampAsyncSafe(center, tribe, () -> {
            // Spawn Boss in center
            LivingEntity boss = entityManager.spawnMember(center.clone().add(0, 1, -2), tribe, true, id, null);
            if (boss != null) data.setBossUuid(boss.getUniqueId());

            // Spawn Tribe Members
            int min = config.tribes().getInt("tribes." + tribe.name() + ".min-members", 4);
            int max = config.tribes().getInt("tribes." + tribe.name() + ".max-members", 8);
            int count = ThreadLocalRandom.current().nextInt(min, Math.max(min + 1, max + 1));

            for (int i = 0; i < count; i++) {
                double angle = (2 * Math.PI / count) * i;
                Location mLoc = center.clone().add(Math.cos(angle) * 4.5, 1, Math.sin(angle) * 4.5);
                entityManager.spawnMember(mLoc, tribe, false, id, null);
            }
            saveCamps();
        });
        return data;
    }

    public boolean removeNearestCamp(Location loc, double maxDist) {
        CampData nearest = null;
        double best = maxDist * maxDist;
        for (CampData camp : camps.values()) {
            Location cLoc = camp.toLocation();
            if (cLoc == null || !cLoc.getWorld().equals(loc.getWorld())) continue;
            double d = cLoc.distanceSquared(loc);
            if (d < best) {
                best = d;
                nearest = camp;
            }
        }
        if (nearest != null) {
            camps.remove(nearest.getId());
            saveCamps();
            return true;
        }
        return false;
    }

    public CampData getCampById(String id) {
        return camps.get(id);
    }

    public Collection<CampData> getAllCamps() {
        return camps.values();
    }

    public CampData findNearestCamp(Location loc, TribeType tribe) {
        CampData nearest = null;
        double best = Double.MAX_VALUE;
        for (CampData camp : camps.values()) {
            if (tribe != null && camp.getTribe() != tribe) continue;
            Location cLoc = camp.toLocation();
            if (cLoc == null || !cLoc.getWorld().equals(loc.getWorld())) continue;
            double d = cLoc.distanceSquared(loc);
            if (d < best) {
                best = d;
                nearest = camp;
            }
        }
        return nearest;
    }

    public void startSpawnTask() {
        long intervalTicks = config.main().getLong("spawning.check-interval-seconds", 180) * 20L;
        spawnTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tryNaturalCampSpawn, intervalTicks, intervalTicks);
    }

    public void stop() {
        if (spawnTask != null) spawnTask.cancel();
    }

    private void tryNaturalCampSpawn() {
        if (!config.main().getBoolean("spawning.enabled", true)) return;
        int maxEntities = config.main().getInt("spawning.max-total-tribal-entities", 120);
        if (entityManager.countActiveTribalEntities() >= maxEntities) return;

        List<String> allowedWorlds = config.main().getStringList("worlds.allowed");
        List<String> blockedBiomes = config.main().getStringList("biomes.blocked");
        int maxPerWorld = config.main().getInt("spawning.max-active-camps-per-world", 8);
        int minBetween = config.main().getInt("spawning.min-distance-between-camps", 250);
        int minDist = config.main().getInt("spawning.min-distance-from-player", 80);
        int maxDist = config.main().getInt("spawning.max-distance-from-player", 220);
        int minPlayMins = config.main().getInt("spawning.min-player-playtime-minutes", 15);

        List<Player> candidates = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!allowedWorlds.contains(p.getWorld().getName())) continue;
            int playedMins = p.getStatistic(Statistic.PLAY_ONE_MINUTE) / (20 * 60);
            if (playedMins >= minPlayMins) candidates.add(p);
        }
        if (candidates.isEmpty()) return;

        Player anchor = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        World w = anchor.getWorld();

        long worldCamps = camps.values().stream().filter(c -> c.getWorldName().equals(w.getName())).count();
        if (worldCamps >= maxPerWorld) return;

        double angle = ThreadLocalRandom.current().nextDouble(0, Math.PI * 2);
        double dist = ThreadLocalRandom.current().nextDouble(minDist, maxDist);
        int x = anchor.getLocation().getBlockX() + (int) (Math.cos(angle) * dist);
        int z = anchor.getLocation().getBlockZ() + (int) (Math.sin(angle) * dist);
        int y = w.getHighestBlockYAt(x, z) + 1;
        Location loc = new Location(w, x, y, z);

        if (blockedBiomes.contains(loc.getBlock().getBiome().getKey().getKey().toUpperCase())) return;
        if (!loc.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) return;

        for (CampData existing : camps.values()) {
            Location eLoc = existing.toLocation();
            if (eLoc != null && eLoc.getWorld().equals(w) && eLoc.distance(loc) < minBetween) return;
        }

        TribeType chosen = pickWeightedTribe();
        if (chosen != null) {
            createCamp(loc, chosen);
            if (config.isDebug()) {
                plugin.getLogger().info("[Debug] Spawned natural " + chosen + " camp at " + x + "," + y + "," + z);
            }
        }
    }

    public TribeType pickWeightedTribe() {
        List<TribeType> enabled = new ArrayList<>();
        int totalWeight = 0;
        for (TribeType t : TribeType.values()) {
            if (config.isTribeEnabled(t)) {
                enabled.add(t);
                totalWeight += config.tribes().getInt("tribes." + t.name() + ".spawn-weight", 10);
            }
        }
        if (enabled.isEmpty() || totalWeight <= 0) return null;
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        int acc = 0;
        for (TribeType t : enabled) {
            acc += config.tribes().getInt("tribes." + t.name() + ".spawn-weight", 10);
            if (roll < acc) return t;
        }
        return enabled.get(0);
    }
}
