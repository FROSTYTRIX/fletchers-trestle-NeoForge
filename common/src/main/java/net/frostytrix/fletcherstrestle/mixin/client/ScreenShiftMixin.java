package net.frostytrix.fletcherstrestle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.frostytrix.fletcherstrestle.client.ShowcaseDirector;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the showcase director hold Shift down, for detailed tooltips (development only, see {@link ShowcaseDirector}). */
@Mixin(Screen.class)
public abstract class ScreenShiftMixin {

    @ModifyReturnValue(method = "hasShiftDown", at = @At("RETURN"), require = 0)
    private static boolean fletcherstrestle$showcaseShift(boolean original) {
        return original || ShowcaseDirector.shiftHeld();
    }
}
