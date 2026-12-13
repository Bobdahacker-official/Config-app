package mc.bambu;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;

/** Apply the course update once, after the original generator has finished. */
final class RouteRepair {
    private final World world;

    RouteRepair(World world) {
        this.world = world;
    }

    void apply(BambuMC plugin) {
        NamespacedKey key = new NamespacedKey(plugin, "routes_42");
        var state = world.getPersistentDataContainer();
        if (state.has(key, PersistentDataType.BYTE)) return;

        // Each lit dock stands two blocks above its approach lane.
        dock(572, Material.ORANGE_CONCRETE);
        dock(-544, Material.PURPLE_CONCRETE);
        for (int z = -621; z >= -625; z--)
            for (int x = -1; x <= 1; x++)
                replace(x, 223, z, Material.PRISMARINE_BRICKS, Material.SEA_LANTERN);

        // Join the start bridge to the first coloured pad over the pool.
        for (int x = -2; x <= 2; x++)
            replace(x, 224, 580, Material.WATER, Material.BAMBOO_PLANKS);
        Material[] colours = {Material.LIME_CONCRETE, Material.ORANGE_CONCRETE,
            Material.CYAN_CONCRETE, Material.MAGENTA_CONCRETE, Material.YELLOW_CONCRETE,
            Material.RED_CONCRETE, Material.BLUE_CONCRETE, Material.PINK_CONCRETE};
        for (int i = 0; i < 55; i++) {
            double angle = (i + 0.5) * Math.PI / 20;
            int x = (int)Math.round(18 * Math.sin(angle));
            int z = 600 - (int)Math.round(18 * Math.cos(angle));
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    replace(x + dx, 225 + i / 3, z + dz, Material.AIR, colours[i / 7]);
        }

        // Follow the curve of the last five rises, leaving three blocks of headroom.
        for (int i = 188; i < 208; i++) {
            int x = (int)Math.round(10 * Math.sin(i / 10.0));
            int z = 370 - (int)Math.round(10 * Math.cos(i / 10.0));
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    replace(x + dx, 276, z + dz, Material.BAMBOO_MOSAIC, Material.AIR);
        }
        // Bridge the old rectangular cutout and give the final step a clear exit.
        for (int x = 6; x <= 12; x++)
            for (int z = 375; z <= 378; z++)
                replace(x, 276, z, Material.AIR, z == 375 ? Material.SEA_LANTERN : Material.BAMBOO_MOSAIC);
        state.set(key, PersistentDataType.BYTE, (byte)1);
        plugin.getLogger().info("Applied 4.2 lookout and adventure route repairs");
    }

    private void dock(int x, Material colour) {
        for (int offset = -2; offset <= 2; offset++)
            for (int z = 19; z <= 20; z++)
                replace(x + offset, 224, z, Material.AIR, colour);
    }

    private void replace(int x, int y, int z, Material previous, Material next) {
        Block block = world.getBlockAt(x, y, z);
        if (block.getType() == previous) block.setType(next, false);
    }
}
