package ir.tribalraiders.item;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.model.TribeType;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

public class EquipmentManager {

    private final MaskManager maskManager;

    public EquipmentManager(TribalRaidersPlugin plugin, MaskManager maskManager) {
        this.maskManager = maskManager;
    }

    public void equipMember(LivingEntity entity, TribeType tribe, boolean isBoss) {
        EntityEquipment eq = entity.getEquipment();
        if (eq == null) return;

        switch (tribe) {
            case WILD -> {
                eq.setHelmet(isBoss ? maskManager.createTribalMask(tribe) : dyed(Material.LEATHER_HELMET, tribe.getArmorColor()));
                eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, tribe.getArmorColor()));
                eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, Color.fromRGB(78, 48, 28)));
                eq.setBoots(dyed(Material.LEATHER_BOOTS, Color.fromRGB(60, 38, 22)));
                ItemStack axe = new ItemStack(isBoss ? Material.DIAMOND_AXE : Material.IRON_AXE);
                if (isBoss) axe.addUnsafeEnchantment(Enchantment.SHARPNESS, 2);
                eq.setItemInMainHand(axe);
            }
            case ARCHER -> {
                eq.setHelmet(isBoss ? maskManager.createTribalMask(tribe) : dyed(Material.LEATHER_HELMET, tribe.getArmorColor()));
                eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, tribe.getArmorColor()));
                eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, Color.fromRGB(40, 70, 35)));
                eq.setBoots(dyed(Material.LEATHER_BOOTS, Color.fromRGB(35, 55, 30)));
                ItemStack bow = new ItemStack(Material.BOW);
                bow.addUnsafeEnchantment(Enchantment.POWER, isBoss ? 3 : 1);
                if (isBoss) bow.addUnsafeEnchantment(Enchantment.PUNCH, 1);
                eq.setItemInMainHand(bow);
            }
            case WARRIOR -> {
                eq.setHelmet(isBoss ? maskManager.createTribalMask(tribe) : new ItemStack(Material.IRON_HELMET));
                eq.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
                eq.setLeggings(new ItemStack(Material.IRON_LEGGINGS));
                eq.setBoots(new ItemStack(Material.IRON_BOOTS));
                ItemStack sword = new ItemStack(Material.IRON_SWORD);
                if (isBoss) sword.addUnsafeEnchantment(Enchantment.SHARPNESS, 3);
                eq.setItemInMainHand(sword);
                eq.setItemInOffHand(new ItemStack(Material.SHIELD));
            }
            case RIDER -> {
                eq.setHelmet(isBoss ? maskManager.createTribalMask(tribe) : dyed(Material.LEATHER_HELMET, tribe.getArmorColor()));
                eq.setChestplate(new ItemStack(Material.CHAINMAIL_CHESTPLATE));
                eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, tribe.getArmorColor()));
                eq.setBoots(new ItemStack(Material.IRON_BOOTS));
                ItemStack sword = new ItemStack(Material.IRON_SWORD);
                if (isBoss) sword.addUnsafeEnchantment(Enchantment.SHARPNESS, 2);
                eq.setItemInMainHand(sword);
            }
            case ROYAL -> {
                eq.setHelmet(isBoss ? maskManager.createTribalMask(tribe) : new ItemStack(Material.GOLDEN_HELMET));
                eq.setChestplate(new ItemStack(Material.GOLDEN_CHESTPLATE));
                eq.setLeggings(new ItemStack(Material.IRON_LEGGINGS));
                eq.setBoots(new ItemStack(Material.GOLDEN_BOOTS));
                ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
                if (isBoss) {
                    sword.addUnsafeEnchantment(Enchantment.SHARPNESS, 3);
                    sword.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 1);
                }
                eq.setItemInMainHand(sword);
            }
        }

        // Prevent vanilla random drops of custom gear (LootManager handles official drops)
        eq.setHelmetDropChance(0.0f);
        eq.setChestplateDropChance(0.0f);
        eq.setLeggingsDropChance(0.0f);
        eq.setBootsDropChance(0.0f);
        eq.setItemInMainHandDropChance(0.0f);
        eq.setItemInOffHandDropChance(0.0f);
    }

    private ItemStack dyed(Material mat, Color color) {
        ItemStack item = new ItemStack(mat);
        if (item.getItemMeta() instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            item.setItemMeta(meta);
        }
        return item;
    }
}
