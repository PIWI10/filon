package fr.piwi.filon.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Différences d'API propres à Minecraft 26.2 : l'écran passe par mc.gui, le minage reste celui de la 26.1. */
public final class Compat {
	private Compat() {
	}

	public static boolean screenOpen(Minecraft mc) {
		return mc.gui.screen() != null;
	}

	/** Le bloc sous le viseur, null si on ne vise pas un bloc. */
	public static BlockPos targetedBlock(Minecraft mc) {
		return mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
	}

	/** Ce que fait Minecraft.continueAttack (26.2) après chaque tick de minage réussi. */
	public static void afterMiningTick(ClientLevel level, LocalPlayer player, BlockPos pos, Direction face) {
		level.addBreakingBlockEffect(pos, face);
		player.swing(InteractionHand.MAIN_HAND);
	}

	/** Ce que fait Minecraft.startUseItem (26.2) après un clic droit réussi sur un bloc : le geste du bras. */
	public static void afterUseItemOn(LocalPlayer player, InteractionHand hand, ItemStack used, InteractionResult result) {
		if (result instanceof InteractionResult.Success success && success.swingSource() == InteractionResult.SwingSource.CLIENT) {
			player.swing(hand);
		}
	}

	public static void openScreen(Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
		mc.gui.setScreen(screen);
	}

	/** L'écran ouvert, null en jeu. */
	public static net.minecraft.client.gui.screens.Screen screen(Minecraft mc) {
		return mc.gui.screen();
	}
}
