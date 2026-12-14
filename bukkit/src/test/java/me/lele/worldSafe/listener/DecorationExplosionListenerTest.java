package me.lele.worldSafe.listener;

import me.lele.worldSafe.compat.ServerCapabilities;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DecorationExplosionListenerTest {
    private final World world = mock(World.class);
    private final List<Runnable> cleanup = new ArrayList<>();
    private final ServerCapabilities capabilities = mock(ServerCapabilities.class);
    private final DecorationExplosionListener listener = new DecorationExplosionListener(capabilities, cleanup::add);

    DecorationExplosionListenerTest() {
        when(world.getName()).thenReturn("test");
        when(world.getEnvironment()).thenReturn(World.Environment.THE_END);
    }

    private void enable(String feature) {
        listener.enable(feature, Collections.singletonList("test"));
    }

    private <T extends Entity> T entity(Class<T> kind, String name, double x) {
        T target = mock(kind);
        EntityType type = mock(EntityType.class);
        when(type.name()).thenReturn(name);
        when(target.getType()).thenReturn(type);
        when(target.getWorld()).thenReturn(world);
        when(target.getLocation()).thenReturn(new Location(world, x, 64.5, 0.5));
        return target;
    }

    @ParameterizedTest
    @CsvSource({"TNT,tntExplosionProtection", "PRIMED_TNT,tntExplosionProtection",
            "MINECART_TNT,tntExplosionProtection", "TNT_MINECART,tntExplosionProtection",
            "CREEPER,creeperExplosionProtection", "ENDER_CRYSTAL,endCrystalExplosionPrevention",
            "END_CRYSTAL,endCrystalExplosionPrevention", "FIREBALL,ghastExplosionProtection",
            "WITHER,witherExplosionProtection", "WITHER_SKULL,witherExplosionProtection",
            "SULFUR_CUBE,sulfurCubeExplosionProtection", "SULPHUR_CUBE,sulfurCubeExplosionProtection"})
    void protectsOnlyDecorationsFromTheConfiguredSource(String name, String feature) {
        Entity source = entity(Entity.class, name, 0);
        if ("FIREBALL".equals(name)) {
            Fireball fireball = entity(Fireball.class, name, 0);
            Ghast ghast = mock(Ghast.class);
            when(fireball.getShooter()).thenReturn(ghast);
            source = fireball;
        }
        Entity stand = entity(Entity.class, "ARMOR_STAND", 1);
        assertFalse(damage(source, stand));
        enable(feature);
        assertTrue(damage(source, stand));
        for (String type : new String[] {"ITEM_FRAME", "GLOW_ITEM_FRAME", "PAINTING"}) {
            Hanging target = entity(Hanging.class, type, 1);
            HangingBreakByEntityEvent event = new HangingBreakByEntityEvent(target, source);
            listener.onHangingBreak(event);
            assertTrue(event.isCancelled());
            assertTrue(damage(source, target));
        }
        for (String type : new String[] {"PLAYER", "PIG", "DROPPED_ITEM", "MINECART", "BOAT"}) {
            assertFalse(damage(source, entity(Entity.class, type, 1)));
        }
        assertFalse(damage(entity(Fireball.class, "FIREBALL", 0), stand));
        when(world.getName()).thenReturn("other");
        assertFalse(damage(source, stand));
    }

    private HangingBreakByEntityEvent explosionBy(Entity source) {
        HangingBreakByEntityEvent event = mock(HangingBreakByEntityEvent.class);
        Hanging frame = entity(Hanging.class, "ITEM_FRAME", 1);
        when(event.getEntity()).thenReturn(frame);
        when(event.getCause()).thenReturn(RemoveCause.EXPLOSION);
        when(event.getRemover()).thenReturn(source);
        listener.onHangingBreak(event);
        return event;
    }

    @Test void indirectExplosionCanReportTheGhastOrTntIgniter() {
        enable("ghastExplosionProtection");
        Ghast ghast = entity(Ghast.class, "GHAST", 20);
        verify(explosionBy(ghast)).setCancelled(true);
        Player player = entity(Player.class, "PLAYER", 3);
        TNTPrimed tnt = entity(TNTPrimed.class, "TNT", 0);
        when(tnt.getSource()).thenReturn(player);
        enable("tntExplosionProtection");
        verify(explosionBy(player), never()).setCancelled(true);
        listener.onPrime(new ExplosionPrimeEvent(tnt, 4, false));
        verify(explosionBy(player)).setCancelled(true);
        verify(explosionBy(entity(Player.class, "PLAYER", 3)), never()).setCancelled(true);
        HangingBreakByEntityEvent manual =
                new HangingBreakByEntityEvent(entity(Hanging.class, "ITEM_FRAME", 1), player);
        listener.onHangingBreak(manual);
        assertFalse(manual.isCancelled());
        listener.onEntityExploded(new EntityExplodeEvent(tnt, tnt.getLocation(), new ArrayList<>(), 1));
        verify(explosionBy(player), never()).setCancelled(true);
    }

    @Test void directSourceWinsOverTheReportedOwnerAndOtherWorldsAreIsolated() {
        enable("tntExplosionProtection");
        Entity tnt = entity(Entity.class, "TNT", 0);
        Entity player = entity(Player.class, "PLAYER", 0);
        Entity stand = entity(Entity.class, "ARMOR_STAND", 1);
        EntityDamageByEntityEvent hit =
                new EntityDamageByEntityEvent(player, stand, DamageCause.ENTITY_EXPLOSION, 3);
        when(capabilities.getDirectEntity(hit)).thenReturn(tnt);
        listener.onEntityDamage(hit);
        assertTrue(hit.isCancelled());

        listener.onPrime(new ExplosionPrimeEvent(tnt, 4, false));
        Hanging painting = entity(Hanging.class, "PAINTING", 1);
        World other = mock(World.class);
        when(painting.getLocation()).thenReturn(new Location(other, 1, 64.5, 0.5));
        HangingBreakEvent event = new HangingBreakEvent(painting, RemoveCause.EXPLOSION);
        listener.onHangingBreak(event);
        assertFalse(event.isCancelled());
    }

    @Test void threeOverlappingSourcesMustAllBeProtectedForAnonymousDamage() {
        enable("bedExplosionProtection");
        enable("tntExplosionProtection");
        Block bed = use("BED_BLOCK", null, 0);
        when(bed.getType()).thenReturn(Material.AIR);
        listener.onPrime(new ExplosionPrimeEvent(entity(Entity.class, "TNT", 0), 4, false));
        assertTrue(anonymous(1));
        Entity creeper = entity(Entity.class, "CREEPER", 0);
        listener.onPrime(new ExplosionPrimeEvent(creeper, 3, false));
        assertFalse(anonymous(1));
        listener.onEntityExploded(new EntityExplodeEvent(creeper, creeper.getLocation(), new ArrayList<>(), 1));
        assertTrue(anonymous(1));
    }

    private boolean damage(Entity source, Entity target) {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(source, target, DamageCause.ENTITY_EXPLOSION, 3);
        listener.onEntityDamage(event);
        return event.isCancelled();
    }

    private boolean anonymous(double x) {
        HangingBreakEvent event = new HangingBreakEvent(entity(Hanging.class, "PAINTING", x), RemoveCause.EXPLOSION);
        listener.onHangingBreak(event);
        return event.isCancelled();
    }

    private Block use(String type, Material held, int charges) {
        Block block = mock(Block.class);
        Material material = mock(Material.class);
        when(material.name()).thenReturn(type);
        when(block.getType()).thenReturn(material);
        when(block.getWorld()).thenReturn(world);
        when(block.getLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(capabilities.explosionCenter(block)).thenReturn(block);
        when(capabilities.getRespawnAnchorCharges(block)).thenReturn(charges);
        when(capabilities.getRespawnAnchorMaximumCharges(block)).thenReturn(4);
        PlayerInteractEvent click = mock(PlayerInteractEvent.class);
        when(click.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
        when(click.getClickedBlock()).thenReturn(block);
        when(click.getMaterial()).thenReturn(held);
        listener.onBlockUse(click);
        return block;
    }

    @ParameterizedTest
    @CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void overlappingSourcesRespectExplicitDamageAndUnprotectedCandidates(boolean bed, boolean tnt) {
        if (bed) enable("bedExplosionProtection");
        if (tnt) enable("tntExplosionProtection");
        Entity explosive = entity(Entity.class, "TNT", 8);
        Entity stand = entity(Entity.class, "ARMOR_STAND", 5);
        for (boolean bedFirst : new boolean[] {true, false}) {
            if (!bedFirst) listener.onPrime(new ExplosionPrimeEvent(explosive, 3, false));
            Block block = use("RED_BED", null, 0);
            when(block.getType()).thenReturn(Material.AIR);
            if (bedFirst) listener.onPrime(new ExplosionPrimeEvent(explosive, 3, false));
            assertEquals(bed, anonymous(1));
            assertEquals(bed && tnt, anonymous(5));
            assertEquals(tnt, anonymous(13));
            assertFalse(anonymous(16));
            assertEquals(tnt, damage(explosive, stand));
            assertEquals(bed && tnt, anonymous(5));
            listener.onBlockExploded(new BlockExplodeEvent(block, new ArrayList<>(), 1));
            assertEquals(tnt, anonymous(5));
            assertEquals(1, cleanup.size());
            cleanup.remove(0).run();
            assertFalse(anonymous(5));
        }
    }

    @Test void anchorRequiresAnExplosiveInteractionAndCannotOverrideAnUnprotectedBed() {
        enable("respawnAnchorExplosionPrevention");
        use("RESPAWN_ANCHOR", null, 0);
        use("RESPAWN_ANCHOR", Material.GLOWSTONE, 2);
        assertTrue(cleanup.isEmpty());
        Block anchor = use("RESPAWN_ANCHOR", Material.GLOWSTONE, 4);
        assertFalse(anonymous(1));
        Entity stand = entity(Entity.class, "ARMOR_STAND", 2);
        EntityDamageByBlockEvent event = new EntityDamageByBlockEvent(anchor, stand, DamageCause.BLOCK_EXPLOSION, 3);
        listener.onEntityDamage(event);
        assertTrue(event.isCancelled());
        when(anchor.getType()).thenReturn(Material.AIR);
        assertTrue(anonymous(1));
        Block bed = use("BED_BLOCK", null, 0);
        when(bed.getType()).thenReturn(Material.AIR);
        assertFalse(anonymous(1));
    }
}
