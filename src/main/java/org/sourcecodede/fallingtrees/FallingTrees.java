package Chishiri.fallingTrees;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.Location;
import org.bukkit.enchantments.Enchantment;

import java.util.HashSet;
import java.util.Set;

public final class FallingTrees extends JavaPlugin implements Listener {

    private final Set<Location> placedLogs = new HashSet<>();
    private static final int RAD = 4;
    // Order of oaks matter for tree typing due to the string methods used
    private static final String[] WOODS = {"DARK_OAK", "PALE_OAK", "OAK", "SPRUCE", "BIRCH", "JUNGLE", "ACACIA", "MANGROVE", "CHERRY", "CRIMSON", "WARPED", "MUSHROOM"};

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onBlockPlaced(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (isTrunk(block)) {
            placedLogs.add(block.getLocation());
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();

        // Removing logs from list if they were placed
        if (placedLogs.contains(block.getLocation())) {
            placedLogs.remove(block.getLocation());
        }
        else if (isTrunk(block)) {
            breakTree(block, tool);
        }
    }

    private void breakTree(Block startBlock, ItemStack tool) {
        String toBreakType = getTreeType(startBlock);
        if (toBreakType.isEmpty()) return;

        boolean hasFoliage = false;
        Set<Block> toBreak = new HashSet<>();

        Location origin = startBlock.getLocation();

        for (int dx = -RAD; dx <= RAD; dx++) {
            for (int dy = 0; dy <= 20; dy++) {
                for (int dz = -RAD; dz <= RAD; dz++) {
                    Location checkLoc = origin.clone().add(dx, dy, dz);
                    // Don't remove placed blocks
                    if (placedLogs.contains(checkLoc)) continue;

                    Block current = checkLoc.getBlock();
                    String currentType = getTreeType(current);
                    // Only remove tree parts
                    if (currentType.isEmpty()) continue;

                    // Shroomlights can be both crimson or warped shrooms and need special handling
                    if (currentType.equals("SHROOMLIGHT")) {
                        if (!isNether(toBreakType)) continue;
                    }
                    // Trying to make the plugin less bulldozing when using it
                    else {
                        if (!currentType.equals(toBreakType)) continue;
                    }

                    toBreak.add(current);
                    // Is used to not break constructions. Won't work 100% for artificial trees but hashmap should until server reset
                    if (isFoliage(current)) {
                        hasFoliage = true;
                    }
                }
            }
        }

        if (!hasFoliage) return;

        // Allows for shears and silk touch to harvest leaves
        if (tool != null && tool.getItemMeta() != null && tool.getItemMeta().hasEnchantable()) {
            tool = tool.clone();
            tool.addEnchantment(Enchantment.UNBREAKING, 1);
        }

        for (Block block : toBreak) {
            block.breakNaturally(tool);
        }
    }

    // get tree flavor
    private String getTreeType(Block block) {
        String name = block.getType().name();

        for (String wood : WOODS) {
            if (name.contains(wood)) return wood;
        }

        if (name.equals("NETHER_WART_BLOCK")) return "CRIMSON";

        // Shroomlights can be both crimson or warped shrooms and need special handling
        if (name.equals("SHROOMLIGHT")) return name;

        return "";
    }

    // Booleans
    private boolean isTrunk(Block block) {
        String name = block.getType().name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_ROOTS") || name.endsWith("_STEM");
    }

    private boolean isFoliage(Block block) {
        String name = block.getType().name();
        return name.endsWith("_LEAVES") || name.endsWith("SHROOM_BLOCK") || name.endsWith("WART_BLOCK") || name.equals("SHROOMLIGHT");
    }

    private boolean isNether(String type) {
        return type.equals("WARPED") || type.equals("CRIMSON");
    }
}
