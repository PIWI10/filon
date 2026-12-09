package fr.piwi.filon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le fichier config/filon.json : création, écriture par les commandes, rechargement à chaud. */
class ConfigStoreTest {
	@TempDir
	Path dir;

	private Path file() {
		return dir.resolve("config").resolve("filon.json");
	}

	/** Écrit le fichier comme le ferait un éditeur de texte, avec une date de modification différente. */
	private void edit(String json, int secondsLater) throws IOException {
		Files.createDirectories(file().getParent());
		Files.writeString(file(), json);
		Files.setLastModifiedTime(file(), FileTime.fromMillis(System.currentTimeMillis() + secondsLater * 1000L));
	}

	@Test
	void lePremierLancementCreeLeFichier() throws IOException {
		ConfigStore store = new ConfigStore(file());
		assertEquals(ConfigStore.Poll.RELOADED, store.load());
		assertEquals(64, store.get().maxBlocks);
		String json = Files.readString(file());
		assertTrue(json.contains("\"maxBlocks\": 64"), json);
		assertTrue(json.contains("\"requireCorrectTool\": true"), json);
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll(), "notre propre écriture n'est pas un changement");
	}

	@Test
	void unAncienFichierEstCompleteEtTraduit() throws IOException {
		edit("{\"maxBlocs\": 32, \"margeDurabilite\": 4, \"protegerSol\": true}", 0);
		ConfigStore store = new ConfigStore(file());
		assertEquals(ConfigStore.Poll.RELOADED, store.load());
		assertEquals(32, store.get().maxBlocks);
		String json = Files.readString(file());
		assertTrue(json.contains("\"maxBlocks\": 32"), json);
		assertTrue(json.contains("\"durabilityMargin\": 4"), json);
		assertTrue(json.contains("\"mode\": \"hold\""), json);
	}

	@Test
	void unFichierIllisibleNEstPasEcrase() throws IOException {
		String broken = "{\"maxBlocks\": 12,, }";
		edit(broken, 0);
		ConfigStore store = new ConfigStore(file());
		assertEquals(ConfigStore.Poll.INVALID, store.load());
		assertEquals(64, store.get().maxBlocks, "valeurs par défaut en attendant");
		assertNotNull(store.lastError());
		assertEquals(broken, Files.readString(file()), "le fichier du joueur reste tel quel");
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll(), "l'erreur n'est signalée qu'une fois");
	}

	@Test
	void unFichierModifieALaMainEstRecharge() throws IOException {
		ConfigStore store = new ConfigStore(file());
		store.load();
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll());

		edit("{\"maxBlocks\": 7, \"mode\": \"toggle\", \"listMode\": \"deny\", \"blocks\": [\"stone\"]}", 5);
		assertEquals(ConfigStore.Poll.RELOADED, store.poll());
		assertEquals(7, store.get().maxBlocks);
		assertEquals(FilonConfig.Mode.TOGGLE, store.get().mode);
		assertEquals(List.of("minecraft:stone"), store.get().blocks);
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll());
	}

	@Test
	void uneModificationInvalideGardeLesReglagesPrecedents() throws IOException {
		ConfigStore store = new ConfigStore(file());
		store.load();
		store.update(config -> config.maxBlocks = 99);
		FilonConfig before = store.get();

		edit("{\"maxBlocks\": ", 5);
		assertEquals(ConfigStore.Poll.INVALID, store.poll());
		assertSame(before, store.get());
		assertNotNull(store.lastError());
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll());

		edit("{\"maxBlocks\": 11}", 10);
		assertEquals(ConfigStore.Poll.RELOADED, store.poll());
		assertEquals(11, store.get().maxBlocks);
		assertNull(store.lastError());
	}

	@Test
	void uneCommandeEcritLeFichierSansToucherAuxReglagesEnService() throws IOException {
		ConfigStore store = new ConfigStore(file());
		store.load();
		FilonConfig before = store.get();

		store.update(config -> {
			config.maxBlocks = 5000;
			config.blocks.add("#Logs");
		});
		assertEquals(64, before.maxBlocks, "un filon en cours garde ses réglages");
		assertEquals(FilonConfig.MAX_BLOCKS_LIMIT, store.get().maxBlocks);
		assertEquals(List.of("#minecraft:logs"), store.get().blocks);
		String json = Files.readString(file());
		assertTrue(json.contains("\"maxBlocks\": 1024"), json);
		assertTrue(json.contains("#minecraft:logs"), json);
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll());
	}

	@Test
	void resetRemetLesValeursParDefaut() throws IOException {
		edit("{\"maxBlocks\": 7, \"preview\": false}", 0);
		ConfigStore store = new ConfigStore(file());
		store.load();
		assertEquals(7, store.get().maxBlocks);
		store.set(new FilonConfig());
		assertEquals(64, store.get().maxBlocks);
		assertTrue(Files.readString(file()).contains("\"preview\": true"));
	}

	@Test
	void reloadRecreeUnFichierSupprime() throws IOException {
		ConfigStore store = new ConfigStore(file());
		store.load();
		store.update(config -> config.maxBlocks = 12);
		Files.delete(file());
		assertEquals(ConfigStore.Poll.UNCHANGED, store.poll(), "un fichier absent ne change rien");
		assertEquals(ConfigStore.Poll.RELOADED, store.reload());
		assertTrue(Files.readString(file()).contains("\"maxBlocks\": 12"));
	}
}
