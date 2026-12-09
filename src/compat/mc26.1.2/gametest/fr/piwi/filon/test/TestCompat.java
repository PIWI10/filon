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
}
