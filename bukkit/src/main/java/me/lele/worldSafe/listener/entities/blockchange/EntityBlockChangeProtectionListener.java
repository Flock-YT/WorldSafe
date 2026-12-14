package me.lele.worldSafe.listener.entities.blockchange;

import me.lele.worldSafe.compat.EntityTypeMatcher;
import me.lele.worldSafe.core.MobBlockChanges;
import me.lele.worldSafe.listener.WorldScopedFeature;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityChangeBlockEvent;

import java.util.List;
import java.util.Locale;

public class EntityBlockChangeProtectionListener extends WorldScopedFeature {

    private final String entityType;
    private final String actor;

    public EntityBlockChangeProtectionListener(List<String> worlds, String entityType) {
        super(worlds);
        this.entityType = entityType;
        this.actor = entityType.toLowerCase(Locale.ROOT);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (!EntityTypeMatcher.matches(event.getEntity(), entityType) || !isWorldEnabled(getWorld(event.getBlock()))) {
            return;
        }
        String before = path(event.getBlock().getType());
        String after = path(event.getTo());
        if (MobBlockChanges.matches(actor, before, after)) {
            event.setCancelled(true);
        }
    }

    private static String path(Material material) {
        String name = material.name().toLowerCase(Locale.ROOT);
        if (name.startsWith("legacy_")) name = name.substring(7);
        switch (name) {
            case "grass": return Material.getMaterial("GRASS_BLOCK") == null ? "grass_block" : "grass";
            case "long_grass": return "short_grass";
            case "crops": return "wheat";
            case "carrot": return "carrots";
            case "potato": return "potatoes";
            case "beetroot_block": return "beetroots";
            case "monster_eggs": return "infested";
            case "smooth_brick": return "stone_bricks";
            default: return name;
        }
    }
}
