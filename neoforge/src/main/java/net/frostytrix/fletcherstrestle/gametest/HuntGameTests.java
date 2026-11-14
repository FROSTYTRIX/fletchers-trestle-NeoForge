package net.frostytrix.fletcherstrestle.gametest;

import com.mojang.authlib.GameProfile;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Deer and their herd. */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HuntGameTests {
    private HuntGameTests() {
    }

    private static final int GROUND = 2;

    /**
     * A deer shot dead where it stands never gets to run, but the rest of the herd
     * still bolts from the hunter. The hunter stands 18 blocks off, close enough to
     * run from (24), behind a wall so the herd can't see them before the shot.
     */
    @GameTest(template = "range_test", timeoutTicks = 100)
    public static void herdBoltsWhenOneFalls(GameTestHelper helper) {
        for (int x = 0; x <= 6; x++) {
            for (int y = GROUND; y <= GROUND + 2; y++) {
                helper.setBlock(new BlockPos(x, y, 20), Blocks.STONE);
            }
        }
        DeerEntity shot = helper.spawn(ModEntities.DEER.get(), new Vec3(3.5, GROUND, 30.5));
        List<DeerEntity> herd = List.of(
                helper.spawn(ModEntities.DEER.get(), new Vec3(1.5, GROUND, 32.5)),
                helper.spawn(ModEntities.DEER.get(), new Vec3(5.5, GROUND, 33.5)));
        FakePlayer hunter = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "hunter"));
        Vec3 at = helper.absoluteVec(new Vec3(3.5, GROUND, 12.5));
        hunter.moveTo(at.x, at.y, at.z);
        helper.getLevel().addNewPlayer(hunter);
        helper.runAfterDelay(10, () -> {
            for (DeerEntity deer : herd) {
                helper.assertFalse(deer.isAlert(), "the herd ran before the shot");
            }
            shot.hurt(helper.getLevel().damageSources().playerAttack(hunter), 1000.0f);
            helper.assertFalse(shot.isAlive(), "the shot deer survived");
            helper.succeedWhen(() -> {
                for (DeerEntity deer : herd) {
                    helper.assertTrue(deer.isAlert(), "a deer kept grazing after its herd mate fell");
                }
            });
        });
    }
}
