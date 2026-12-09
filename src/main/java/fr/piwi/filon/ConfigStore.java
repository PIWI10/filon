package fr.piwi.filon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Les réglages en service et leur fichier : lecture au démarrage, écriture quand une commande change
 * une valeur, rechargement à chaud quand le fichier est modifié à la main. Sans classe de Minecraft.
 */
public final class ConfigStore {
	/** Résultat d'un passage sur le fichier. */
	public enum Poll {
		/** Rien de neuf. */
		UNCHANGED,
		/** Le fichier a changé et ses réglages sont en service. */
		RELOADED,
		/** Le fichier a changé mais il est illisible : les réglages précédents restent en service. */
		INVALID
	}

	private final Path file;
	private FilonConfig config = new FilonConfig();
	/** Date et taille du fichier tel qu'on l'a lu ou écrit pour la dernière fois. */
	private String stamp;
	private String lastError;

	public ConfigStore(Path file) {
		this.file = file;
	}

	public Path file() {
		return file;
	}

	public FilonConfig get() {
		return config;
	}

	/** Message de la dernière erreur de lecture (pour l'afficher au joueur). */
	public String lastError() {
		return lastError;
	}

	/**
	 * Premier chargement : crée le fichier avec les valeurs par défaut s'il n'existe pas, le complète
	 * s'il lui manque des réglages. Un fichier illisible n'est pas écrasé.
	 */
	public Poll load() {
		if (!Files.exists(file)) {
			config = new FilonConfig();
			save();
			return Poll.RELOADED;
		}
		Poll result = read();
		if (result == Poll.RELOADED) {
			save();
		}
		return result;
	}

	/** À appeler de temps en temps : recharge le fichier s'il a changé depuis la dernière fois. */
	public Poll poll() {
		String current = currentStamp();
		if (current == null || current.equals(stamp)) {
			return Poll.UNCHANGED;
		}
		return read();
	}

	/** Relit le fichier même s'il n'a pas changé. */
	public Poll reload() {
		if (!Files.exists(file)) {
			save();
			return Poll.RELOADED;
		}
		return read();
	}

	/** Applique un changement sur une copie, met la copie en service et l'écrit dans le fichier. */
	public void update(Consumer<FilonConfig> change) {
		FilonConfig next = config.copy();
		change.accept(next);
		config = next.normalize();
		save();
	}

	/** Remplace tous les réglages (retour aux valeurs par défaut, par exemple) et les écrit. */
	public void set(FilonConfig next) {
		config = next.normalize();
		save();
	}

	private Poll read() {
		stamp = currentStamp();
		try {
			config = FilonConfig.read(file);
			lastError = null;
			return Poll.RELOADED;
		} catch (NoSuchFileException e) {
			return Poll.UNCHANGED;
		} catch (Exception e) {
			lastError = Objects.toString(e.getMessage(), e.getClass().getSimpleName()).lines().findFirst().orElse("?");
			return Poll.INVALID;
		}
	}

	private void save() {
		try {
			config.write(file);
			lastError = null;
		} catch (IOException e) {
			lastError = Objects.toString(e.getMessage(), e.getClass().getSimpleName());
		}
		stamp = currentStamp();
	}

	private String currentStamp() {
		try {
			return Files.getLastModifiedTime(file).toMillis() + ":" + Files.size(file);
		} catch (IOException e) {
			return null;
		}
	}
}
