package me.lele.worldSafe.listener;

import me.lele.worldSafe.listener.entities.explosionprevention.CreeperExplosionProtectionListener;
import me.lele.worldSafe.compat.ServerCapabilities;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Hanging;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CreeperExplosionProtectionTest {
    private final DecorationExplosionListener listener =
            new DecorationExplosionListener(ServerCapabilities.detect(), task -> {});

    CreeperExplosionProtectionTest() {
        listener.enable("creeperExplosionProtection", Collections.singletonList("enabled"));
    }
    private final World world = mock(World.class);
    private final Entity creeper = entity(Entity.class, EntityType.CREEPER);

    @ParameterizedTest
    @ValueSource(strings = {"ITEM_FRAME", "GLOW_ITEM_FRAME", "PAINTING"})
    void protectsDecorationsOnBothEventPathsOnlyInConfiguredWorlds(String name) {
        EntityType type = mock(EntityType.class);
        when(type.name()).thenReturn(name);
        Hanging target = entity(Hanging.class, type);
        when(world.getName()).thenReturn("enabled");
        assertTrue(brokenByCreeperIsCancelled(target));
        assertTrue(damageCancelled(creeper, target, DamageCause.ENTITY_EXPLOSION));

        HangingBreakByEntityEvent explosion = mock(HangingBreakByEntityEvent.class);
        when(explosion.getCause()).thenReturn(RemoveCause.EXPLOSION);
        when(explosion.getRemover()).thenReturn(creeper);
        when(explosion.getEntity()).thenReturn(target);
        listener.onHangingBreak(explosion);
        verify(explosion).setCancelled(true);

        when(world.getName()).thenReturn("other");
        assertFalse(brokenByCreeperIsCancelled(target));
        assertFalse(damageCancelled(creeper, target, DamageCause.ENTITY_EXPLOSION));
    }

    @Test
    void leavesOtherSourcesAndTargetsAlone() {
        when(world.getName()).thenReturn("enabled");
        Hanging frame = entity(Hanging.class, EntityType.ITEM_FRAME);
        for (Entity source : new Entity[] {entity(Entity.class, EntityType.PLAYER),
                entity(Entity.class, EntityType.PRIMED_TNT), null}) {
            HangingBreakByEntityEvent event = new HangingBreakByEntityEvent(frame, source);
            listener.onHangingBreak(event);
            assertFalse(event.isCancelled());
            if (source != null) {
                assertFalse(damageCancelled(source, frame, DamageCause.ENTITY_EXPLOSION));
            }
        }
        assertFalse(damageCancelled(creeper, frame, DamageCause.ENTITY_ATTACK));
        assertFalse(brokenByCreeperIsCancelled(entity(Hanging.class, EntityType.LEASH_HITCH)));
        for (EntityType type : new EntityType[] {EntityType.PLAYER, EntityType.PIG, EntityType.DROPPED_ITEM}) {
            assertFalse(damageCancelled(creeper, entity(Entity.class, type), DamageCause.ENTITY_EXPLOSION));
        }
    }

    @Test
    void clearsOnlyBlocksWithoutCancellingTheExplosion() {
        when(world.getName()).thenReturn("enabled");
        List<Block> blocks = new ArrayList<Block>();
        blocks.add(mock(Block.class));
        EntityExplodeEvent event = new EntityExplodeEvent(creeper, new Location(world, 0, 64, 0), blocks, 1);
        new CreeperExplosionProtectionListener(Collections.singletonList("enabled")).onCreeperExplode(event);
        assertTrue(blocks.isEmpty());
        assertFalse(event.isCancelled());
    }

    private boolean brokenByCreeperIsCancelled(Hanging target) {
        HangingBreakByEntityEvent event = new HangingBreakByEntityEvent(target, creeper);
        listener.onHangingBreak(event);
        return event.isCancelled();
    }

    private boolean damageCancelled(Entity source, Entity target, DamageCause cause) {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(source, target, cause, 5.0);
        listener.onEntityDamage(event);
        return event.isCancelled();
    }

    private <T extends Entity> T entity(Class<T> kind, EntityType type) {
        T result = mock(kind);
        when(result.getWorld()).thenReturn(world);
        when(result.getType()).thenReturn(type);
        return result;
    }
}
