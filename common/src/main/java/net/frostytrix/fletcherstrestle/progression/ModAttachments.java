package net.frostytrix.fletcherstrestle.progression;

import com.mojang.serialization.Codec;
import net.frostytrix.fletcherstrestle.platform.DataAttachment;
import net.frostytrix.fletcherstrestle.platform.Services;

/**
 * Player data attachments for the marksmanship system.
 *
 * <p>{@code ARCHERY_XP} stores total archery XP on the player.
 * {@code copyOnDeath()} keeps it across respawns: the design says XP is
 * never lost on death.</p>
 */
public final class ModAttachments {
    private ModAttachments() {
    }

    public static final DataAttachment<Integer> ARCHERY_XP =
            Services.PLATFORM.attachment("archery_xp", () -> 0, Codec.INT, true);

    public static final DataAttachment<Integer> FOLLOW_THROUGH_STREAK =
            Services.PLATFORM.attachment("follow_through_streak", () -> 0, null, false);

    public static final DataAttachment<ArcherySkills> ARCHERY_SKILLS =
            Services.PLATFORM.attachment("archery_skills", () -> ArcherySkills.EMPTY, ArcherySkills.CODEC, true);

    public static void register() {
    }
}
