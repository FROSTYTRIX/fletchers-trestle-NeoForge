package net.frostytrix.fletcherstrestle.mixin.client;

import com.mojang.blaze3d.audio.Channel;
import net.frostytrix.fletcherstrestle.client.ShowcaseRecorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Slows every sound down while the showcase recorder films in slow motion (development
 * only, see {@link ShowcaseRecorder}): the game runs several times slower than real time
 * then, and sounds played at a matching lower pitch line up with it. Speeding the recorded
 * sound back up restores both its timing and its pitch. The factor is 1 the rest of the time.
 */
@Mixin(Channel.class)
public abstract class SoundChannelMixin {

    @ModifyVariable(method = "setPitch", at = @At("HEAD"), argsOnly = true, require = 0)
    private float fletcherstrestle$showcasePitch(float pitch) {
        return pitch * ShowcaseRecorder.soundRate();
    }
}
