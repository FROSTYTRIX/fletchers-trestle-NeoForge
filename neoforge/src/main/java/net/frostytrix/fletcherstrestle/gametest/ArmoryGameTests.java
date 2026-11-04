package net.frostytrix.fletcherstrestle.gametest;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Skeleton;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Armed mobs: a skeleton that spawns the normal way carries a modular bow. */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArmoryGameTests {
    private ArmoryGameTests() {
    }

    @GameTest(template = "range_test")
    public static void spawnedSkeletonCarriesModularBow(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        Skeleton skeleton = EntityType.SKELETON.spawn(helper.getLevel(), at, MobSpawnType.SPAWN_EGG);
        helper.assertTrue(skeleton != null, "the skeleton didn't spawn");
        helper.succeedWhen(() -> helper.assertTrue(skeleton.getMainHandItem().getItem() instanceof ModularBowItem,
                "the skeleton holds " + skeleton.getMainHandItem()));
    }
}
