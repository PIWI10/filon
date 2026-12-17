package fr.piwi.filon;

import com.google.gson.annotations.SerializedName;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Ce que mine Filon à partir du bloc cassé. Change à la molette, la touche Filon tenue. */
public enum MiningShape {
	/** Les blocs identiques qui se touchent (le filon de minerai). */
	@SerializedName("vein") VEIN,
	/** Un tunnel de 3 × 3 qui s'enfonce dans la face frappée. */
	@SerializedName("tunnel") TUNNEL,
	/** Un couloir d'un bloc de large et deux de haut, à la taille du joueur. */
	@SerializedName("corridor") CORRIDOR,
	/** Un escalier d'un bloc de large qui descend devant le joueur (trois blocs de haut). */
	@SerializedName("stairs_down") STAIRS_DOWN,
	/** Un escalier qui monte devant le joueur. */
	@SerializedName("stairs_up") STAIRS_UP,
	/** Un carré de 3 × 3 dans le plan de la face frappée, une seule épaisseur. */
	@SerializedName("square") SQUARE,
	/**
	 * Un arbre : les bûches de la même essence, au niveau du bloc cassé ou au-dessus, à six blocs au plus
	 * du tronc. Une maison en rondins ne part pas en entier comme en mode filon.
	 */
	@SerializedName("tree") TREE;

	/** Une forme géométrique (tunnel, escalier…), par opposition au filon et à l'arbre qui suivent un bloc. */
	public boolean geometric() {
		return this != VEIN && this != TREE;
	}

	/** Une forme dont la section se règle avec /filon size (tunnel, carré). */
	public boolean sized() {
		return this == TUNNEL || this == SQUARE;
	}

	/** Le nom écrit dans config/filon.json et tapé dans /filon shape. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static MiningShape byId(String id) {
		for (MiningShape shape : values()) {
			if (shape.id().equals(id)) {
				return shape;
			}
		}
		return null;
	}

	/** La forme suivante (ou précédente) dans le cycle de la molette. */
	public MiningShape cycle(int steps) {
		MiningShape[] all = values();
		return all[Math.floorMod(ordinal() + steps, all.length)];
	}

	/** Clé de traduction du nom affiché. */
	public String translationKey() {
		return "filon.shape." + id();
	}

	/** Le nom affiché, avec la taille pour le tunnel et le carré (« Tunnel 5×5 »). */
	public Component displayName(int size) {
		return sized() ? Component.translatable(translationKey(), size, size) : Component.translatable(translationKey());
	}
}
