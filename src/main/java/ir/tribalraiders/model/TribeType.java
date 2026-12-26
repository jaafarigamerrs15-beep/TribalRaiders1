package ir.tribalraiders.model;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Material;

public enum TribeType {
    WILD("Wild Tribe", "wild_mask", NamedTextColor.GOLD, Color.fromRGB(110, 68, 38), DyeColor.BROWN, Material.BROWN_WOOL),
    ARCHER("Archer Tribe", "archer_mask", NamedTextColor.GREEN, Color.fromRGB(56, 94, 48), DyeColor.GREEN, Material.GREEN_WOOL),
    WARRIOR("Warrior Tribe", "warrior_mask", NamedTextColor.GRAY, Color.fromRGB(130, 135, 145), DyeColor.LIGHT_GRAY, Material.LIGHT_GRAY_WOOL),
    RIDER("Rider Tribe", "rider_mask", NamedTextColor.RED, Color.fromRGB(145, 36, 36), DyeColor.RED, Material.RED_WOOL),
    ROYAL("Royal Tribe", "royal_mask", NamedTextColor.YELLOW, Color.fromRGB(230, 185, 45), DyeColor.YELLOW, Material.YELLOW_WOOL);

    private final String defaultName;
    private final String maskModelKey;
    private final NamedTextColor chatColor;
    private final Color armorColor;
    private final DyeColor bannerColor;
    private final Material tentWool;

    TribeType(String defaultName, String maskModelKey, NamedTextColor chatColor, Color armorColor, DyeColor bannerColor, Material tentWool) {
        this.defaultName = defaultName;
        this.maskModelKey = maskModelKey;
        this.chatColor = chatColor;
        this.armorColor = armorColor;
        this.bannerColor = bannerColor;
        this.tentWool = tentWool;
    }

    public String getDefaultName() { return defaultName; }
    public String getMaskModelKey() { return maskModelKey; }
    public NamedTextColor getChatColor() { return chatColor; }
    public Color getArmorColor() { return armorColor; }
    public DyeColor getBannerColor() { return bannerColor; }
    public Material getTentWool() { return tentWool; }

    public static TribeType fromString(String name) {
        if (name == null) return null;
        try {
            return TribeType.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
