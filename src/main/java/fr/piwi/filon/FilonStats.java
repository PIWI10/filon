package fr.piwi.filon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ce que Filon a miné depuis le lancement du jeu (pour /filon stats), et un journal des sessions dans
 * config/filon/sessions.jsonl : une ligne JSON par filon, forme ou récolte (date, forme, blocs cassés,
 * laissés, replantés, durée, fin normale ou arrêt). Rien ne quitte l'ordinateur.
 */
public final class FilonStats {
	private static final Map<Block, Integer> BY_BLOCK = new LinkedHashMap<>();
	private static int sessions;
	private static int blocks;
	private static long seconds;

	private FilonStats() {
	}

	static synchronized void broke(Block block) {
		BY_BLOCK.merge(block, 1, Integer::sum);
		blocks++;
	}

	/** Une session vient de se terminer : on la compte et on l'écrit dans le journal. */
	static synchronized void session(String kind, int broken, int left, int replanted, long duration, String end) {
		sessions++;
		seconds += duration;
		Path journal = FilonClient.store().file().toAbsolutePath().getParent().resolve("filon").resolve("sessions.jsonl");
		try {
			Files.createDirectories(journal.getParent());
			Files.writeString(journal, line(OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString(), kind, broken, left, replanted, duration, end) + "\n",
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			FilonClient.LOGGER.warn("Journal des sessions illisible ou non inscriptible : {}", e.getMessage());
		}
	}

	/** Une ligne du journal (les valeurs viennent de Filon : pas d'échappement à faire). */
	static String line(String at, String kind, int broken, int left, int replanted, long duration, String end) {
		return String.format(Locale.ROOT, "{\"at\":\"%s\",\"kind\":\"%s\",\"broken\":%d,\"left\":%d,\"replanted\":%d,\"seconds\":%d,\"end\":\"%s\"}",
				at, kind, broken, left, replanted, duration, end);
	}

	public static synchronized int sessions() {
		return sessions;
	}

	public static synchronized int blocks() {
		return blocks;
	}

	public static synchronized long seconds() {
		return seconds;
	}

	/** Les blocs les plus minés, du plus fréquent au moins fréquent, sous la forme « minecraft:stone × 12 ». */
	public static synchronized List<String> top(int count) {
		List<Map.Entry<Block, Integer>> entries = new ArrayList<>(BY_BLOCK.entrySet());
		entries.sort((a, b) -> b.getValue() - a.getValue());
		List<String> lines = new ArrayList<>();
		for (Map.Entry<Block, Integer> entry : entries.subList(0, Math.min(count, entries.size()))) {
			lines.add(BuiltInRegistries.BLOCK.getKey(entry.getKey()) + " × " + entry.getValue());
		}
		return lines;
	}

	public static synchronized void reset() {
		BY_BLOCK.clear();
		sessions = 0;
		blocks = 0;
		seconds = 0;
	}
}
