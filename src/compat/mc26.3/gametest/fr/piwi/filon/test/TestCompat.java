package fr.piwi.filon.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

final class TestCompat {
	private TestCompat() {
	}

	static FilonGameTest.Connection connect(TestDedicatedServerContext server) {
		TestDedicatedServerConnection connection = server.connect();
		connection.waitForChunksDownload();
		return connection::close;
	}

	/** Retire les notifications (recette débloquée…) des images de la démo. */
	static void clearToasts(net.minecraft.client.Minecraft mc) {
		mc.gui.toastManager().clear();
	}

	/** Vide le tchat (pour les captures du README). */
	static void clearChat(net.minecraft.client.Minecraft mc) {
		mc.gui.hud.getChat().clearMessages(false);
	}
}
