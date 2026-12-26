package ir.tribalraiders.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;

public class CampData {
    private final String id;
    private final TribeType tribe;
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;
    private final int radius;
    private UUID bossUuid;
    private final long createdAt;

    public CampData(String id, TribeType tribe, String worldName, int x, int y, int z, int radius, UUID bossUuid, long createdAt) {
        this.id = id;
        this.tribe = tribe;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.bossUuid = bossUuid;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public TribeType getTribe() { return tribe; }
    public String getWorldName() { return worldName; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public int getRadius() { return radius; }
    public UUID getBossUuid() { return bossUuid; }
    public void setBossUuid(UUID bossUuid) { this.bossUuid = bossUuid; }
    public long getCreatedAt() { return createdAt; }

    public Location toLocation() {
        World w = Bukkit.getWorld(worldName);
        if (w == null) return null;
        return new Location(w, x + 0.5, y, z + 0.5);
    }
}
