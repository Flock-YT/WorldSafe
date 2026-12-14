package me.lele.worldSafe.fabric;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.ArrayList;
import java.util.List;
import static me.lele.worldSafe.core.ProtectionPolicy.ExplosionAction.*;
import static org.junit.jupiter.api.Assertions.*;

class ExplosionPolicyTest extends FabricTestSupport {
    @Test void decorationProtectionFollowsReloadAndWorldScope() throws Exception {
        configure("creeperExplosionProtection");
        Entity creeper = entity("creeper");
        Entity player = entity("player"), pig = entity("pig"), stand = entity("armor_stand");
        List<Entity> targets = List.of(entity("painting"), player, entity("item_frame"), pig,
                entity("glow_item_frame"), stand);
        assertEquals(List.of(player, pig), ExplosionPolicy.explosionTargets(overworld, creeper, targets));
        assertSame(targets, ExplosionPolicy.explosionTargets(nether, creeper, targets));
        assertSame(targets, ExplosionPolicy.explosionTargets(overworld, entity("tnt"), targets));
        assertSame(targets, ExplosionPolicy.explosionTargets(overworld, null, targets));

        Source console = new Source(server, true);
        write("enabled: [\n");
        assertEquals(0, FabricServices.command(console, true));
        assertEquals(List.of(player, pig), ExplosionPolicy.explosionTargets(overworld, creeper, targets));
        write("enabled: true\nenabled-bstats: false\n");
        assertEquals(1, FabricServices.command(console, true));
        assertSame(targets, ExplosionPolicy.explosionTargets(overworld, creeper, targets));
    }

    @ParameterizedTest
    @CsvSource({
        "tnt,tntExplosionCancel,tntExplosionProtection",
        "tnt_minecart,tntExplosionCancel,tntExplosionProtection",
        "creeper,creeperExplosionCancel,creeperExplosionProtection",
        "end_crystal,endCrystalExplosionCancel,endCrystalExplosionPrevention",
        "wither,witherExplosionCancel,witherExplosionProtection",
        "wither_skull,witherExplosionCancel,witherExplosionProtection",
        "fireball,ghastExplosionCancel,ghastExplosionProtection",
        "small_fireball,ghastExplosionCancel,ghastExplosionProtection",
        "sulfur_cube,sulfurCubeExplosionCancel,sulfurCubeExplosionProtection",
        "sulphur_cube,sulfurCubeExplosionCancel,sulfurCubeExplosionProtection"
    })
    void explosionSourcesRespectCancellationPrecedenceWorldScopeAndDisabledDefaults(String type, String cancel, String protect) throws Exception {
        Entity source = entity(type).projectile(entity("ghast"));
        configure(cancel, protect);
        assertEquals(CANCEL, ExplosionPolicy.action(overworld, source));
        assertEquals(NORMAL, ExplosionPolicy.action(nether, source));
        configure(protect);
        assertEquals(PROTECT_BLOCKS, ExplosionPolicy.action(overworld, source));
        Entity mob = entity("pig"), drop = entity("item"), cart = entity("minecart");
        List<Entity> all = List.of(mob, entity("item_frame"), entity("glow_item_frame"), drop,
                entity("painting"), entity("armor_stand"), cart);
        assertEquals(List.of(mob, drop, cart), ExplosionPolicy.explosionTargets(overworld, source, all));
        assertSame(all, ExplosionPolicy.explosionTargets(nether, source, all));
        configure();
        assertSame(all, ExplosionPolicy.explosionTargets(overworld, source, all));
        assertEquals(NORMAL, ExplosionPolicy.action(overworld, source));
    }

