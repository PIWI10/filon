package fr.piwi.filon;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.Set;

/**
 * Trace le contour du filon dans le monde : celui qu'on vise pendant que la touche est armée, puis les
 * blocs qui restent pendant le minage, le bloc en cours d'une autre couleur.
 *
 * <p>Le tracé passe par les « gizmos » de Minecraft (lignes et faces que le jeu dessine lui-même) :
 * même appel sur toutes les versions prises en charge, aucun mixin dans le moteur de rendu. Appelé à
 * la fin du tick client, donc dans la collecte « par tick » du jeu : le contour reste affiché jusqu'au
 * tick suivant. Le test de profondeur est gardé : un bloc caché derrière d'autres ne se voit pas, le
 * contour ne révèle rien que le joueur ne voit déjà.
 */
final class VeinHighlight {
	/** Couleur du bloc en train d'être cassé. */
	static final int CURRENT_COLOR = 0xFFFFB840;
	private static final float LINE_WIDTH = 2.5F;
	/** Les faces sont posées un poil devant le bloc pour ne pas se battre avec sa texture. */
	private static final double FACE_OFFSET = 0.004;
	private static final int FILL_ALPHA = 0x38;

	private Set<BlockPos> lastCells = Set.of();
	private VeinOutline outline;

	/** Contour de ces blocs (recalculé seulement si la liste a changé), et le bloc en cours à part. */
	void draw(Collection<BlockPos> cells, BlockPos current, int rgb) {
		if (cells.isEmpty() && current == null) {
			return;
		}
		if (outline == null || lastCells.size() != cells.size() || !lastCells.containsAll(cells)) {
			lastCells = Set.copyOf(cells);
			outline = VeinOutline.of(lastCells);
		}
		int stroke = 0xFF000000 | (rgb & 0xFFFFFF);
		int fill = (FILL_ALPHA << 24) | (rgb & 0xFFFFFF);
		for (VeinOutline.Edge edge : outline.edges()) {
			Gizmos.line(new Vec3(edge.x(), edge.y(), edge.z()), new Vec3(edge.endX(), edge.endY(), edge.endZ()), stroke, LINE_WIDTH);
		}
		GizmoStyle faceStyle = GizmoStyle.fill(fill);
		for (VeinOutline.Face face : outline.faces()) {
			Vec3 min = Vec3.atLowerCornerOf(face.pos());
			Vec3 max = min.add(1, 1, 1);
			Vec3 push = Vec3.atLowerCornerOf(face.side().getUnitVec3i()).scale(FACE_OFFSET);
			Gizmos.rect(min.add(push), max.add(push), face.side(), faceStyle);
		}
		if (current != null) {
			Gizmos.cuboid(current, (float) FACE_OFFSET * 2, GizmoStyle.strokeAndFill(CURRENT_COLOR, LINE_WIDTH, (FILL_ALPHA << 24) | (CURRENT_COLOR & 0xFFFFFF)));
		}
	}

	/**
	 * Plus rien n'est à portée : une flèche part du joueur vers le bloc de la file le plus proche, pour
	 * montrer où avancer. Elle s'arrête à trois blocs du joueur.
	 */
	void arrow(LocalPlayer player, BlockPos target, int rgb) {
		Vec3 from = player.position().add(0, 1.0, 0);
		Vec3 toward = Vec3.atCenterOf(target).subtract(from);
		double length = Math.min(3.0, toward.length());
		if (length < 0.5) {
			return;
		}
		Gizmos.arrow(from, from.add(toward.normalize().scale(length)), 0xFF000000 | (rgb & 0xFFFFFF), LINE_WIDTH * 1.5F);
	}

	void clear() {
		lastCells = Set.of();
		outline = null;
	}
}
