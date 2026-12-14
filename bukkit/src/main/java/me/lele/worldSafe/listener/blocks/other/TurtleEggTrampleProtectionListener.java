package me.lele.worldSafe.listener.blocks.other;

import me.lele.worldSafe.compat.MaterialMatcher;
import me.lele.worldSafe.listener.WorldScopedFeature;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

public final class TurtleEggTrampleProtectionListener extends WorldScopedFeature {
    public TurtleEggTrampleProtectionListener(List<String> worlds) {
        super(worlds);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerStep(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL && MaterialMatcher.matches(event.getClickedBlock(), "TURTLE_EGG")
                && isWorldEnabled(getWorld(event.getClickedBlock()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onMobStep(EntityInteractEvent event) {
        if (MaterialMatcher.matches(event.getBlock(), "TURTLE_EGG") && isWorldEnabled(getWorld(event.getBlock()))) {
            event.setCancelled(true);
        }
    }
}