    @ParameterizedTest
    @CsvSource({"bed,bedExplosionProtection", "anchor,respawnAnchorExplosionPrevention"})
    void nestedBlastsNeverShareDecorationProtection(String role, String key) throws Exception {
        Entity tnt = entity("tnt"), creeper = entity("creeper");
        List<Entity> decorations = List.of(entity("painting"), entity("armor_stand"),
                entity("item_frame"), entity("glow_item_frame"));
        for (int mask = 0; mask < 8; mask++) {
            boolean protectBlock = (mask & 1) != 0, protectTnt = (mask & 2) != 0, protectCreeper = (mask & 4) != 0;
            List<String> keys = new ArrayList<>();
            if (protectBlock) keys.add(key);
            if (protectTnt) keys.add("tntExplosionProtection");
            if (protectCreeper) keys.add("creeperExplosionProtection");
            configure(keys.toArray(new String[0]));
            assertEquals(protectTnt, ExplosionPolicy.explosionTargets(overworld, tnt, decorations).isEmpty());
            String previous = ExplosionPolicy.pushBlockSource(role);
            try {
                assertEquals(protectBlock, ExplosionPolicy.explosionTargets(overworld, null, decorations).isEmpty());
                assertEquals(protectTnt, ExplosionPolicy.explosionTargets(overworld, tnt, decorations).isEmpty());
                assertEquals(protectCreeper, ExplosionPolicy.explosionTargets(overworld, creeper, decorations).isEmpty());
                assertEquals(protectBlock, ExplosionPolicy.explosionTargets(overworld, null, decorations).isEmpty());
                assertSame(decorations, ExplosionPolicy.explosionTargets(nether, null, decorations));
            } finally { ExplosionPolicy.restoreBlockSource(previous); }
            assertSame(decorations, ExplosionPolicy.explosionTargets(overworld, null, decorations));
        }
    }

    @Test void fireballsFromOtherOwnersAreUnaffected() throws Exception {
        configure("ghastExplosionCancel");
        assertEquals(NORMAL, ExplosionPolicy.action(overworld, entity("fireball").projectile(entity("blaze"))));
        assertEquals(NORMAL, ExplosionPolicy.action(overworld, entity("fireball")));
    }

    @Test void legacyNullExplosionSourcesRetainTheirNativeIdentityAndRestoreNestedContexts() throws Exception {
        configure("ghastExplosionCancel", "endCrystalExplosionPrevention");
        Entity fireball = entity("fireball").projectile(entity("ghast"));
        Object original = ExplosionPolicy.pushEntitySource(fireball);
        try {
            assertEquals(CANCEL, ExplosionPolicy.action(overworld, null));
            Object previous = ExplosionPolicy.pushEntitySource(entity("end_crystal"));
            try { assertEquals(PROTECT_BLOCKS, ExplosionPolicy.action(overworld, null)); }
            finally { ExplosionPolicy.restoreEntitySource(previous); }
            assertEquals(CANCEL, ExplosionPolicy.action(overworld, null));
        } finally { ExplosionPolicy.restoreEntitySource(original); }
        assertEquals(NORMAL, ExplosionPolicy.action(overworld, null));
    }

    @Test void bedsAndAnchorsAreAttributedOnlyInsideTheirSynchronousUse() throws Exception {
        configure("bedExplosionCancel", "respawnAnchorExplosionPrevention");
        String previous = ExplosionPolicy.pushBlockSource("bed");
        try {
            assertEquals(CANCEL, ExplosionPolicy.action(overworld, null));
            String nested = ExplosionPolicy.pushBlockSource("anchor");
            try { assertEquals(PROTECT_BLOCKS, ExplosionPolicy.action(overworld, null)); }
            finally { ExplosionPolicy.restoreBlockSource(nested); }
            assertEquals(CANCEL, ExplosionPolicy.action(overworld, null));
            assertEquals(NORMAL, ExplosionPolicy.action(overworld, entity("tnt")));
        } finally { ExplosionPolicy.restoreBlockSource(previous); }
        assertEquals(NORMAL, ExplosionPolicy.action(overworld, null));
    }

    @Test void breezeCancellationDoesNotCancelPlayerWindCharges() throws Exception {
        configure("breezeWindChargeImpactCancel");
        assertEquals(CANCEL, ExplosionPolicy.action(overworld, entity("breeze_wind_charge")));
        assertEquals(NORMAL, ExplosionPolicy.action(overworld, entity("wind_charge").projectile(entity("player"))));
    }

    @ParameterizedTest
    @CsvSource({"decorated_pot,true", "chorus_flower,true", "pointed_dripstone,true", "sulfur_spike,true", "icicle,true", "stone,false", "lever,false", "campfire,false"})
    void windBlockFilteringPreservesUnrelatedInteractions(String block, boolean protectedBlock) throws Exception {
        configure("windChargeBlockDestructionProtection");
        overworld.blocks.put(position, "minecraft:" + block);
        for (String type : new String[] {"wind_charge", "breeze_wind_charge"}) {
            assertEquals(protectedBlock, ExplosionPolicy.protectWindChargeBlock(overworld, entity(type), position));
        }
        assertFalse(ExplosionPolicy.protectWindChargeBlock(overworld, entity("arrow"), position));
        assertFalse(ExplosionPolicy.protectWindChargeBlock(nether, entity("wind_charge"), position));
    }
}
