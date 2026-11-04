package net.frostytrix.fletcherstrestle.progression;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Custom advancement criterion triggers. */
public final class ModCriteria {
    private ModCriteria() {
    }

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, FletcherTrestle.MOD_ID);

    public static final Supplier<HeadshotTrigger> HEADSHOT =
            TRIGGERS.register("headshot", HeadshotTrigger::new);
    public static final Supplier<ArcheryLevelTrigger> ARCHERY_LEVEL =
            TRIGGERS.register("archery_level", ArcheryLevelTrigger::new);
    public static final Supplier<AttachmentInstalledTrigger> ATTACHMENT_INSTALLED =
            TRIGGERS.register("attachment_installed", AttachmentInstalledTrigger::new);
    public static final Supplier<CapstoneTrigger> CAPSTONE =
            TRIGGERS.register("capstone", CapstoneTrigger::new);
    public static final Supplier<RestringTrigger> RESTRING =
            TRIGGERS.register("restring", RestringTrigger::new);
    public static final Supplier<EagleTrigger> EAGLE =
            TRIGGERS.register("eagle", EagleTrigger::new);
    public static final Supplier<GarrisonTrigger> GARRISON =
            TRIGGERS.register("garrison", GarrisonTrigger::new);
    public static final Supplier<HuntTrigger> HUNT =
            TRIGGERS.register("hunt", HuntTrigger::new);
    public static final Supplier<TournamentTrigger> TOURNAMENT =
            TRIGGERS.register("tournament", TournamentTrigger::new);

    public static void register(IEventBus bus) {
        TRIGGERS.register(bus);
    }
}
