package me.lele.worldSafe.listener.blocks.other;

import me.lele.worldSafe.compat.EntityTypeMatcher;
import me.lele.worldSafe.compat.MaterialMatcher;
import me.lele.worldSafe.listener.WorldScopedFeature;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.EntityBlockFormEvent;

import java.util.List;

public final class SulfurCubeWaterFreezingPreventionListener extends WorldScopedFeature {
    public SulfurCubeWaterFreezingPreventionListener(List<String> worlds) {
        super(worlds);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFreeze(EntityBlockFormEvent event) {
        if (EntityTypeMatcher.matches(event.getEntity(), "SULFUR_CUBE")
                && MaterialMatcher.matches(event.getBlock(), "WATER")
                && MaterialMatcher.matches(event.getNewState(), "FROSTED_ICE")
                && isWorldEnabled(getWorld(event.getBlock()))) {
            event.setCancelled(true);
        }
    }
}
