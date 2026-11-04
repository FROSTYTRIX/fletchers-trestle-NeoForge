package net.frostytrix.fletcherstrestle.gametest;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Wild eagles keep their own spawn rule (high, open ground, config-gated), not an animal's. */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EagleGameTests {
    private EagleGameTests() {
    }

    @GameTest(template = "range_test")
    public static void eaglesUseTheirOwnSpawnRule(GameTestHelper helper) {
        helper.assertTrue(SpawnPlacements.getPlacementType(ModEntities.EAGLE.get()) == SpawnPlacementTypes.NO_RESTRICTIONS,
                "eagles spawn with " + SpawnPlacements.getPlacementType(ModEntities.EAGLE.get()));
        helper.assertTrue(SpawnPlacements.getHeightmapType(ModEntities.EAGLE.get()) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                "eagles spawn on the " + SpawnPlacements.getHeightmapType(ModEntities.EAGLE.get()) + " heightmap");
        helper.succeed();
    }
}
