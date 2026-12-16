package fr.piwi.filon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les fichiers de traduction : mêmes clés partout, mêmes paramètres, et rien d'oublié dans le code. */
class LangFilesTest {
	private static final List<String> LANGUAGES = List.of("en_us", "fr_fr", "de_de", "es_es");
	private static final Pattern PLACEHOLDER = Pattern.compile("%s");
	private static final Pattern COMMAND = Pattern.compile("^/filon ([a-z]+)", Pattern.MULTILINE);

	private static JsonObject lang(String code) throws IOException {
		try (InputStream in = LangFilesTest.class.getResourceAsStream("/assets/filon/lang/" + code + ".json")) {
			assertNotNull(in, code + ".json manque");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	@Test
	void toutesLesLanguesOntLesMemesClesEtLesMemesParametres() throws IOException {
		JsonObject english = lang("en_us");
		for (String code : LANGUAGES) {
			JsonObject other = lang(code);
			assertEquals(new TreeSet<>(english.keySet()), new TreeSet<>(other.keySet()), code + " : clés différentes de en_us");
			for (String key : english.keySet()) {
				assertEquals(count(english.get(key).getAsString()), count(other.get(key).getAsString()),
						code + " : nombre de %s différent pour " + key);
			}
		}
	}

	@Test
	void lAideCiteLesMemesCommandesDansChaqueLangue() throws IOException {
		Set<String> english = commands(lang("en_us").get("filon.cmd.help").getAsString());
		assertTrue(english.containsAll(Set.of("shape", "replant", "highlight", "color", "max", "list")), "aide incomplète : " + english);
		for (String code : LANGUAGES) {
			assertEquals(english, commands(lang(code).get("filon.cmd.help").getAsString()), code + " : l'aide ne cite pas les mêmes commandes");
		}
	}

	@Test
	void chaqueCleCiteeDansLeCodeExiste() throws IOException {
		JsonObject english = lang("en_us");
		Pattern literal = Pattern.compile("\"((?:filon|key\\.filon)\\.[a-z0-9_.]+)\"");
		List<String> missing = new ArrayList<>();
		try (Stream<Path> files = Files.walk(Path.of(System.getProperty("filon.sources"), "main"))) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				Matcher matcher = literal.matcher(Files.readString(file));
				while (matcher.find()) {
					String key = matcher.group(1);
					// Pas des clés : le nom du fichier de réglages, le début des clés de forme.
					if (key.endsWith(".") || key.equals("filon.json")) {
						continue;
					}
					if (!english.has(key)) {
						missing.add(key + " (" + file.getFileName() + ")");
					}
				}
			}
		}
		for (MiningShape shape : MiningShape.values()) {
			if (!english.has(shape.translationKey())) {
				missing.add(shape.translationKey());
			}
		}
		assertTrue(missing.isEmpty(), "clés absentes de en_us.json : " + missing);
	}

	private static long count(String text) {
		return PLACEHOLDER.matcher(text).results().count();
	}

	private static Set<String> commands(String help) {
		Set<String> found = new TreeSet<>();
		Matcher matcher = COMMAND.matcher(help);
		while (matcher.find()) {
			found.add(matcher.group(1));
		}
		return found;
	}
}
