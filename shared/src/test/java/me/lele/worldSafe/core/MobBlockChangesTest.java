package me.lele.worldSafe.core;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MobBlockChangesTest {
    @ParameterizedTest
    @CsvSource({
        "rabbit,carrots,carrots,true",
        "rabbit,carrots,air,true",
        "rabbit,farmland,dirt,false",
        "sheep,grass_block,dirt,true",
        "sheep,short_grass,air,true",
        "sheep,seagrass,air,false",
        "sheep,farmland,dirt,false",
        "fox,cave_vines_plant,cave_vines_plant,true",
        "fox,sweet_berry_bush,air,false",
        "villager,air,beetroots,true",
        "villager,wheat,air,true",
        "villager,farmland,dirt,false",
        "ravager,oak_leaves,air,true",
        "ravager,wheat,air,true",
        "ravager,farmland,dirt,false",
        "silverfish,cobblestone,infested,true",
        "silverfish,stone_bricks,infested_stone_bricks,true",
        "silverfish,infested_deepslate,air,true",
        "silverfish,infested_stone,dirt,false",
        "enderman,stone,dirt,false",
        "enderman,air,dirt,true",
        "enderman,dirt,air,true"
    })
    void onlyMatchesTheProtectedAction(String actor, String before, String after, boolean expected) {
        assertEquals(expected, MobBlockChanges.matches(actor, before, after));
    }
}
