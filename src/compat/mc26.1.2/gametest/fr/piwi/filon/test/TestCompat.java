package fr.piwi.filon.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;

final class TestCompat {
	private TestCompat() {
	}

	static FilonGameTest.Connection connect(TestDedicatedServerContext server) {
		TestServerConnection connection = server.connect();
		connection.getClientLevel().waitForChunksDownload(ClientGameTestContext.DEFAULT_TIMEOUT);
		return connection::close;
	}

	/** Retire les notifications (recette débloquée…) des images de la démo. */
	static void clearToasts(net.minecraft.client.Minecraft mc) {
		mc.getToastManager().clear();
	}

	/** Vide le tchat (pour les captures du README). */
	static void clearChat(net.minecraft.client.Minecraft mc) {
		mc.gui.getChat().clearMessages(false);
	}
}
