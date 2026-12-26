package ir.tribalraiders.listener;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.camp.CampManager;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.entity.TribeEntityManager;
import ir.tribalraiders.item.MaskManager;
import ir.tribalraiders.loot.LootManager;
import ir.tribalraiders.mission.MissionManager;
import ir.tribalraiders.model.TribeType;
import ir.tribalraiders.reputation.ReputationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.concurrent.ThreadLocalRandom;

public class TribeListener implements Listener {

    private final ConfigManager config;
    private final TribeEntityManager entityManager;
    private final MaskManager maskManager;
    private final ReputationManager reputationManager;
    private final MissionManager missionManager;

    public TribeListener(TribalRaidersPlugin plugin, ConfigManager config, TribeEntityManager entityManager,
                         MaskManager maskManager, LootManager lootManager, ReputationManager reputationManager,
                         MissionManager missionManager, CampManager campManager) {
        this.config = config;
        this.entityManager = entityManager;
        this.maskManager = maskManager;
        this.reputationManager = reputationManager;
        this.missionManager = missionManager;
    }

    @EventHandler
    public void onTarget(EntityTargetLivingEntityEvent event) {
        TribeType attackerTribe = entityManager.getTribe(event.getEntity());
        if (attackerTribe == null) return;

        LivingEntity target = event.getTarget();
        if (target == null) return;

        // Prevent friendly fire inside same tribe
        TribeType targetTribe = entityManager.getTribe(target);
        if (targetTribe == attackerTribe) {
            event.setCancelled(true);
            return;
        }

        // Respect valid Tribal Masks & Allied/Neutral Reputation
        if (target instanceof Player player) {
            boolean preventAll = config.main().getBoolean("mask.prevent-all-tribes-attack", true);
            if (maskManager.isWearingValidMask(player, attackerTribe, preventAll)) {
                event.setCancelled(true);
                return;
            }
            if (reputationManager.isAllied(player.getUniqueId(), attackerTribe)
                    || reputationManager.isNeutral(player.getUniqueId(), attackerTribe)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }

        TribeType victimTribe = entityManager.getTribe(event.getEntity());
        TribeType damagerTribe = entityManager.getTribe(damager);

        // Cancel friendly fire between same-tribe members
        if (victimTribe != null && victimTribe == damagerTribe) {
            event.setCancelled(true);
            return;
        }

        // Rally nearby tribe members to defend their Chief/comrades
        if (victimTribe != null && damager instanceof LivingEntity attacker) {
            double rallyRadius = entityManager.isBoss(event.getEntity()) ? 24.0 : 14.0;
            for (Entity near : event.getEntity().getNearbyEntities(rallyRadius, 10, rallyRadius)) {
                if (near instanceof Mob mob && entityManager.getTribe(mob) == victimTribe) {
                    mob.setTarget(attacker);
                }
            }
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        TribeType tribe = entityManager.getTribe(dead);
        if (tribe == null) return;

        boolean isBoss = entityManager.isBoss(dead);

        if (isBoss) {
            double dropChance = config.main().getDouble("mask.boss-drop-chance", 1.0);
            if (ThreadLocalRandom.current().nextDouble() <= dropChance) {
                event.getDrops().add(maskManager.createTribalMask(tribe));
            }
        }

        Player killer = dead.getKiller();
        if (killer != null) {
            int penalty = isBoss
                    ? config.main().getInt("reputation.kill-boss-penalty", -35)
                    : config.main().getInt("reputation.kill-member-penalty", -10);
            reputationManager.addReputation(killer.getUniqueId(), tribe, penalty);
            missionManager.recordKill(killer, tribe, isBoss);

            if (isBoss) {
                killer.sendMessage(
                        Component.text("You defeated the ", NamedTextColor.GOLD)
                                .append(Component.text(tribe.getDefaultName() + " Chief!", tribe.getChatColor()))
                );
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!config.main().getBoolean("resource-pack.enabled", false)) return;
        String url = config.main().getString("resource-pack.url", "");
        if (url.isBlank()) return;

        String sha1 = config.main().getString("resource-pack.sha1", "");
        boolean force = config.main().getBoolean("resource-pack.force", false);
        String prompt = config.main().getString("resource-pack.prompt", "Accept Tribal Raiders Resource Pack");

        byte[] hash = (sha1.length() == 40) ? hexToBytes(sha1) : null;
        event.getPlayer().setResourcePack(url, hash, Component.text(prompt, NamedTextColor.GOLD), force);
    }

    private byte[] hexToBytes(String hex) {
        byte[] out = new byte[20];
        for (int i = 0; i < 40; i += 2) {
            out[i / 2] = (byte) Integer.parseInt(hex.substring(i, i + 2), 16);
        }
        return out;
    }
}
