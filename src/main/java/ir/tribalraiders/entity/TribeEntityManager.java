package ir.tribalraiders.entity;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.item.EquipmentManager;
import ir.tribalraiders.model.TribeType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

public class TribeEntityManager {

    private final TribalRaidersPlugin plugin;
    private final ConfigManager config;
    private final EquipmentManager equipmentManager;

    private final NamespacedKey tribeKey;
    private final NamespacedKey roleKey;
    private final NamespacedKey campIdKey;
    private final NamespacedKey raidTargetKey;

    public TribeEntityManager(TribalRaidersPlugin plugin, ConfigManager config, EquipmentManager equipmentManager) {
        this.plugin = plugin;
        this.config = config;
        this.equipmentManager = equipmentManager;
        this.tribeKey = new NamespacedKey(plugin, "tribal_tribe");
        this.roleKey = new NamespacedKey(plugin, "tribal_role");
        this.campIdKey = new NamespacedKey(plugin, "tribal_camp_id");
        this.raidTargetKey = new NamespacedKey(plugin, "tribal_raid_target");
    }

    public LivingEntity spawnMember(Location loc, TribeType tribe, boolean isBoss, String campId, UUID raidTargetPlayer) {
        World world = loc.getWorld();
        if (world == null) return null;

        EntityType entityType = (tribe == TribeType.ARCHER) ? EntityType.SKELETON : EntityType.VINDICATOR;
        LivingEntity entity = (LivingEntity) world.spawnEntity(loc, entityType);

        applyStats(entity, tribe, isBoss);
        equipmentManager.equipMember(entity, tribe, isBoss);

        String title = isBoss ? ("[Chief] " + tribe.getDefaultName()) : tribe.getDefaultName() + " Raider";
        entity.customName(Component.text(title, tribe.getChatColor()).decoration(TextDecoration.BOLD, isBoss));
        entity.setCustomNameVisible(isBoss);
        entity.setRemoveWhenFarAway(campId == null);

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(tribeKey, PersistentDataType.STRING, tribe.name());
        pdc.set(roleKey, PersistentDataType.STRING, isBoss ? "BOSS" : "MEMBER");
        if (campId != null) {
            pdc.set(campIdKey, PersistentDataType.STRING, campId);
        }
        if (raidTargetPlayer != null) {
            pdc.set(raidTargetKey, PersistentDataType.STRING, raidTargetPlayer.toString());
        }

        // Rider Tribe mounts a warhorse
        if (tribe == TribeType.RIDER) {
            Horse horse = (Horse) world.spawnEntity(loc, EntityType.HORSE);
            horse.setTamed(true);
            horse.setAdult();
            horse.getInventory().setSaddle(new ItemStack(Material.SADDLE));
            horse.getInventory().setArmor(new ItemStack(isBoss ? Material.GOLDEN_HORSE_ARMOR : Material.IRON_HORSE_ARMOR));
            horse.getPersistentDataContainer().set(tribeKey, PersistentDataType.STRING, tribe.name());
            horse.getPersistentDataContainer().set(roleKey, PersistentDataType.STRING, "MOUNT");
            horse.addPassenger(entity);
        }

        return entity;
    }

    private void applyStats(LivingEntity entity, TribeType tribe, boolean isBoss) {
        String base = "tribes." + tribe.name() + ".";
        double hp = config.tribes().getDouble(base + "health", 24.0);
        double dmg = config.tribes().getDouble(base + "damage", 5.0);
        double spd = config.tribes().getDouble(base + "speed", 0.30);

        if (isBoss) {
            hp *= config.tribes().getDouble(base + "boss-health-multiplier", 2.5);
            dmg *= config.tribes().getDouble(base + "boss-damage-multiplier", 1.5);
        }

        setAttr(entity, Attribute.MAX_HEALTH, hp);
        entity.setHealth(hp);
        setAttr(entity, Attribute.ATTACK_DAMAGE, dmg);
        setAttr(entity, Attribute.MOVEMENT_SPEED, spd);
        setAttr(entity, Attribute.FOLLOW_RANGE, 40.0);
    }

    private void setAttr(LivingEntity entity, Attribute attr, double val) {
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst != null) inst.setBaseValue(val);
    }

    public boolean isTribalEntity(Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(tribeKey, PersistentDataType.STRING);
    }

    public TribeType getTribe(Entity entity) {
        if (!isTribalEntity(entity)) return null;
        return TribeType.fromString(entity.getPersistentDataContainer().get(tribeKey, PersistentDataType.STRING));
    }

    public boolean isBoss(Entity entity) {
        if (!isTribalEntity(entity)) return false;
        return "BOSS".equals(entity.getPersistentDataContainer().get(roleKey, PersistentDataType.STRING));
    }

    public String getCampId(Entity entity) {
        if (!isTribalEntity(entity)) return null;
        return entity.getPersistentDataContainer().get(campIdKey, PersistentDataType.STRING);
    }

    public UUID getRaidTarget(Entity entity) {
        if (!isTribalEntity(entity)) return null;
        String raw = entity.getPersistentDataContainer().get(raidTargetKey, PersistentDataType.STRING);
        if (raw == null) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public int countActiveTribalEntities() {
        int count = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e instanceof Mob && isTribalEntity(e)) count++;
            }
        }
        return count;
    }

    public int killAllTribalEntities() {
        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (isTribalEntity(e)) {
                    e.remove();
                    removed++;
                }
            }
        }
        return removed;
    }
}
