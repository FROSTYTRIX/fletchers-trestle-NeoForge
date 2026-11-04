package net.frostytrix.fletcherstrestle.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Tournament milestones, told apart by {@code event}: a medal ({@code bronze},
 * {@code silver}, {@code gold}), {@code perfect_end} (three 10s in one end) and
 * {@code robin_hood} (an arrow landing on an earlier one in the same round),
 * {@code village_record} (beating the local Fletcher's record).
 */
public class TournamentTrigger extends SimpleCriterionTrigger<TournamentTrigger.Instance> {

    public static final String PERFECT_END = "perfect_end";
    public static final String ROBIN_HOOD = "robin_hood";
    public static final String VILLAGE_RECORD = "village_record";

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, String event) {
        this.trigger(player, inst -> inst.event().equals(event));
    }

    public record Instance(Optional<ContextAwarePredicate> player, String event)
            implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.STRING.fieldOf("event").forGetter(Instance::event)
        ).apply(i, Instance::new));
    }
}
