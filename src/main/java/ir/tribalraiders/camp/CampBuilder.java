package ir.tribalraiders.camp;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.loot.LootManager;
import ir.tribalraiders.model.TribeType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Banner;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.DyeColor;

import java.util.ArrayDeque;
import java.util.Queue;

public class CampBuilder {

    private final TribalRaidersPlugin plugin;
    private final ConfigManager config;
    private final LootManager lootManager;

    private record BlockPlacement(Location loc, Material material, boolean isChest, boolean isBanner, TribeType tribe) {}

    public CampBuilder(TribalRaidersPlugin plugin, ConfigManager config, LootManager lootManager) {
        this.plugin = plugin;
        this.config = config;
        this.lootManager = lootManager;
    }

    public void buildCampAsyncSafe(Location center, TribeType tribe, Runnable onComplete) {
        World w = center.getWorld();
        if (w == null) return;

        Queue<BlockPlacement> queue = new ArrayDeque<>();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        // 1. Flatten small central ground pad (radius 7)
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                if (dx * dx + dz * dz <= 52) {
                    queue.add(new BlockPlacement(new Location(w, cx + dx, cy - 1, cz + dz),
                            (tribe == TribeType.ROYAL) ? Material.STONE_BRICKS : Material.COARSE_DIRT, false, false, tribe));
                    for (int dy = 0; dy <= 5; dy++) {
                        queue.add(new BlockPlacement(new Location(w, cx + dx, cy + dy, cz + dz), Material.AIR, false, false, tribe));
                    }
                }
            }
        }

        // 2. Central Campfire & Logs
        queue.add(new BlockPlacement(new Location(w, cx, cy, cz), Material.CAMPFIRE, false, false, tribe));
        queue.add(new BlockPlacement(new Location(w, cx + 2, cy, cz), Material.OAK_LOG, false, false, tribe));
        queue.add(new BlockPlacement(new Location(w, cx - 2, cy, cz), Material.OAK_LOG, false, false, tribe));

        // 3. Tribal Tent (North side)
        Material wool = tribe.getTentWool();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -6; dz <= -3; dz++) {
                if (Math.abs(dx) == 2 || dz == -6) {
                    queue.add(new BlockPlacement(new Location(w, cx + dx, cy, cz + dz), wool, false, false, tribe));
                    queue.add(new BlockPlacement(new Location(w, cx + dx, cy + 1, cz + dz), wool, false, false, tribe));
                }
                if (Math.abs(dx) <= 1) {
                    queue.add(new BlockPlacement(new Location(w, cx + dx, cy + 2, cz + dz), wool, false, false, tribe));
                }
            }
        }

        // 4. Loot Chests & Barrels inside/near tent
        queue.add(new BlockPlacement(new Location(w, cx, cy, cz - 5), Material.CHEST, true, false, tribe));
        queue.add(new BlockPlacement(new Location(w, cx + 1, cy, cz - 5), Material.BARREL, false, false, tribe));

        // 5. Tribal Perimeter Fence with entrances
        Material fenceMat = (tribe == TribeType.WARRIOR || tribe == TribeType.ROYAL) ? Material.COBBLESTONE_WALL : Material.OAK_FENCE;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist >= 6.4 && dist <= 7.4) {
                    if (Math.abs(dx) <= 1 && dz > 0) continue; // South gate
                    queue.add(new BlockPlacement(new Location(w, cx + dx, cy, cz + dz), fenceMat, false, false, tribe));
                }
            }
        }

        // 6. Tribe-specific signature structure
        switch (tribe) {
            case ARCHER -> buildWatchtower(queue, w, cx + 4, cy, cz + 3, tribe);
            case RIDER -> buildStable(queue, w, cx - 5, cy, cz + 2, tribe);
            case ROYAL -> {
                queue.add(new BlockPlacement(new Location(w, cx, cy, cz - 3), Material.GOLD_BLOCK, false, false, tribe));
                queue.add(new BlockPlacement(new Location(w, cx + 3, cy, cz - 4), Material.CHEST, true, false, tribe));
            }
            default -> {}
        }

        // 7. Tribal Banner at entrance
        Material bannerMat = Material.matchMaterial(tribe.getBannerColor().name() + "_BANNER");
        if (bannerMat == null) bannerMat = Material.RED_BANNER;
        queue.add(new BlockPlacement(new Location(w, cx + 2, cy, cz + 6), bannerMat, false, true, tribe));
        queue.add(new BlockPlacement(new Location(w, cx - 2, cy, cz + 6), bannerMat, false, true, tribe));

        int perTick = Math.max(5, config.main().getInt("spawning.camp-build-blocks-per-tick", 25));

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            int placed = 0;
            while (!queue.isEmpty() && placed < perTick) {
                BlockPlacement bp = queue.poll();
                Block b = bp.loc().getBlock();
                b.setType(bp.material(), false);
                if (bp.isChest() && b.getState() instanceof Chest chest) {
                    lootManager.populateCampChest(chest.getBlockInventory(), bp.tribe());
                } else if (bp.isBanner() && b.getState() instanceof Banner banner) {
                    banner.addPattern(new Pattern(DyeColor.BLACK, PatternType.BORDER));
                    banner.addPattern(new Pattern(DyeColor.WHITE, PatternType.SKULL));
                    banner.update();
                }
                placed++;
            }
            if (queue.isEmpty()) {
                task.cancel();
                if (onComplete != null) onComplete.run();
            }
        }, 1L, 1L);
    }

    private void buildWatchtower(Queue<BlockPlacement> q, World w, int x, int y, int z, TribeType t) {
        for (int dy = 0; dy < 5; dy++) {
            q.add(new BlockPlacement(new Location(w, x, y + dy, z), Material.OAK_FENCE, false, false, t));
            q.add(new BlockPlacement(new Location(w, x + 2, y + dy, z), Material.OAK_FENCE, false, false, t));
            q.add(new BlockPlacement(new Location(w, x, y + dy, z + 2), Material.OAK_FENCE, false, false, t));
            q.add(new BlockPlacement(new Location(w, x + 2, y + dy, z + 2), Material.OAK_FENCE, false, false, t));
        }
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                q.add(new BlockPlacement(new Location(w, x + dx, y + 4, z + dz), Material.OAK_PLANKS, false, false, t));
            }
        }
    }

    private void buildStable(Queue<BlockPlacement> q, World w, int x, int y, int z, TribeType t) {
        q.add(new BlockPlacement(new Location(w, x, y, z), Material.HAY_BLOCK, false, false, t));
        q.add(new BlockPlacement(new Location(w, x + 1, y, z), Material.HAY_BLOCK, false, false, t));
        q.add(new BlockPlacement(new Location(w, x, y, z + 1), Material.WATER_CAULDRON, false, false, t));
    }
}
