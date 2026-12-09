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
}
