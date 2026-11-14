package net.frostytrix.fletcherstrestle.sound;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

// Custom sound events for the mod. Most play public-domain
// and CC0 recordings (credited in the README); a few still borrow vanilla sounds. Which file,
// how loud and at what pitch all live in sounds.json, so they can be swapped without code.
public final class ModSounds {

    private ModSounds() {
    }

    public static final Registrar<SoundEvent> SOUND_EVENTS =
            Registrar.create(Registries.SOUND_EVENT);

    public static final Supplier<SoundEvent> EAGLE_AMBIENT = register("eagle.ambient");
    public static final Supplier<SoundEvent> EAGLE_HURT = register("eagle.hurt");
    public static final Supplier<SoundEvent> EAGLE_DEATH = register("eagle.death");
    public static final Supplier<SoundEvent> EAGLE_TAME = register("eagle.tame");
    public static final Supplier<SoundEvent> EAGLE_FLAP = register("eagle.flap");
    public static final Supplier<SoundEvent> EAGLE_DIVE = register("eagle.dive");

    // The workshop and the bow.
    public static final Supplier<SoundEvent> BOW_DRAW = register("bow.draw");
    public static final Supplier<SoundEvent> BOW_READY = register("bow.ready");
    public static final Supplier<SoundEvent> BOW_RELEASE = register("bow.release");
    public static final Supplier<SoundEvent> STRING_FLAX = register("bow.release.flax");
    public static final Supplier<SoundEvent> STRING_SPIDER = register("bow.release.spider");
    public static final Supplier<SoundEvent> STRING_HIGH_TENSION = register("bow.release.high_tension");
    public static final Supplier<SoundEvent> STRING_SINEW = register("bow.release.sinew");
    public static final Supplier<SoundEvent> STEAM_BOX_HISS = register("steam_box.hiss");
    public static final Supplier<SoundEvent> STEAM_BOX_DONE = register("steam_box.done");
    public static final Supplier<SoundEvent> SHAVING_HORSE_SHAVE = register("shaving_horse.shave");
    public static final Supplier<SoundEvent> TARGET_HIT = register("archery_target.hit");
    public static final Supplier<SoundEvent> TARGET_BULLSEYE = register("archery_target.bullseye");
    public static final Supplier<SoundEvent> HEADSHOT = register("headshot");
    public static final Supplier<SoundEvent> FLETCHING_PLUCK = register("fletching.pluck");
    public static final Supplier<SoundEvent> FLETCHING_PLACE = register("fletching.place");
    public static final Supplier<SoundEvent> CAPSTONE = register("capstone");

    // The Bolt Warden's clockwork.
    public static final Supplier<SoundEvent> GARRISON_TICK = register("garrison_golem.tick");
    public static final Supplier<SoundEvent> GARRISON_WIND_UP = register("garrison_golem.wind_up");
    public static final Supplier<SoundEvent> GARRISON_CRANK = register("garrison_golem.crank");
    public static final Supplier<SoundEvent> GARRISON_EMPTY = register("garrison_golem.empty");
    public static final Supplier<SoundEvent> GARRISON_REPAIR = register("garrison_golem.repair");
    public static final Supplier<SoundEvent> GARRISON_CRACK = register("garrison_golem.crack");
    public static final Supplier<SoundEvent> GARRISON_ASSEMBLE = register("garrison_golem.assemble");
    public static final Supplier<SoundEvent> GARRISON_POSE = register("garrison_golem.pose");
    public static final Supplier<SoundEvent> GARRISON_WIND = register("garrison_golem.wind");
    public static final Supplier<SoundEvent> GARRISON_CHECK = register("garrison_golem.check");
    public static final Supplier<SoundEvent> GARRISON_CHECK_GREAT = register("garrison_golem.check_great");
    public static final Supplier<SoundEvent> GARRISON_SLIP = register("garrison_golem.slip");
    public static final Supplier<SoundEvent> GARRISON_WOUND = register("garrison_golem.wound");
    public static final Supplier<SoundEvent> GARRISON_RUN_DOWN = register("garrison_golem.run_down");

    // The Hunt. Vanilla stand-ins, pitched, until there are recordings of their own.
    public static final Supplier<SoundEvent> DEER_AMBIENT = register("deer.ambient");
    public static final Supplier<SoundEvent> DEER_ALARM = register("deer.alarm");
    public static final Supplier<SoundEvent> DEER_HURT = register("deer.hurt");
    public static final Supplier<SoundEvent> DEER_DEATH = register("deer.death");
    public static final Supplier<SoundEvent> PHEASANT_AMBIENT = register("pheasant.ambient");
    public static final Supplier<SoundEvent> PHEASANT_FLUSH = register("pheasant.flush");
    public static final Supplier<SoundEvent> PHEASANT_HURT = register("pheasant.hurt");
    public static final Supplier<SoundEvent> PHEASANT_DEATH = register("pheasant.death");
    public static final Supplier<SoundEvent> AMBUSH = register("ambush");

    private static RegistryEntry<SoundEvent, SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
    }
}
