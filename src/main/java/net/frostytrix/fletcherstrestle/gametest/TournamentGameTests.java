package net.frostytrix.fletcherstrestle.gametest;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.custom.ArcheryTargetBlock;
import net.frostytrix.fletcherstrestle.block.custom.RangePostBlock;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import com.mojang.authlib.GameProfile;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Game tests for archery tournaments, run by {@code ./gradlew runGameTestServer}.
 * They play real rounds with mock players, in the {@code range_test} structure.
 */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TournamentGameTests {
    private TournamentGameTests() {
    }

    private static final int[] DISTANCES = {15, 25, 40};
    /** Each target in its own lane, so the near ones don't stand in front of the far ones. */
    private static final int[] LANES = {1, 3, 5};
    /** The structure's stone floor sits at relative height 1, so everything stands at 2. */
    private static final int GROUND = 2;

    /**
     * A stand-in archer standing at {@code at} (relative to the test). A fake
     * player added straight to the world, not logged in: logging a mock player in
     * sends it packets other mods may not allow.
     */
    private static ServerPlayer archer(GameTestHelper helper, String name, Vec3 at) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z);
        helper.getLevel().addNewPlayer(player);
        return player;
    }
    private static final BlockPos POST = new BlockPos(3, GROUND, 1);

    /**
     * Two archers enter; each takes their end in turn. The first puts every arrow
     * in the gold 10, the second every arrow in the red 7, at targets of x1, x2
     * and x3: so 180 and 126, and the turns must go first, second, first, second.
     */
    @GameTest(template = "range_test", timeoutTicks = 4000)
    public static void twoArchersTakeTurns(GameTestHelper helper) {
        helper.setBlock(POST, ModBlocks.RANGE_POST.get().defaultBlockState().setValue(RangePostBlock.FACING, Direction.SOUTH));
        for (int i = 0; i < DISTANCES.length; i++) {
            int distance = DISTANCES[i];
            helper.setBlock(new BlockPos(LANES[i], GROUND, 1 + distance + 1), Blocks.STONE_BRICKS);
            helper.setBlock(new BlockPos(LANES[i], GROUND, 1 + distance),
                    ModBlocks.ARCHERY_TARGET.get().defaultBlockState().setValue(ArcheryTargetBlock.FACING, Direction.NORTH));
        }
        ServerPlayer first = archer(helper, "first-archer", new Vec3(2.5, GROUND, 0.3));
        ServerPlayer second = archer(helper, "second-archer", new Vec3(4.5, GROUND, 0.3));

        RangePostBlockEntity post = (RangePostBlockEntity) helper.getBlockEntity(POST);
        helper.assertTrue(post.join(first), "the first archer can enter");
        helper.assertTrue(post.join(second), "the second archer can enter");

        Map<UUID, Integer> shots = new HashMap<>();
        List<UUID> turns = new ArrayList<>();
        helper.onEachTick(() -> {
            UUID who = post.currentArcherId();
            if (who == null || post.arrowsLoosed() >= RangePostBlockEntity.ARROWS
                    || post.arrowsLanded() < post.arrowsLoosed()) {
                return;
            }
            ServerPlayer shooter = who.equals(first.getUUID()) ? first : who.equals(second.getUUID()) ? second : null;
            if (shooter == null) {
                helper.fail("the post gave a turn to someone who never entered");
                return;
            }
            int shot = shots.merge(who, 1, Integer::sum) - 1;
            if (shot % RangePostBlockEntity.ARROWS == 0) {
                turns.add(who);
            }
            int end = shot / RangePostBlockEntity.ARROWS;
            // Straight at the face's centre, or a little to one side of it (into the red), from above and behind the post.
            double sideways = shooter == first ? 0.0 : 0.11;
            Vec3 from = helper.absoluteVec(new Vec3(3.5, GROUND + 1.4, 0.4));
            Vec3 aim = helper.absoluteVec(new Vec3(LANES[end] + 0.5 + sideways, GROUND + 0.5, 1 + DISTANCES[end] + 0.875));
            Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
            arrow.setOwner(shooter);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(aim.subtract(from).normalize().scale(2.5));
            helper.getLevel().addFreshEntity(arrow);
        });

        helper.succeedWhen(() -> {
            helper.assertTrue(post.getBest().size() == 2, "the round has finished and both scores are on the board");
            helper.assertValueEqual(shots.values().stream().mapToInt(Integer::intValue).sum(), 18, "arrows loosed");
            helper.assertValueEqual(post.getBest().get(0).score(), 180, "the first archer's score");
            helper.assertValueEqual(post.getBest().get(1).score(), 126, "the second archer's score");
            helper.assertValueEqual(turns, List.of(first.getUUID(), second.getUUID(), first.getUUID(),
                    second.getUUID(), first.getUUID(), second.getUUID()), "the order of turns");
        });
    }
}
