package me.lele.worldSafe.listener.blocks.other;

import me.lele.worldSafe.compat.MaterialMatcher;
import me.lele.worldSafe.listener.WorldScopedFeature;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;

import java.util.List;

public final class BrittleIceTrampleProtectionListener extends WorldScopedFeature {
    public BrittleIceTrampleProtectionListener(List<String> worlds) {
        super(worlds);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onStep(EntityChangeBlockEvent event) {
        if (MaterialMatcher.matches(event.getBlock(), "BRITTLE_ICE")
                && MaterialMatcher.matches(event.getTo(), "BRITTLE_ICE")
                && isWorldEnabled(getWorld(event.getBlock()))) {
            event.setCancelled(true);
        }
    }

    // The final crack and cracks propagated from adjacent ice have no entity.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCrack(BlockFadeEvent event) {
        if (MaterialMatcher.matches(event.getBlock(), "BRITTLE_ICE")
                && MaterialMatcher.matches(event.getNewState(), "BRITTLE_ICE", "AIR")
                && isWorldEnabled(getWorld(event.getBlock()))) {
            event.setCancelled(true);
        }
    }
}
