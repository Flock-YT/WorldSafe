package me.lele.worldSafe.listener.entities.explosionprevention;

import me.lele.worldSafe.compat.EntityTypeMatcher;
import me.lele.worldSafe.listener.WorldScopedFeature;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;

import java.util.List;

public class CreeperExplosionProtectionListener extends WorldScopedFeature {

    public CreeperExplosionProtectionListener(List<String> worlds) {
        super(worlds);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreeperExplode(EntityExplodeEvent event) {
        if (event.getEntityType() == EntityType.CREEPER && isWorldEnabled(event.getLocation())) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        // Older Bukkit versions report ENTITY even when a creeper caused the explosion.
        if ((event.getCause() == RemoveCause.EXPLOSION || event.getCause() == RemoveCause.ENTITY)
                && protectsDecoration(event.getRemover(), event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (event.getCause() == DamageCause.ENTITY_EXPLOSION
                && protectsDecoration(event.getDamager(), event.getEntity())) {
            event.setCancelled(true);
        }
    }

    private boolean protectsDecoration(Entity source, Entity target) {
        return source != null && source.getType() == EntityType.CREEPER
                && EntityTypeMatcher.matches(target, "ITEM_FRAME", "GLOW_ITEM_FRAME", "PAINTING")
                && isWorldEnabled(getWorld(target));
    }
}
