package fr.piwi.filon.mixin;

import fr.piwi.filon.FilonClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * La molette, touche Filon tenue, change la forme de minage (filon, tunnel, escalier…) au lieu de la
 * case de la barre d'outils : sans ça, changer de forme changerait aussi d'outil.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void filon$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (FilonClient.scrolled(vertical)) {
			ci.cancel();
		}
	}
}
