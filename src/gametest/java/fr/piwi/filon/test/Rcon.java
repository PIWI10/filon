package fr.piwi.filon.test;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Client RCON minimal (le protocole de console à distance de Minecraft) : sert à piloter et à
 * interroger un serveur qu'on ne lance pas soi-même, Paper par exemple.
 */
final class Rcon implements Closeable {
	private static final int AUTH = 3;
	private static final int COMMAND = 2;

	private final Socket socket;
	private final DataInputStream in;
	private final OutputStream out;
	private int nextId = 1;

	Rcon(String host, int port, String password) throws IOException {
		socket = new Socket(host, port);
		socket.setSoTimeout(10_000);
		in = new DataInputStream(socket.getInputStream());
		out = socket.getOutputStream();
		int id = send(AUTH, password);
		Packet reply = read();
		// Certains serveurs envoient d'abord une réponse vide avant celle de l'authentification.
		if (reply.type() != 2) {
			reply = read();
		}
		if (reply.id() != id) {
			throw new IOException("RCON: wrong password");
		}
	}

	/** Lance une commande (sans « / ») et renvoie ce que le serveur répond. */
	synchronized String command(String command) {
		try {
			send(COMMAND, command);
			return read().body();
		} catch (IOException e) {
			throw new AssertionError("RCON: " + command + " → " + e, e);
		}
	}

	private int send(int type, String body) throws IOException {
		byte[] text = body.getBytes(StandardCharsets.UTF_8);
		int id = nextId++;
		ByteBuffer packet = ByteBuffer.allocate(4 + 4 + 4 + text.length + 2).order(ByteOrder.LITTLE_ENDIAN);
		packet.putInt(4 + 4 + text.length + 2).putInt(id).putInt(type).put(text).put((byte) 0).put((byte) 0);
		out.write(packet.array());
		out.flush();
		return id;
	}

	private Packet read() throws IOException {
		byte[] header = new byte[4];
		in.readFully(header);
		int length = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt();
		byte[] rest = new byte[length];
		in.readFully(rest);
		ByteBuffer buffer = ByteBuffer.wrap(rest).order(ByteOrder.LITTLE_ENDIAN);
		int id = buffer.getInt();
		int type = buffer.getInt();
		String body = new String(rest, 8, Math.max(0, length - 10), StandardCharsets.UTF_8);
		return new Packet(id, type, body);
	}

	private record Packet(int id, int type, String body) {
	}

	@Override
	public void close() throws IOException {
		socket.close();
	}
}
