package net.frostytrix.fletcherstrestle.material.builtin;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.effect.ModEffects;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.material.ArrowHeadDef;
import net.frostytrix.fletcherstrestle.material.MaterialEffect;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.material.effect.ApplyMobEffectEffect;
import net.frostytrix.fletcherstrestle.material.effect.DamageMultiplierByDistanceEffect;
import net.frostytrix.fletcherstrestle.material.effect.DamageMultiplierIfTargetArmoredEffect;
import net.frostytrix.fletcherstrestle.material.effect.DeployRopeEffect;
import net.frostytrix.fletcherstrestle.material.effect.GrappleEffect;
import net.frostytrix.fletcherstrestle.material.effect.PullTargetToShooterEffect;
import net.frostytrix.fletcherstrestle.material.effect.ResonanceEffect;
import net.frostytrix.fletcherstrestle.material.effect.SpawnBlackHoleEffect;
import net.frostytrix.fletcherstrestle.material.effect.SplashPotionEffect;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.Optional;

/**
 * Built-in arrow-head material defs. Each head's special behavior (bleed, armor-pierce, distance
 * damage, target-pull, …) is a {@code MaterialEffect} on its def, so modpacks can override it via
 * JSON. The stateful specials (resonance, grapple, rope, splash potion, black hole) are effect
 * verbs too, so a pack can put them on its own heads; the arrow carries out their state.
 */
public final class BuiltinArrowHeads {
    private BuiltinArrowHeads() {
    }

    public static final ResourceKey<ArrowHeadDef> FLINT = key("flint");
    public static final ResourceKey<ArrowHeadDef> BROADHEAD = key("broadhead");
    public static final ResourceKey<ArrowHeadDef> ANTLER = key("antler");
    public static final ResourceKey<ArrowHeadDef> BODKIN_POINT = key("bodkin_point");
    public static final ResourceKey<ArrowHeadDef> RESONANCE_TIP = key("resonance_tip");
    public static final ResourceKey<ArrowHeadDef> BARBED_TIP = key("barbed_tip");
    public static final ResourceKey<ArrowHeadDef> WEIGHTED_BLUNT = key("weighted_blunt");
    public static final ResourceKey<ArrowHeadDef> WEIGHTED_HOOK = key("weighted_hook");
    public static final ResourceKey<ArrowHeadDef> TRAILING_ROPE = key("trailing_rope");
    public static final ResourceKey<ArrowHeadDef> GLASS_VIAL = key("glass_vial");
    public static final ResourceKey<ArrowHeadDef> BLACK_HOLE = key("black_hole");

    public static void bootstrap(BootstrapContext<ArrowHeadDef> ctx) {
        // FLINT: vanilla baseline.
        register(ctx, FLINT, Ingredient.of(Items.FLINT), 1.00f, List.of());

        // ANTLER: a hunting point. Plain against most things, half again as hard
        // against game (#fletcherstrestle:game).
        register(ctx, ANTLER, itemIng(ModItems.ANTLER::get), 1.00f,
                List.of(new net.frostytrix.fletcherstrestle.material.effect.DamageMultiplierVsTagEffect(
                        net.frostytrix.fletcherstrestle.tags.ModTags.EntityTypes.GAME, 1.5f)));

        // BROADHEAD: applies the mod's BLEED MobEffect for 60 ticks.
        register(ctx, BROADHEAD, Ingredient.of(Items.IRON_INGOT), 1.15f,
                List.of(new ApplyMobEffectEffect(ModEffects.BLEED_EFFECT, 60, 0)));

        // BODKIN_POINT: +25% damage on armored targets.
        register(ctx, BODKIN_POINT, Ingredient.of(Items.COPPER_INGOT), 1.00f,
                List.of(new DamageMultiplierIfTargetArmoredEffect(1.25f)));

        // RESONANCE_TIP: delayed echo damage.
        register(ctx, RESONANCE_TIP, Ingredient.of(Items.ECHO_SHARD), 1.00f,
                List.of(new ResonanceEffect(20, 0.3f)));

        // BARBED_TIP: yanks target toward shooter on hit.
        register(ctx, BARBED_TIP, Ingredient.of(Items.IRON_NUGGET), 1.00f,
                List.of(new PullTargetToShooterEffect(0.75f, 0.25f)));

        // WEIGHTED_BLUNT: +1× damage per 100 blocks of travel.
        register(ctx, WEIGHTED_BLUNT, Ingredient.of(Items.GOLD_INGOT), 1.05f,
                List.of(new DamageMultiplierByDistanceEffect(100f)));

        // WEIGHTED_HOOK: a grapple. TRAILING_ROPE: lets a rope down from a ceiling.
        // GLASS_VIAL: carries a dipped potion and splashes it.
        register(ctx, WEIGHTED_HOOK, itemIng(ModItems.WEIGHTED_HOOK::get), 0.50f,
                List.of(new GrappleEffect(0.15f, 100, 32.0f)));
        register(ctx, TRAILING_ROPE, itemIng(() -> ModBlocks.ROPE.asItem()), 0.30f,
                List.of(new DeployRopeEffect(20)));
        register(ctx, GLASS_VIAL, Ingredient.of(Items.GLASS_BOTTLE), 0.40f,
                List.of(new SplashPotionEffect(4.0f)));

        // BLACK_HOLE: creative-only spectacle: spawns a black hole on impact.
        // Crafted from the creative-only barrier ("the void").
        register(ctx, BLACK_HOLE, Ingredient.of(Items.BARRIER), 1.00f,
                List.of(new SpawnBlackHoleEffect()));
    }

    private static Ingredient itemIng(java.util.function.Supplier<? extends ItemLike> s) {
        return Ingredient.of(s.get());
    }

    private static void register(BootstrapContext<ArrowHeadDef> ctx,
                                 ResourceKey<ArrowHeadDef> key,
                                 Ingredient ingredient, float damageMult,
                                 List<MaterialEffect> effects) {
        ctx.register(key, new ArrowHeadDef(
                ingredient,
                new net.frostytrix.fletcherstrestle.material.stats.ArrowHeadStats(damageMult),
                Optional.empty(),
                effects
        ));
    }

    private static ResourceKey<ArrowHeadDef> key(String name) {
        return ResourceKey.create(ModMaterialRegistries.ARROW_HEAD,
                ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, name));
    }
}
