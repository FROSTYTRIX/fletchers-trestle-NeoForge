package net.frostytrix.fletcherstrestle.gametest;

import com.mojang.authlib.GameProfile;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.entity.ArrowSlitBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** A broken arrow slit gives back itself and the block it wears, whatever tool breaks it. */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArrowSlitGameTests {
    private static final int GROUND = 2;

    private ArrowSlitGameTests() {
    }

    @GameTest(template = "range_test")
    public static void slitAndDisguiseDropWithAnyTool(GameTestHelper helper) {
        BlockPos dressed = new BlockPos(2, GROUND, 2);
        BlockPos bare = new BlockPos(6, GROUND, 2);
        helper.setBlock(dressed, ModBlocks.ARROW_SLIT.get());
        helper.setBlock(bare, ModBlocks.ARROW_SLIT.get());
        BlockEntity entity = helper.getBlockEntity(dressed);
        if (!(entity instanceof ArrowSlitBlockEntity slit)) {
            throw new IllegalStateException("the arrow slit has no block entity");
        }
        slit.setMimic(Blocks.COBBLESTONE.defaultBlockState());

        FakePlayer mason = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "mason"));
        mason.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        mason.gameMode.destroyBlock(helper.absolutePos(dressed));
        mason.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        mason.gameMode.destroyBlock(helper.absolutePos(bare));

        helper.assertBlockNotPresent(ModBlocks.ARROW_SLIT.get(), dressed);
        helper.assertItemEntityPresent(ModBlocks.ARROW_SLIT.get().asItem(), dressed, 1.5);
        helper.assertItemEntityPresent(Items.COBBLESTONE, dressed, 1.5);
        helper.assertItemEntityPresent(ModBlocks.ARROW_SLIT.get().asItem(), bare, 1.5);
        helper.succeed();
    }
}
