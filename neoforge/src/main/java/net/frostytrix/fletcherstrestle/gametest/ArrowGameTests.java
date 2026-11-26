package net.frostytrix.fletcherstrestle.gametest;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.entity.ArrowTraits;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.material.Materials;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Modular arrows keep their parts through a save and a load (a stuck arrow when the world is reopened), a
 * resonance tip hurts on impact and again a second later, a vex fletching carries an arrow through one block
 * of cover, no more, and into a mob standing right behind it, a shaft falls as fast as its gravity says, and a
 * jungle shaft comes off a wall still flying.
 */
@GameTestHolder(FletcherTrestle.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArrowGameTests {
    private static final int GROUND = 2;

    private ArrowGameTests() {
    }

    @GameTest(template = "range_test")
    public static void resonanceHitsTwice(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, GROUND, 9.5));
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("resonance_tip", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(3.5, GROUND + 1.0, 5.5));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        helper.getLevel().addFreshEntity(arrow);
        float full = husk.getHealth();
        // the arrow lands on the second tick and goes off 20 ticks later
        helper.runAfterDelay(10, () -> {
            float hit = husk.getHealth();
            helper.assertTrue(hit < full, "the impact did no damage");
            helper.runAfterDelay(25, () -> {
                helper.assertTrue(husk.getHealth() < hit, "the arrow never went off");
                helper.succeed();
            });
        });
    }

    /** Its own batch: the storm would rain on every test running beside it. */
    @GameTest(template = "range_test", batch = "thunder")
    public static void conductiveHitCallsLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setWeatherParameters(0, 600, true, true);
        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, GROUND, 9.5));
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(3.5, GROUND + 1.0, 5.5));
        ModularArrowEntity arrow = new ModularArrowEntity(level, from.x, from.y, from.z, ammo, null);
        Services.PLATFORM.persistentData(arrow).putBoolean(ArrowTraits.CONDUCTIVE, true);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        level.addFreshEntity(arrow);
        float full = husk.getHealth();
        // the arrow lands on the second tick, the lightning STRIKE_DELAY ticks after it
        helper.runAfterDelay(ArrowTraits.STRIKE_DELAY + 10, () -> {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
            // a flint arrow at 2 blocks a tick does 4 and a strike 5, both less the husk's 2 armour
            float dealt = full - husk.getHealth();
            helper.assertTrue(dealt > 8.0F && dealt < 9.5F, "the arrow and its lightning did " + dealt
                    + " damage, not 4 + 5 less armour");
            helper.succeed();
        });
    }

    /**
     * Power on the bow adds to a modular arrow's damage. Minecraft only lets Power (and Punch) count for projectiles
     * in #minecraft:arrows, and modular arrows weren't in it: a Power V bow hit no harder than a plain one.
     */
    @GameTest(template = "range_test")
    public static void powerAddsToModularArrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack powered = new ItemStack(ModItems.MODULAR_BOW.get());
        powered.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.POWER), 5);
        Husk plainTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(1.5, GROUND, 9.5));
        Husk poweredTarget = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, GROUND, 9.5));
        shootFrom(helper, 1.5, new ItemStack(ModItems.MODULAR_BOW.get()));
        shootFrom(helper, 5.5, powered);
        float full = plainTarget.getHealth();
        helper.runAfterDelay(5, () -> {
            // at about 2 blocks a tick a flint arrow does 2 x 2 = 4, and Power V adds 2.5 to the 2: 9, less the husk's
            // 2 armour (1.6%)
            float plain = full - plainTarget.getHealth();
            float power = full - poweredTarget.getHealth();
            helper.assertTrue(plain > 3.5F && plain < 4.5F, "an arrow from a plain bow did " + plain + ", not 4");
            helper.assertTrue(power > 8.5F && power < 9.5F, "an arrow from a Power V bow did " + power + ", not 9");
            helper.succeed();
        });
    }

    private static void shootFrom(GameTestHelper helper, double x, ItemStack bow) {
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(x, GROUND + 1.0, 5.5));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, bow);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        helper.getLevel().addFreshEntity(arrow);
    }

    /** A mob that walks onto the spot an arrow starts its next tick from: the arrow begins inside its hitbox. */
    @GameTest(template = "range_test")
    public static void arrowStartingInsideMobHits(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, GROUND, 9.5));
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(3.5, GROUND + 1.0, 9.3));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 2.0);
        helper.getLevel().addFreshEntity(arrow);
        float full = husk.getHealth();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(husk.getHealth() < full, "the arrow flew out of the husk without hitting it");
            helper.succeed();
        });
    }

    /**
     * A shaft falls at its listed multiple of an arrow's gravity (spruce said 1.1 and fell at 1.3), and an arrow with
     * no gravity flies level whatever its shaft (a birch one used to climb).
     */
    @GameTest(template = "range_test")
    public static void shaftGravityMatchesItsStat(GameTestHelper helper) {
        ModularArrowEntity spruce = levelArrow(helper, "spruce", 1.5);
        ModularArrowEntity birch = levelArrow(helper, "birch", 5.5);
        birch.setNoGravity(true);
        double gravity = 0.05 * Materials.arrowShaft("spruce").stats().gravityMultiplier();
        helper.runAfterDelay(2, () -> {
            double before = spruce.getDeltaMovement().y;
            helper.runAfterDelay(1, () -> {
                // a flying arrow keeps 99% of its speed each tick, then gravity pulls it down
                double fell = 0.99 * before - spruce.getDeltaMovement().y;
                helper.assertTrue(Math.abs(fell - gravity) < 1.0E-4,
                        "a spruce arrow fell " + fell + " a tick, not " + gravity);
                helper.assertTrue(birch.getDeltaMovement().y == 0.0,
                        "a birch arrow with no gravity moves " + birch.getDeltaMovement().y + " a tick up or down");
                helper.succeed();
            });
        });
    }

    /**
     * A jungle shaft comes off a wall at its retention of the speed it hit with and keeps flying. It used to be left
     * stuck in the wall, and dropped out of it at a fifth of that speed or less on the next tick.
     */
    @GameTest(template = "range_test")
    public static void jungleArrowBouncesOffWall(GameTestHelper helper) {
        List<ModularArrowEntity> arrows = new ArrayList<>();
        for (int x = 0; x < 7; x++) {
            helper.setBlock(new BlockPos(x, GROUND + 1, 8), Blocks.STONE);
            ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
            ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "jungle", "feather"));
            Vec3 from = helper.absoluteVec(new Vec3(x + 0.5, GROUND + 1.5, 5.5));
            ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(0.0, 0.0, 2.0);
            helper.getLevel().addFreshEntity(arrow);
            arrows.add(arrow);
        }
        // the arrows reach the wall on their second tick, and the shaft bounces 85% of the time; two ticks
        // later a bounced one is back about 4 blocks from the wall, well inside the structure
        helper.runAfterDelay(4, () -> {
            int bounced = 0;
            for (ModularArrowEntity arrow : arrows) {
                if (arrow.getBounceCount() == 0) continue;
                bounced++;
                double back = -arrow.getDeltaMovement().z;
                helper.assertTrue(back > 0.3 && !arrow.isInGroundPublic(),
                        "a bounced arrow moves " + back + " blocks a tick away from the wall");
            }
            helper.assertTrue(bounced > 0, "no arrow bounced");
            helper.succeed();
        });
    }

    /** A flint arrow with the given shaft, flying level down the range at a block a tick. */
    private static ModularArrowEntity levelArrow(GameTestHelper helper, String shaft, double x) {
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", shaft, "feather"));
        Vec3 from = helper.absoluteVec(new Vec3(x, GROUND + 2.0, 1.5));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
        arrow.setDeltaMovement(0.0, 0.0, 1.0);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = "range_test")
    public static void vexHitsMobBehindWall(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, GROUND + 1, 8), Blocks.STONE);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, GROUND, 10.0));
        vexArrow(helper);
        float full = husk.getHealth();
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(husk.getHealth() < full, "the arrow went through the wall and past the husk");
            helper.succeed();
        });
    }

    @GameTest(template = "range_test")
    public static void vexStopsInThickWall(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, GROUND + 1, 8), Blocks.STONE);
        helper.setBlock(new BlockPos(3, GROUND + 1, 9), Blocks.STONE);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, GROUND, 13.5));
        ModularArrowEntity arrow = vexArrow(helper);
        float full = husk.getHealth();
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(husk.getHealth() == full, "the arrow went through two blocks");
            helper.assertTrue(arrow.isInGroundPublic(), "the arrow didn't stick in the second block");
            helper.succeed();
        });
    }

    /** A vex-fletched arrow at a full bow's speed, starting just short of a wall at z 8. */
    private static ModularArrowEntity vexArrow(GameTestHelper helper) {
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), new ArrowAssembly("flint", "oak", "vex"));
        Vec3 from = helper.absoluteVec(new Vec3(3.5, GROUND + 1.5, 7.2));
        ModularArrowEntity arrow = new ModularArrowEntity(helper.getLevel(), from.x, from.y, from.z, ammo, null);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0, 0.0, 3.0);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = "range_test")
    public static void partsSurviveReload(GameTestHelper helper) {
        ArrowAssembly parts = new ArrowAssembly("antler", "birch", "brown_feather");
        ItemStack ammo = new ItemStack(ModItems.MODULAR_ARROW.get());
        ammo.set(ModDataComponents.ARROW_ASSEMBLY.get(), parts);
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        ModularArrowEntity fired = new ModularArrowEntity(helper.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                ammo, null);
        CompoundTag saved = new CompoundTag();
        fired.saveWithoutId(saved);

        ModularArrowEntity loaded = ModEntities.MODULAR_ARROW.get().create(helper.getLevel());
        helper.assertTrue(loaded != null, "couldn't create an arrow");
        loaded.load(saved);
        helper.assertTrue(parts.equals(loaded.getAssembly()), "the loaded arrow is " + loaded.getAssembly());
        helper.assertTrue(parts.equals(loaded.getSyncedItemStack().get(ModDataComponents.ARROW_ASSEMBLY.get())),
                "the loaded arrow shows as " + loaded.getSyncedItemStack());
        helper.succeed();
    }
}
