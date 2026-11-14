package net.frostytrix.fletcherstrestle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.frostytrix.fletcherstrestle.client.ShowcaseSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Puts the showcase skin on the local player (development only, see {@link ShowcaseSkin}). */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerSkinMixin {

    @ModifyReturnValue(method = "getSkin", at = @At("RETURN"), require = 0)
    private PlayerSkin fletcherstrestle$showcaseSkin(PlayerSkin original) {
        if (!((Object) this instanceof LocalPlayer)) return original;
        PlayerSkin skin = ShowcaseSkin.get();
        return skin != null ? skin : original;
    }
}
