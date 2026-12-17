package fr.piwi.filon.test;

import fr.piwi.filon.FilonClient;
import fr.piwi.filon.FilonConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Le même client, cette fois contre un vrai serveur Paper (le logiciel de la plupart des serveurs
 * publics), lancé à part : scripts/paper.sh ou .github/workflows/paper.yml. Paper vérifie lui-même la
 * distance et le temps de chaque bloc cassé ; ce test montre qu'il accepte tout ce que fait Filon.
 *
 * <p>Le serveur est piloté et interrogé par RCON ({@code execute if block}) : c'est lui qui dit ce qui a
 * vraiment été cassé. Sans FILON_PAPER, ce test ne fait rien (et FilonGameTest joue ses scènes).
 */
public class PaperGameTest implements FabricClientGameTest {
	private ClientGameTestContext ctx;
	private Rcon rcon;
	private final List<String> errors = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext ctx) {
		String address = System.getenv("FILON_PAPER");
		if (address == null) {
			return;
		}
		String[] rconParts = System.getenv().getOrDefault("FILON_RCON", "127.0.0.1:25575:filon-test").split(":", 3);
		try (Rcon rcon = new Rcon(rconParts[0], Integer.parseInt(rconParts[1]), rconParts[2])) {
			this.ctx = ctx;
			this.rcon = rcon;
			FilonClient.LOGGER.info("[paper] serveur : {}", System.getenv().getOrDefault("FILON_PAPER_BUILD", "Paper"));
			// Paper 26.3+ démarre avec la liste blanche activée par défaut.
			rcon.command("whitelist off");
			ctx.runOnClient(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address),
					new ServerData("Paper", address, ServerData.Type.OTHER), false, null));
			ctx.waitFor(mc -> mc.player != null && mc.level != null, 1200);
			ctx.waitTicks(60);
			rcon.command("gamemode survival @a");
			rcon.command("gamerule show_advancement_messages false");
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			ctx.getInput().resizeWindow(1280, 720);

			veinAtNormalSpeed();
			tunnelKeepsTheChest();
			harvestAndReplant();
			clickQueuesAnotherVein();
			autoToolAndGravel();

			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			ctx.runOnClient(mc -> mc.disconnect(new TitleScreen(), false));
			ctx.waitFor(mc -> mc.level == null, 600);
			check(errors.isEmpty(), "Paper : " + String.join(" ; ", errors));
			FilonClient.LOGGER.info("[paper] OK : Paper a accepté chaque bloc cassé et chaque graine plantée par Filon");
		} catch (IOException e) {
			throw new AssertionError("Paper/RCON injoignable (" + address + ") : " + e, e);
		}
	}

	/** Le filon à portée part en entier, au temps de cassage normal ; hors de portée, rien ne bouge. */
	private void veinAtNormalSpeed() {
		List<BlockPos> reachable = List.of(new BlockPos(3, 100, 5), new BlockPos(3, 101, 5), new BlockPos(3, 102, 5),
				new BlockPos(4, 101, 6), new BlockPos(4, 102, 6), new BlockPos(2, 100, 6), new BlockPos(3, 100, 7));
		List<BlockPos> outOfReach = List.of(new BlockPos(3, 100, 8), new BlockPos(3, 100, 9), new BlockPos(3, 100, 10));
		arena();
		for (BlockPos pos : reachable) {
			rcon.command(setblock(pos, "iron_ore"));
		}
		for (BlockPos pos : outOfReach) {
			rcon.command(setblock(pos, "iron_ore"));
		}
		equip("iron_pickaxe");
		aim(reachable.getFirst());
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == reachable.size() + outOfReach.size(), 100);
		long start = ctx.computeOnClient(mc -> mc.level.getGameTime());
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		long ticks = ctx.computeOnClient(mc -> mc.level.getGameTime()) - start;
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		int before = errors.size();
		for (BlockPos pos : reachable) {
			expect(pos, "minecraft:air", "filon");
		}
		for (BlockPos pos : outOfReach) {
			expect(pos, "minecraft:iron_ore", "filon hors de portée");
		}
		if (ticks < reachable.size() * 15L) {
			errors.add("filon trop rapide (" + ticks + " ticks)");
		}
		FilonClient.LOGGER.info("[paper] scène filon : {} blocs en {} ticks, {} erreur(s)", reachable.size(), ticks, errors.size() - before);
	}

	/** Tunnel 3 × 3 sur deux couches ; le coffre sur son chemin reste. */
	private void tunnelKeepsTheChest() {
		arena();
		rcon.command("fill -3 100 6 9 104 10 stone");
		BlockPos chest = new BlockPos(4, 102, 7);
		rcon.command(setblock(chest, "chest"));
		equip("iron_pickaxe");
		command("filon shape tunnel");
		command("filon max 18");
		aim(new BlockPos(3, 101, 6));
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == 17, 100);
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 3000);
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		int before = errors.size();
		for (int z = 6; z <= 7; z++) {
			for (int x = 2; x <= 4; x++) {
				for (int y = 100; y <= 102; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (!pos.equals(chest)) {
						expect(pos, "minecraft:air", "tunnel");
					}
				}
			}
		}
		expect(chest, "minecraft:chest", "coffre");
		expect(new BlockPos(3, 101, 8), "minecraft:stone", "fond du tunnel");
		expect(new BlockPos(1, 101, 6), "minecraft:stone", "paroi du tunnel");
		FilonClient.LOGGER.info("[paper] scène tunnel : {} erreur(s)", errors.size() - before);
		command("filon shape vein");
		command("filon max 64");
	}

	/** Clic droit sur le blé mûr, touche tenue : ce qui est à portée est cueilli et replanté, le reste reste mûr. */
	private void harvestAndReplant() {
		arena();
		// Les plantes ne poussent pas pendant la scène : l'âge vérifié à la fin est celui qu'on a mis.
		rcon.command("gamerule random_tick_speed 0");
		rcon.command("fill -1 99 4 7 99 12 farmland");
		rcon.command("fill -1 100 4 7 100 12 wheat[age=7]");
		BlockPos young = new BlockPos(3, 100, 6);
		rcon.command(setblock(young, "wheat[age=3]"));
		rcon.command("clear @a");
		rcon.command("give @a iron_hoe");
		rcon.command("item replace entity @a hotbar.3 with wheat_seeds 64");
		command("filon max 100");
		ctx.waitTicks(30);
		aim(new BlockPos(3, 100, 4));
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == 80, 100);
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		int before = errors.size();
		int picked = 0;
		for (int x = -1; x <= 7; x++) {
			for (int z = 4; z <= 12; z++) {
				BlockPos pos = new BlockPos(x, 100, z);
				if (pos.equals(young)) {
					expect(pos, "minecraft:wheat[age=3]", "jeune pousse");
				} else if (is(pos, "minecraft:wheat[age=0]")) {
					picked++;
				} else {
					expect(pos, "minecraft:wheat[age=7]", "récolte (cueillie sans être replantée ?)");
				}
			}
		}
		int replanted = ctx.computeOnClient(mc -> FilonClient.session().replanted());
		if (picked < 14 || replanted != picked) {
			errors.add("récolte : " + picked + " replantées côté serveur, " + replanted + " semis côté client");
		}
		command("filon max 64");
		FilonClient.LOGGER.info("[paper] scène récolte : {} plantes cueillies et replantées, {} erreur(s)", picked, errors.size() - before);
	}

	/** Pendant un filon de fer, un clic sur un filon d'or l'ajoute à la file ; Paper accepte tout, le coffre reste. */
	private void clickQueuesAnotherVein() {
		List<BlockPos> iron = List.of(new BlockPos(3, 100, 5), new BlockPos(3, 101, 5), new BlockPos(3, 102, 5), new BlockPos(4, 102, 6));
		List<BlockPos> gold = List.of(new BlockPos(0, 100, 5), new BlockPos(0, 101, 5), new BlockPos(0, 102, 5));
		BlockPos chest = new BlockPos(6, 101, 5);
		arena();
		for (BlockPos pos : iron) rcon.command(setblock(pos, "iron_ore"));
		for (BlockPos pos : gold) rcon.command(setblock(pos, "gold_ore"));
		rcon.command(setblock(chest, "chest"));
		equip("iron_pickaxe");
		aim(iron.get(1));
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		ctx.getInput().releaseKey(options -> options.keyAttack);
		aim(gold.get(1));
		ctx.getInput().pressKey(options -> options.keyAttack);
		ctx.waitTicks(3);
		aim(chest);
		ctx.getInput().pressKey(options -> options.keyAttack);
		ctx.waitTicks(3);
		int queued = ctx.computeOnClient(mc -> FilonClient.session().queued());
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		int before = errors.size();
		if (queued != gold.size()) errors.add("file : " + queued + " blocs ajoutés au lieu de " + gold.size());
		for (BlockPos pos : iron) expect(pos, "minecraft:air", "file (fer)");
		for (BlockPos pos : gold) expect(pos, "minecraft:air", "file (or)");
		expect(chest, "minecraft:chest", "file (coffre)");
		FilonClient.LOGGER.info("[paper] scène file d'attente : {} blocs ajoutés par un clic, {} erreur(s)", queued, errors.size() - before);
	}

	/** Carré 3 × 3 terre + pierre avec choix de l'outil automatique, puis gravier retombé dans un tunnel. */
	private void autoToolAndGravel() {
		int before = errors.size();
		arena();
		rcon.command("fill -3 100 6 9 104 7 stone");
		rcon.command("fill 3 100 6 3 102 6 dirt");
		rcon.command("clear @a");
		rcon.command("item replace entity @a hotbar.0 with iron_shovel");
		rcon.command("item replace entity @a hotbar.1 with iron_pickaxe");
		command("filon shape square");
		command("filon autotool on");
		ctx.waitTicks(20);
		aim(new BlockPos(3, 101, 6));
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		for (int x = 2; x <= 4; x++) for (int y = 100; y <= 102; y++) expect(new BlockPos(x, y, 6), "minecraft:air", "outil auto");
		command("filon autotool off");

		arena();
		rcon.command("fill -3 100 6 9 104 10 stone");
		rcon.command("setblock 3 103 6 gravel");
		rcon.command("setblock 3 104 6 gravel");
		equip("iron_pickaxe");
		command("filon shape tunnel");
		command("filon max 9");
		aim(new BlockPos(3, 101, 6));
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(30);
		for (int x = 2; x <= 4; x++) for (int y = 100; y <= 104; y++) {
			if (x == 3 || y <= 102) expect(new BlockPos(x, y, 6), "minecraft:air", "gravier");
		}
		command("filon shape vein");
		command("filon max 64");
		FilonClient.LOGGER.info("[paper] scène outil auto + gravier : {} erreur(s)", errors.size() - before);
	}

	// ------------------------------------------------------------------ outils

	/** Demande au serveur si le bloc en {@code pos} est bien {@code block} (état compris). */
	private void expect(BlockPos pos, String block, String what) {
		if (!is(pos, block)) {
			errors.add(what + " : " + pos + " n'est pas " + block + " côté serveur");
		}
	}

	private boolean is(BlockPos pos, String block) {
		return rcon.command("execute if block " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block).contains("passed");
	}

	private void arena() {
		rcon.command("fill -3 99 -3 9 99 12 stone");
		rcon.command("fill -3 100 -3 9 106 12 air");
		rcon.command("kill @e[type=item]");
		rcon.command("tp @a 3.5 100 3.5 0 0");
		ctx.waitTicks(20);
	}

	private void equip(String item) {
		rcon.command("clear @a");
		rcon.command("give @a " + item);
		ctx.waitTicks(30);
	}

	private void aim(BlockPos pos) {
		ctx.getInput().lookAt(pos);
		ctx.waitTicks(2);
		BlockPos aimed = ctx.computeOnClient(mc -> mc.hitResult instanceof BlockHitResult hit ? hit.getBlockPos() : null);
		check(pos.equals(aimed), "le joueur devrait viser " + pos + " mais vise " + aimed);
	}

	private void command(String text) {
		ctx.runOnClient(mc -> mc.player.connection.sendCommand(text));
		ctx.waitTicks(2);
	}

	private static String setblock(BlockPos pos, String block) {
		return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
