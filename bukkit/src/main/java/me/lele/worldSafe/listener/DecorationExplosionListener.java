package me.lele.worldSafe.listener;

import me.lele.worldSafe.compat.EntityTypeMatcher;
import me.lele.worldSafe.compat.MaterialMatcher;
import me.lele.worldSafe.compat.ServerCapabilities;
import me.lele.worldSafe.core.ProtectionPolicy;
import me.lele.worldSafe.core.WorldSelector;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** One listener per configuration, so unprotected sources can veto ambiguous matches. */
public final class DecorationExplosionListener implements Listener {
    private enum Source {
        BED("bedExplosionProtection"), ANCHOR("respawnAnchorExplosionPrevention"),
        TNT("tntExplosionProtection"), CREEPER("creeperExplosionProtection"),
        CRYSTAL("endCrystalExplosionPrevention"), GHAST("ghastExplosionProtection"),
        WITHER("witherExplosionProtection"), CUBE("sulfurCubeExplosionProtection");

        final String key;

        Source(String key) {
            this.key = key;
        }

        static Source from(Entity entity) {
            if (EntityTypeMatcher.matches(entity, "CREEPER")) return CREEPER;
            if (EntityTypeMatcher.matches(entity, "TNT", "TNT_MINECART")) return TNT;
            if (EntityTypeMatcher.matches(entity, "END_CRYSTAL")) return CRYSTAL;
            if (EntityTypeMatcher.matches(entity, "WITHER", "WITHER_SKULL")) return WITHER;
            if (EntityTypeMatcher.matches(entity, "SULFUR_CUBE")) return CUBE;
            if (entity instanceof Fireball && ((Fireball) entity).getShooter() instanceof Ghast) return GHAST;
            return null;
        }
    }

    private final Map<Source, WorldSelector> worlds = new EnumMap<>(Source.class);
    private final ServerCapabilities capabilities;
    private final Consumer<Runnable> nextTick;
    private final List<Blast> pending = new ArrayList<>();
    private boolean cleanupScheduled;

    public DecorationExplosionListener(ServerCapabilities capabilities, Consumer<Runnable> nextTick) {
        this.capabilities = capabilities;
        this.nextTick = nextTick;
    }

    public void enable(String key, List<String> names) {
        for (Source source : Source.values()) {
            if (source.key.equals(key)) {
                worlds.put(source, new WorldSelector(names, WorldSelector::normalize));
            }
        }
    }

    public boolean isActive() {
        return !worlds.isEmpty();
    }

    private boolean enabled(Source source, World world) {
        WorldSelector selector = worlds.get(source);
        return selector != null && world != null && selector.matches(world.getName());
    }

