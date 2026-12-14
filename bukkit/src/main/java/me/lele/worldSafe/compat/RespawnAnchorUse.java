package me.lele.worldSafe.compat;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.player.PlayerInteractEvent;

public final class RespawnAnchorUse {
    private RespawnAnchorUse() { }

    public static boolean explodes(PlayerInteractEvent event, ServerCapabilities capabilities) {
        Block block = event.getClickedBlock();
        if (!MaterialMatcher.matches(block, "RESPAWN_ANCHOR")
                || block.getWorld().getEnvironment() == World.Environment.NETHER) {
            return false;
        }
        int charges = capabilities.getRespawnAnchorCharges(block);
        if (charges <= 0) return false;
        int maximum = capabilities.getRespawnAnchorMaximumCharges(block);
        if (maximum > 0 && charges >= maximum) return true;
        // Vanilla passes the main-hand interaction through to the other hand for charging.
        return event.getMaterial() != Material.GLOWSTONE && !capabilities.hasOffHandFuel(event);
    }
}
