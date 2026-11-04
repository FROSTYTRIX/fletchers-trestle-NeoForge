package net.frostytrix.fletcherstrestle.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.levelgen.Heightmap;

/** The same checks as NeoForge's game tests, run on Fabric with ./gradlew :fabric:runGametest. */
public class FabricGameTests implements FabricGameTest {
    @GameTest(template = "fletcherstrestle:range_test")
    public void eaglesUseTheirOwnSpawnRule(GameTestHelper helper) {
        helper.assertTrue(SpawnPlacements.getPlacementType(ModEntities.EAGLE.get()) == SpawnPlacementTypes.NO_RESTRICTIONS,
                "eagles spawn with " + SpawnPlacements.getPlacementType(ModEntities.EAGLE.get()));
        helper.assertTrue(SpawnPlacements.getHeightmapType(ModEntities.EAGLE.get()) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                "eagles spawn on the " + SpawnPlacements.getHeightmapType(ModEntities.EAGLE.get()) + " heightmap");
        helper.succeed();
    }

    @GameTest(template = "fletcherstrestle:range_test")
    public void spawnedSkeletonCarriesModularBow(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        Skeleton skeleton = EntityType.SKELETON.spawn(helper.getLevel(), at, MobSpawnType.SPAWN_EGG);
        helper.assertTrue(skeleton != null, "the skeleton didn't spawn");
        helper.succeedWhen(() -> helper.assertTrue(skeleton.getMainHandItem().getItem() instanceof ModularBowItem,
                "the skeleton holds " + skeleton.getMainHandItem()));
    }
}
