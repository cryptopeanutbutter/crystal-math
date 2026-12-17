package com.example.beaconredeemer;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

public final class BeaconProximityChecker {

    private final int radius;

    public BeaconProximityChecker(int radius) {
        this.radius = Math.max(radius, 0);
    }

    public int getRadius() {
        return radius;
    }

    public boolean isNearBeacon(Location origin) {
        if (origin == null) {
            return false;
        }
        World world = origin.getWorld();
        if (world == null) {
            return false;
        }
        if (radius <= 0) {
            return world.getBlockAt(origin).getType() == Material.BEACON;
        }

        int baseX = origin.getBlockX();
        int baseY = origin.getBlockY();
        int baseZ = origin.getBlockZ();

        int minY = Math.max(world.getMinHeight(), baseY - radius);
        int maxY = Math.min(world.getMaxHeight() - 1, baseY + radius);

        for (int x = baseX - radius; x <= baseX + radius; x++) {
            for (int z = baseZ - radius; z <= baseZ + radius; z++) {
                for (int y = minY; y <= maxY; y++) {
                    if (world.getBlockAt(x, y, z).getType() == Material.BEACON) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