    private static boolean decoration(Entity target) {
        return ProtectionPolicy.isExplosionDecoration("minecraft:" + target.getType().name().toLowerCase(Locale.ROOT));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHangingBreak(HangingBreakEvent event) {
        Entity target = event.getEntity();
        Entity source = event instanceof HangingBreakByEntityEvent
                ? ((HangingBreakByEntityEvent) event).getRemover() : null;
        // Legacy servers may label explosive entities as ENTITY instead of EXPLOSION.
        if (event.getCause() != RemoveCause.EXPLOSION
                && (event.getCause() != RemoveCause.ENTITY || source == null)) return;
        if (!decoration(target)) return;
        if (protects(target, source, event.getCause() == RemoveCause.EXPLOSION)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getCause() != DamageCause.ENTITY_EXPLOSION && event.getCause() != DamageCause.BLOCK_EXPLOSION) return;
        Entity target = event.getEntity();
        if (!decoration(target)) return;
        Entity source = capabilities.getDirectEntity(event);
        if (source == null && event instanceof EntityDamageByEntityEvent) {
            source = ((EntityDamageByEntityEvent) event).getDamager();
        }
        if (source == null && event instanceof EntityDamageByBlockEvent) {
            EntityDamageByBlockEvent byBlock = (EntityDamageByBlockEvent) event;
            BlockState state = capabilities.getDamageBlockState(byBlock);
            Block block = byBlock.getDamager();
            Material type = state != null ? state.getType() : block == null ? null : block.getType();
            if (type != null && !MaterialMatcher.matches(type, "AIR", "CAVE_AIR", "VOID_AIR")) {
                Source kind = MaterialMatcher.matches(type, "BED_BLOCK") ? Source.BED
                        : MaterialMatcher.matches(type, "RESPAWN_ANCHOR") ? Source.ANCHOR : null;
                if (enabled(kind, target.getWorld())) event.setCancelled(true);
                return;
            }
        }
        if (protects(target, source, true)) event.setCancelled(true);
    }

    private boolean protects(Entity target, Entity source, boolean explosion) {
        World world = target.getWorld();
        // Paper may report the shooter or TNT igniter instead of the explosive.
        if (source != null) {
            Source kind = Source.from(source);
            if (kind != null || !explosion) return enabled(kind, world);
            if (source instanceof Ghast) return enabled(Source.GHAST, world);
        }
        if (pending.isEmpty()) return false;
        Location location = target.getLocation();
        boolean matched = false;
        for (Blast blast : pending) {
            if (!blast.reaches(location)) continue;
            if (source != null && (!(blast.origin instanceof TNTPrimed)
                    || !source.equals(((TNTPrimed) blast.origin).getSource()))) continue;
            if (!enabled(blast.source, world)) return false;
            matched = true;
        }
        return matched;
    }

    // Entity damage precedes the final block list. Keep only in-flight sources,
    // including unprotected ones. A single blast may hit many decorations.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPrime(ExplosionPrimeEvent event) {
        Entity entity = event.getEntity();
        if (event.getRadius() > 0) {
            remember(new Blast(Source.from(entity), entity.getLocation(), event.getRadius(), entity));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;
        World.Environment environment = block.getWorld().getEnvironment();
        Source source;
        if (MaterialMatcher.isBed(block) && environment != World.Environment.NORMAL) {
            source = Source.BED;
            block = capabilities.explosionCenter(block);
            if (block == null) return;
        } else if (MaterialMatcher.matches(block, "RESPAWN_ANCHOR") && environment != World.Environment.NETHER) {
            int charges = capabilities.getRespawnAnchorCharges(block);
            if (charges <= 0 || (event.getMaterial() == Material.GLOWSTONE
                    && charges < capabilities.getRespawnAnchorMaximumCharges(block))) return;
            source = Source.ANCHOR;
        } else {
            return;
        }
        remember(new Blast(source, block.getLocation().add(0.5, 0.5, 0.5), 5, block));
    }

    private void remember(Blast blast) {
        if (!cleanupScheduled) {
            nextTick.accept(() -> {
                pending.clear();
                cleanupScheduled = false;
            });
            cleanupScheduled = true;
        }
        pending.add(blast);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockExploded(BlockExplodeEvent event) {
        pending.removeIf(blast -> blast.origin.equals(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityExploded(EntityExplodeEvent event) {
        pending.removeIf(blast -> blast.origin.equals(event.getEntity()));
    }

    private static final class Blast {
        final Source source;
        final Location center;
        final double rangeSquared;
        final Object origin;

        Blast(Source source, Location center, double power, Object origin) {
            this.source = source;
            this.center = center;
            this.rangeSquared = 4 * power * power;
            this.origin = origin;
        }

        boolean reaches(Location location) {
            if (!center.getWorld().equals(location.getWorld()) || center.distanceSquared(location) > rangeSquared) {
                return false;
            }
            // A mere click (e.g. charging an anchor) must never grant protection.
            return !(origin instanceof Block) || MaterialMatcher.matches((Block) origin, "AIR", "CAVE_AIR", "VOID_AIR");
        }
    }
}
