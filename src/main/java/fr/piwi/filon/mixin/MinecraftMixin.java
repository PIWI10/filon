package fr.piwi.filon.mixin;

import fr.piwi.filon.FilonClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pendant un filon, c'est Filon qui pilote le minage à la place de continueAttack :
 * sans ça, le jeu annulerait le minage à chaque tick dès qu'on ne vise plus le bloc.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	/** Pendant un filon, un nouveau clic gauche sur un bloc l'ajoute à la file au lieu de le casser. */
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void filon$startAttack(CallbackInfoReturnable<Boolean> cir) {
		if (FilonClient.session().onStartAttack((Minecraft) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void filon$continueAttack(boolean leftClick, CallbackInfo ci) {
		if (FilonClient.session().onContinueAttack((Minecraft) (Object) this)) {
			ci.cancel();
		}
	}
}
