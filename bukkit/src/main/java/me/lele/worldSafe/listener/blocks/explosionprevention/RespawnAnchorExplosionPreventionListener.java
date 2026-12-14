package me.lele.worldSafe.listener.blocks.explosionprevention;

import me.lele.worldSafe.compat.BlockExplosionSourceResolver;
import me.lele.worldSafe.compat.RespawnAnchorUse;
import me.lele.worldSafe.compat.ServerCapabilities;
import me.lele.worldSafe.listener.WorldScopedFeature;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

public class RespawnAnchorExplosionPreventionListener extends WorldScopedFeature {

    private final ServerCapabilities capabilities;
    private final BlockExplosionSourceResolver sourceResolver;

    public RespawnAnchorExplosionPreventionListener(List<String> worlds) {
        this(worlds, ServerCapabilities.detect());
    }

    public RespawnAnchorExplosionPreventionListener(List<String> worlds, ServerCapabilities capabilities) {
        super(worlds);
        this.capabilities = capabilities;
        this.sourceResolver = new BlockExplosionSourceResolver(capabilities);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnchorUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (isWorldEnabled(getWorld(block)) && RespawnAnchorUse.explodes(event, capabilities)) {
            sourceResolver.remember(block);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawnAnchorExplosion(BlockExplodeEvent event) {
        if (!isWorldEnabled(getWorld(event.getBlock()))) {
            return;
        }
        if (sourceResolver.isSource(event, "RESPAWN_ANCHOR")) {
            event.blockList().clear();
        }
    }
}
