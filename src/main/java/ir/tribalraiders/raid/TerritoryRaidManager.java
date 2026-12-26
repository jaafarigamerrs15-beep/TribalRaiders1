package ir.tribalraiders.raid;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.entity.TribeEntityManager;
import ir.tribalraiders.item.MaskManager;
import ir.tribalraiders.model.TribeType;
import ir.tribalraiders.reputation.ReputationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class TerritoryRaidManager {

    private final TribalRaidersPlugin plugin;
    private final ConfigManager config;
    private final TribeEntityManager entityManager;
    private final MaskManager maskManager;
    private final ReputationManager reputationManager;

    private final Map<UUID, Long> lastRaidTimestamp = new HashMap<>();
    private final Map<UUID, Integer> playerRaidCount = new HashMap<>();
    private BukkitTask task;

    public TerritoryRaidManager(TribalRaidersPlugin plugin, ConfigManager config,
                                TribeEntityManager entityManager, MaskManager maskManager,
                                ReputationManager reputationManager) {
        this.plugin = plugin;
        this.config = config;
        this.entityManager = entityManager;
        this.maskManager = maskManager;
        this.reputationManager = reputationManager;
    }

    public void start() {
        long interval = config.main().getLong("territory-raids.check-interval-seconds", 120) * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tickRaids, interval, interval);
    }

    public void stop() {
        if (task != null) task.cancel();
    }

    private void tickRaids() {
        if (!config.main().getBoolean("territory-raids.enabled", true)) return;
        if (entityManager.countActiveTribalEntities() >= config.main().getInt("spawning.max-total-tribal-entities", 120)) return;

        long cooldownMs = config.main().getLong("territory-raids.min-cooldown-minutes", 25) * 60_000L;
        int minPlayMins = config.main().getInt("territory-raids.min-player-playtime-minutes", 20);
        double baseChance = config.main().getDouble("territory-raids.raid-chance-per-check", 0.35);
        double nightBonus = config.main().getDouble("territory-raids.night-raid-bonus-chance", 0.25);
        List<String> allowedWorlds = config.main().getStringList("worlds.allowed");

        long now = System.currentTimeMillis();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!allowedWorlds.contains(player.getWorld().getName())) continue;
            int playedMins = player.getStatistic(Statistic.PLAY_ONE_MINUTE) / (20 * 60);
            if (playedMins < minPlayMins) continue;

            long last = lastRaidTimestamp.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < cooldownMs) continue;

            boolean isNight = player.getWorld().getTime() >= 13000 && player.getWorld().getTime() <= 23000;
            double chance = baseChance + (isNight ? nightBonus : 0.0);
            if (ThreadLocalRandom.current().nextDouble() > chance) continue;

            TribeType tribe = selectEscalatingTribe(player);
            boolean preventAll = config.main().getBoolean("mask.prevent-all-tribes-attack", true);
            if (maskManager.isWearingValidMask(player, tribe, preventAll)) continue;
            if (reputationManager.isAllied(player.getUniqueId(), tribe)) continue;

            triggerTerritoryRaid(player, tribe);
            break; // Max 1 new raid initiated per check cycle for server performance
        }
    }

    private TribeType selectEscalatingTribe(Player player) {
        int tier = playerRaidCount.getOrDefault(player.getUniqueId(), 0);
        if (!config.main().getBoolean("territory-raids.escalate-over-time", true)) {
            TribeType[] vals = TribeType.values();
            return vals[ThreadLocalRandom.current().nextInt(vals.length)];
        }
        if (tier == 0) return TribeType.WILD;
        if (tier == 1) return ThreadLocalRandom.current().nextBoolean() ? TribeType.WILD : TribeType.ARCHER;
        if (tier == 2) return ThreadLocalRandom.current().nextBoolean() ? TribeType.WARRIOR : TribeType.ARCHER;
        if (tier == 3) return ThreadLocalRandom.current().nextBoolean() ? TribeType.RIDER : TribeType.WARRIOR;
        return ThreadLocalRandom.current().nextDouble() < 0.35 ? TribeType.ROYAL : TribeType.RIDER;
    }

    public boolean triggerTerritoryRaid(Player target, TribeType tribe) {
        // Prioritize player's home/bed territory if nearby, else current territory
        Location territory = target.getRespawnLocation();
        if (territory == null || !territory.getWorld().equals(target.getWorld()) || territory.distance(target.getLocation()) > 150) {
            territory = target.getLocation();
        }

        World world = territory.getWorld();
        int minD = config.main().getInt("territory-raids.spawn-distance-min", 32);
        int maxD = config.main().getInt("territory-raids.spawn-distance-max", 48);

        double angle = ThreadLocalRandom.current().nextDouble(0, Math.PI * 2);
        double dist = ThreadLocalRandom.current().nextDouble(minD, maxD);
        int sx = territory.getBlockX() + (int) (Math.cos(angle) * dist);
        int sz = territory.getBlockZ() + (int) (Math.sin(angle) * dist);
        int sy = world.getHighestBlockYAt(sx, sz) + 1;
        Location spawnCenter = new Location(world, sx + 0.5, sy, sz + 0.5);

        int raidTier = playerRaidCount.getOrDefault(target.getUniqueId(), 0) + 1;
        int squadSize = Math.min(8, 3 + raidTier);
        boolean includeBoss = raidTier >= 2;

        for (int i = 0; i < squadSize; i++) {
            Location mLoc = spawnCenter.clone().add(
                    ThreadLocalRandom.current().nextDouble(-3, 3), 0,
                    ThreadLocalRandom.current().nextDouble(-3, 3)
            );
            mLoc.setY(world.getHighestBlockYAt(mLoc.getBlockX(), mLoc.getBlockZ()) + 1);
            LivingEntity raider = entityManager.spawnMember(mLoc, tribe, (i == 0 && includeBoss), null, target.getUniqueId());
            if (raider instanceof Mob mob) {
                mob.getPathfinder().moveTo(territory, 1.15);
                mob.setTarget(target);
            }
        }

        lastRaidTimestamp.put(target.getUniqueId(), System.currentTimeMillis());
        playerRaidCount.put(target.getUniqueId(), raidTier);

        target.playSound(target.getLocation(), Sound.EVENT_RAID_HORN, 1.0f, 0.9f);
        target.sendMessage(
                Component.text("⚠ ", NamedTextColor.RED, TextDecoration.BOLD)
                        .append(Component.text("A warband from the ", NamedTextColor.YELLOW))
                        .append(Component.text(tribe.getDefaultName(), tribe.getChatColor(), TextDecoration.BOLD))
                        .append(Component.text(" is raiding your territory!", NamedTextColor.YELLOW))
        );
        return true;
    }
}
