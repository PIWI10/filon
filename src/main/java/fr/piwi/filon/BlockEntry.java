package fr.piwi.filon;

import java.util.Locale;

/**
 * Une entrée de la liste de blocs de config/filon.json : un identifiant de bloc (« minecraft:stone »)
 * ou un tag (« #minecraft:logs »). Sans espace de noms, c'est « minecraft ».
 * Aucune classe de Minecraft ici : ça se teste sans lancer le jeu.
 */
public record BlockEntry(boolean tag, String namespace, String path) {
	/** Renvoie null si le texte n'est ni un identifiant ni un tag valide. */
	public static BlockEntry parse(String raw) {
		if (raw == null) {
			return null;
		}
		String text = raw.trim().toLowerCase(Locale.ROOT);
		boolean tag = text.startsWith("#");
		if (tag) {
			text = text.substring(1);
		}
		String namespace = "minecraft";
		String path = text;
		int colon = text.indexOf(':');
		if (colon >= 0) {
			namespace = text.substring(0, colon);
			path = text.substring(colon + 1);
		}
		if (!valid(namespace, false) || !valid(path, true)) {
			return null;
		}
		return new BlockEntry(tag, namespace, path);
	}

	private static boolean valid(String text, boolean path) {
		if (text.isEmpty()) {
			return false;
		}
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.' || (path && c == '/');
			if (!ok) {
				return false;
			}
		}
		return true;
	}

	/** « espace:chemin », sans le « # » des tags. */
	public String id() {
		return namespace + ":" + path;
	}

	/** La forme écrite dans le fichier de config. */
	@Override
	public String toString() {
		return (tag ? "#" : "") + id();
	}
}
