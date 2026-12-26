package ir.tribalraiders.item;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.model.TribeType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class MaskManager {

    private final NamespacedKey maskTribeKey;

    public MaskManager(TribalRaidersPlugin plugin) {
        this.maskTribeKey = new NamespacedKey(plugin, "tribal_mask_tribe");
    }

    public ItemStack createTribalMask(TribeType tribe) {
        ItemStack mask = new ItemStack(Material.CARVED_PUMPKIN);
        ItemMeta meta = mask.getItemMeta();
        if (meta != null) {
            meta.displayName(
                    Component.text(tribe.getDefaultName() + " Chief Mask", tribe.getChatColor())
                            .decoration(TextDecoration.ITALIC, false)
                            .decoration(TextDecoration.BOLD, true)
            );
            meta.lore(List.of(
                    Component.text("Ancient mask of the " + tribe.getDefaultName() + ".", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Wear in helmet slot to pass safely among tribes.", NamedTextColor.YELLOW)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Unforgeable Tribal Relic", NamedTextColor.DARK_PURPLE)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            // Paper 1.21.4+ Native Item Model (links to Resource Pack assets/tribalraiders/items/<mask>.json)
            meta.setItemModel(new NamespacedKey("tribalraiders", tribe.getMaskModelKey()));

            // Equippable on Head without annoying pumpkin blur overlay
            EquippableComponent equippable = meta.getEquippable();
            equippable.setSlot(EquipmentSlot.HEAD);
            equippable.setCameraOverlay(null);
            meta.setEquippable(equippable);

            // Unforgeable PDC verification tag
            meta.getPersistentDataContainer().set(maskTribeKey, PersistentDataType.STRING, tribe.name());
            mask.setItemMeta(meta);
        }
        return mask;
    }

    public boolean isValidMask(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(maskTribeKey, PersistentDataType.STRING);
    }

    public TribeType getMaskTribe(ItemStack item) {
        if (!isValidMask(item)) return null;
        String val = item.getItemMeta().getPersistentDataContainer().get(maskTribeKey, PersistentDataType.STRING);
        return TribeType.fromString(val);
    }

    public boolean isWearingValidMask(Player player, TribeType observerTribe, boolean preventAllTribes) {
        ItemStack helmet = player.getInventory().getHelmet();
        if (!isValidMask(helmet)) return false;
        if (preventAllTribes) return true;
        return getMaskTribe(helmet) == observerTribe;
    }
}
