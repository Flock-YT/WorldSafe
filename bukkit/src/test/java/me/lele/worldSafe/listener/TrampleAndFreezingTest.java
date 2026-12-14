package me.lele.worldSafe.listener;

import me.lele.worldSafe.compat.RespawnAnchorUse;
import me.lele.worldSafe.compat.ServerCapabilities;
import me.lele.worldSafe.listener.blocks.other.BrittleIceTrampleProtectionListener;
import me.lele.worldSafe.listener.blocks.other.SulfurCubeWaterFreezingPreventionListener;
import me.lele.worldSafe.listener.blocks.other.TurtleEggTrampleProtectionListener;
import me.lele.worldSafe.listener.entities.blockchange.EntityBlockChangeProtectionListener;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TrampleAndFreezingTest {
    private final List<String> worlds = Collections.singletonList("protected");
    private final World world = mock(World.class);
    private final Block block = mock(Block.class);
    private final Entity entity = mock(Entity.class);

    TrampleAndFreezingTest() {
        when(world.getName()).thenReturn("protected");
        when(block.getWorld()).thenReturn(world);
    }

    private Material material(String name) {
        Material type = mock(Material.class);
        when(type.name()).thenReturn(name);
        return type;
    }

    @Test void onlyPhysicalInteractionsTrampleEggs() {
        Material egg = material("TURTLE_EGG");
        when(block.getType()).thenReturn(egg);
        TurtleEggTrampleProtectionListener listener = new TurtleEggTrampleProtectionListener(worlds);
        for (Action action : new Action[] {Action.PHYSICAL, Action.LEFT_CLICK_BLOCK, Action.RIGHT_CLICK_BLOCK}) {
            PlayerInteractEvent event = new PlayerInteractEvent(mock(Player.class), action, null, block, BlockFace.UP);
            listener.onPlayerStep(event);
            assertEquals(action == Action.PHYSICAL, event.isCancelled());
        }
        EntityInteractEvent mob = new EntityInteractEvent(entity, block);
        listener.onMobStep(mob);
        assertTrue(mob.isCancelled());
        when(world.getName()).thenReturn("outside");
        EntityInteractEvent outside = new EntityInteractEvent(entity, block);
        listener.onMobStep(outside);
        assertFalse(outside.isCancelled());
    }

    @Test void iceCracksAndFinalBreakAreProtectedWithoutStoppingOtherMelting() {
        BrittleIceTrampleProtectionListener listener = new BrittleIceTrampleProtectionListener(worlds);
        Material ice = material("BRITTLE_ICE");
        when(block.getType()).thenReturn(ice);
        EntityChangeBlockEvent step = new EntityChangeBlockEvent(entity, block, ice, (byte) 0);
        listener.onStep(step);
        assertTrue(step.isCancelled());
        BlockState state = mock(BlockState.class);
        when(state.getType()).thenReturn(Material.AIR);
        BlockFadeEvent last = new BlockFadeEvent(block, state);
        listener.onCrack(last);
        assertTrue(last.isCancelled());
        when(block.getType()).thenReturn(Material.ICE);
        BlockFadeEvent melt = new BlockFadeEvent(block, state);
        listener.onCrack(melt);
        assertFalse(melt.isCancelled());
    }

    @ParameterizedTest
    @CsvSource({"SULFUR_CUBE,FROSTED_ICE,true", "SULPHUR_CUBE,FROSTED_ICE,true",
            "PLAYER,FROSTED_ICE,false", "SULFUR_CUBE,ICE,false"})
    void onlyCubeFrostIsBlocked(String actor, String target, boolean expected) {
        EntityType type = mock(EntityType.class);
        when(type.name()).thenReturn(actor);
        when(entity.getType()).thenReturn(type);
        when(block.getType()).thenReturn(Material.WATER);
        BlockState state = mock(BlockState.class);
        Material result = material(target);
        when(state.getType()).thenReturn(result);
        EntityBlockFormEvent event = new EntityBlockFormEvent(entity, block, state);
        new SulfurCubeWaterFreezingPreventionListener(worlds).onFreeze(event);
        assertEquals(expected, event.isCancelled());
    }

    @Test void eatingDoesNotGrantTrampleProtection() {
        when(entity.getType()).thenReturn(EntityType.RABBIT);
        EntityBlockChangeProtectionListener listener = new EntityBlockChangeProtectionListener(worlds, "RABBIT");
        when(block.getType()).thenReturn(Material.CARROT);
        EntityChangeBlockEvent eaten = new EntityChangeBlockEvent(entity, block, Material.CARROT, (byte) 1);
        listener.onEntityChangeBlock(eaten);
        assertTrue(eaten.isCancelled());
        when(block.getType()).thenReturn(Material.SOIL);
        EntityChangeBlockEvent trampled = new EntityChangeBlockEvent(entity, block, Material.DIRT, (byte) 0);
        listener.onEntityChangeBlock(trampled);
        assertFalse(trampled.isCancelled());
    }

    @ParameterizedTest
    @CsvSource({"0,false,false,false", "2,true,false,false", "2,false,true,false",
            "2,false,false,true", "4,true,false,true", "4,false,true,true"})
    void anchorOnlyExplodesAfterCharging(int charges, boolean mainFuel, boolean offFuel, boolean explodes) {
        ServerCapabilities capabilities = mock(ServerCapabilities.class);
        Material anchor = material("RESPAWN_ANCHOR");
        when(block.getType()).thenReturn(anchor);
        PlayerInteractEvent click = mock(PlayerInteractEvent.class);
        when(click.getClickedBlock()).thenReturn(block);
        when(click.getMaterial()).thenReturn(mainFuel ? Material.GLOWSTONE : Material.AIR);
        when(capabilities.hasOffHandFuel(click)).thenReturn(offFuel);
        when(capabilities.getRespawnAnchorCharges(block)).thenReturn(charges);
        when(capabilities.getRespawnAnchorMaximumCharges(block)).thenReturn(4);
        when(world.getEnvironment()).thenReturn(World.Environment.NORMAL);
        assertEquals(explodes, RespawnAnchorUse.explodes(click, capabilities));
        when(world.getEnvironment()).thenReturn(World.Environment.NETHER);
        assertFalse(RespawnAnchorUse.explodes(click, capabilities));
    }
}
