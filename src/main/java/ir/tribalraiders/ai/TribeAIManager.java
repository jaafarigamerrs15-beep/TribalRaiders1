package ir.tribalraiders.ai;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.camp.CampManager;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.entity.TribeEntityManager;
import ir.tribalraiders.item.MaskManager;
import ir.tribalraiders.model.CampData;
import ir.tribalraiders.model.TribeType;
import ir.tribalraiders.reputation.ReputationManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.UUID;

public class TribeAIManager {

    private final TribalRaidersPlugin plugin;
    private final ConfigManager config;
    private final TribeEntityManager entityManager;
    private final CampManager campManager;
    private final MaskManager maskManager;
    private final ReputationManager reputationManager;

    private BukkitTask aiTask;

    public TribeAIManager(TribalRaidersPlugin plugin, ConfigManager config, TribeEntityManager entityManager,
                          CampManager campManager, MaskManager maskManager, ReputationManager reputationManager) {
        this.plugin = plugin;
        this.config = config;
        this.entityManager = entityManager;
        this.campManager = campManager;
        this.maskManager = maskManager;
        this.reputationManager = reputationManager;
    }

    public void start() {
        // Runs every 10 ticks (0.5s) to stay TPS-friendly
        aiTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAI, 20L, 10L);
    }

    public void stop() {
        if (aiTask != null) aiTask.cancel();
    }

    private void tickAI() {
        boolean preventAllMask = config.main().getBoolean("mask.prevent-all-tribes-attack", true);
        boolean warfareEnabled = config.main().getBoolean("warfare.enabled", true);
        double warRadius = config.main().getDouble("warfare.detection-radius", 36.0);

        for (World world : Bukkit.getWorlds()) {
            for (LivingEntity le : world.getLivingEntities()) {
                if (!(le instanceof Mob mob)) continue;
                TribeType myTribe = entityManager.getTribe(mob);
                if (myTribe == null) continue;

                // 1. Drop target if player is wearing valid mask or is allied
                LivingEntity currentTarget = mob.getTarget();
                if (currentTarget instanceof Player p) {
                    if (maskManager.isWearingValidMask(p, myTribe, preventAllMask)
                            || reputationManager.isAllied(p.getUniqueId(), myTribe)) {
                        mob.setTarget(null);
                        currentTarget = null;
                    }
                } else if (currentTarget != null && entityManager.getTribe(currentTarget) == myTribe) {
                    mob.setTarget(null);
                    currentTarget = null;
                }

                // 2. Archer kiting behavior (keep distance from melee target)
                if (myTribe == TribeType.ARCHER && currentTarget != null) {
                    double distSq = mob.getLocation().distanceSquared(currentTarget.getLocation());
                    if (distSq < 36.0) { // closer than 6 blocks -> step back
                        Vector away = mob.getLocation().toVector().subtract(currentTarget.getLocation().toVector()).normalize().multiply(6);
                        Location retreat = mob.getLocation().clone().add(away);
                        mob.getPathfinder().moveTo(retreat, 1.1);
                    }
                }

                // 3. Territory Raider marching toward target player
                UUID raidTargetUuid = entityManager.getRaidTarget(mob);
                if (raidTargetUuid != null && currentTarget == null) {
                    Player targetPlayer = Bukkit.getPlayer(raidTargetUuid);
                    if (targetPlayer != null && targetPlayer.isOnline() && targetPlayer.getWorld().equals(world)) {
                        if (!maskManager.isWearingValidMask(targetPlayer, myTribe, preventAllMask)) {
                            mob.getPathfinder().moveTo(targetPlayer.getLocation(), 1.15);
                            if (mob.getLocation().distanceSquared(targetPlayer.getLocation()) < 900) {
                                mob.setTarget(targetPlayer);
                            }
                        }
                    }
                }

                // 4. Tribe-vs-Tribe Warfare
                if (warfareEnabled && currentTarget == null) {
                    for (Entity nearby : mob.getNearbyEntities(warRadius, 12, warRadius)) {
                        if (nearby instanceof Mob other && other != mob) {
                            TribeType otherTribe = entityManager.getTribe(other);
                            if (otherTribe != null && config.areEnemies(myTribe, otherTribe)) {
                                mob.setTarget(other);
                                break;
                            }
                        }
                    }
                }

                // 5. Return to Camp if wandering too far without a target
                String campId = entityManager.getCampId(mob);
                if (campId != null && mob.getTarget() == null) {
                    CampData camp = campManager.getCampById(campId);
                    if (camp != null) {
                        Location center = camp.toLocation();
                        if (center != null && center.getWorld().equals(world)) {
                            double dist = mob.getLocation().distance(center);
                            if (dist > camp.getRadius()) {
                                mob.getPathfinder().moveTo(center, 1.0);
                            }
                        }
                    }
                }
            }
        }
    }
}
