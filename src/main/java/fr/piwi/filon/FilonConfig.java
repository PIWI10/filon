package fr.piwi.filon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Réglages de config/filon.json. Ce sont de simples données, sans classe de Minecraft, pour pouvoir
 * les tester sans lancer le jeu. Un objet n'est jamais modifié une fois en service : chaque
 * changement passe par une copie (voir {@link ConfigStore}), donc un filon en cours garde ses réglages.
 */
public final class FilonConfig {
	public static final int MAX_BLOCKS_LIMIT = 1024;
	public static final String DEFAULT_COLOR = "#4FD8FF";

	/** Comment la touche Filon arme le minage. */
	public enum Mode {
		/** Il faut tenir la touche au moment où le bloc casse. */
		@SerializedName("hold") HOLD,
		/** Un appui active, un appui désactive. */
		@SerializedName("toggle") TOGGLE
	}

	/** Rôle de la liste {@link #blocks}. */
	public enum ListMode {
		/** Liste ignorée : tous les blocs peuvent former un filon. */
		@SerializedName("off") OFF,
		/** Seuls les blocs de la liste. */
		@SerializedName("allow") ALLOW,
		/** Tous les blocs sauf ceux de la liste. */
		@SerializedName("deny") DENY
	}

	/** Nombre maximum de blocs d'un filon, bloc de départ compris. */
	@SerializedName(value = "maxBlocks", alternate = {"maxBlocs"})
	public int maxBlocks = 64;
	public Mode mode = Mode.HOLD;
	/** Ce que mine un coup : le filon, un tunnel, un escalier, un arbre… (molette, touche Filon tenue). */
	public MiningShape shape = MiningShape.VEIN;
	/** Côté du tunnel et du carré : 1, 3, 5, 7 ou 9. */
	public int size = 3;
	/** Ne jamais casser un bloc qui retient de la lave ou de l'eau (sur ses côtés ou au-dessus). */
	public boolean protectFluids = true;
	/** S'arrêter quand l'inventaire n'a plus de case libre (sinon les blocs tombent par terre). */
	public boolean stopWhenFull = true;
	/**
	 * Prendre tout seul dans la barre d'outils l'outil qui casse le mieux chaque bloc. Désactivé par
	 * défaut : beaucoup de serveurs considèrent l'« auto-tool » comme de la triche.
	 */
	public boolean autoTool = false;
	/** Pendant un filon, un clic gauche sur un bloc l'ajoute à la file (sinon : il arrête le filon). */
	public boolean queueOnClick = true;
	/** Récolte (clic droit sur une plante mûre) : replanter avec les graines de l'inventaire. */
	public boolean replant = true;
	/** On s'arrête quand l'outil n'a plus que cette durabilité (0 = jusqu'à la casse). */
	@SerializedName(value = "durabilityMargin", alternate = {"margeDurabilite"})
	public int durabilityMargin = 2;
	/** Ne jamais casser un bloc sur lequel on se tient. */
	@SerializedName(value = "protectFloor", alternate = {"protegerSol"})
	public boolean protectFloor = true;
	/** Pas de filon si l'outil en main ne fait pas tomber le bloc (minerai à la main, par exemple). */
	public boolean requireCorrectTool = true;
	/** Les blocs qui se touchent par une arête ou un coin font partie du filon (sinon : faces seulement). */
	public boolean diagonals = true;
	/** Un minerai et sa version deepslate comptent comme le même filon. */
	public boolean oreVariants = true;
	/** On s'arrête quand la barre de faim descend à cette valeur (0 = jamais, 20 = barre pleine). */
	public int minFood = 0;
	/** Affiche la taille du filon visé pendant que la touche est armée. */
	public boolean preview = true;
	/** Trace le contour du filon visé, puis des blocs qui restent pendant le minage. */
	public boolean highlight = true;
	/** Couleur du contour, « #RRGGBB ». */
	public String color = DEFAULT_COLOR;
	public ListMode listMode = ListMode.OFF;
	/** Identifiants (« minecraft:stone ») ou tags (« #minecraft:logs »). */
	public List<String> blocks = new ArrayList<>();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	/** Remet chaque valeur dans ses bornes ; une valeur absente ou inconnue reprend sa valeur par défaut. */
	public FilonConfig normalize() {
		maxBlocks = Math.clamp(maxBlocks, 1, MAX_BLOCKS_LIMIT);
		durabilityMargin = Math.max(0, durabilityMargin);
		minFood = Math.clamp(minFood, 0, 20);
		if (mode == null) {
			mode = Mode.HOLD;
		}
		if (listMode == null) {
			listMode = ListMode.OFF;
		}
		if (shape == null) {
			shape = MiningShape.VEIN;
		}
		size = Math.clamp(size, 1, 9);
		if (size % 2 == 0) {
			size++;
		}
		Integer rgb = parseColor(color);
		color = rgb == null ? DEFAULT_COLOR : formatColor(rgb);
		List<String> clean = new ArrayList<>();
		if (blocks != null) {
			for (String raw : blocks) {
				BlockEntry entry = BlockEntry.parse(raw);
				if (entry != null && !clean.contains(entry.toString())) {
					clean.add(entry.toString());
				}
			}
		}
		blocks = clean;
		return this;
	}

	/** La couleur du contour en entier 0xRRGGBB. */
	public int rgb() {
		Integer rgb = parseColor(color);
		return rgb == null ? parseColor(DEFAULT_COLOR) : rgb;
	}

	/** « #RRGGBB » ou « RRGGBB » → 0xRRGGBB, null si ce n'est pas une couleur. */
	public static Integer parseColor(String text) {
		if (text == null) {
			return null;
		}
		String hex = text.trim();
		if (hex.startsWith("#")) {
			hex = hex.substring(1);
		}
		if (hex.length() != 6) {
			return null;
		}
		try {
			return Integer.parseInt(hex, 16);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static String formatColor(int rgb) {
		return String.format(java.util.Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
	}

	/** @throws com.google.gson.JsonParseException si le texte n'est pas un objet JSON lisible */
	public static FilonConfig fromJson(String json) {
		FilonConfig config = GSON.fromJson(json, FilonConfig.class);
		return (config == null ? new FilonConfig() : config).normalize();
	}

	public String toJson() {
		return GSON.toJson(this) + "\n";
	}

	public FilonConfig copy() {
		return fromJson(toJson());
	}

	public static FilonConfig read(Path file) throws IOException {
		return fromJson(Files.readString(file));
	}

	/** Écrit à côté puis remplace : le fichier n'est jamais à moitié écrit. */
	public void write(Path file) throws IOException {
		Path dir = file.toAbsolutePath().getParent();
		Files.createDirectories(dir);
		Path tmp = Files.createTempFile(dir, "filon", ".json.tmp");
		try {
			Files.writeString(tmp, toJson());
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(tmp);
		}
	}
}
