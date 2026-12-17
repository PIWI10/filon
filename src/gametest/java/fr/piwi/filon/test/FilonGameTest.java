package fr.piwi.filon.test;

import fr.piwi.filon.FilonClient;
import fr.piwi.filon.FilonConfig;
import fr.piwi.filon.MiningShape;
import fr.piwi.filon.compat.Compat;
import fr.piwi.filon.screen.SettingsScreens;
import fr.piwi.filon.screen.FilonModMenu;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Un vrai client avec Filon se connecte à un serveur dédié qui n'a aucun mod, mine des filons comme
 * le ferait un joueur (touches et clic gauche simulés), et on vérifie côté SERVEUR ce qui a été cassé.
 * Chaque scène couvre un réglage : mode maintenu, aperçu, commandes, mode bascule, liste de blocs,
 * outil adapté, rechargement à chaud du fichier.
 */
public class FilonGameTest implements FabricClientGameTest {
	/** Colonne de trois blocs devant le joueur ; on casse celui du milieu, à hauteur des yeux. */
	private static final BlockPos LOW = new BlockPos(3, 100, 5);
	private static final BlockPos MIDDLE = new BlockPos(3, 101, 5);
	private static final BlockPos HIGH = new BlockPos(3, 102, 5);

	private ClientGameTestContext ctx;
	private TestDedicatedServerContext server;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		// Contre Paper (FILON_PAPER), seul PaperGameTest joue.
		if (System.getenv("FILON_PAPER") != null) {
			return;
		}
		Properties props = new Properties();
		props.setProperty("spawn-protection", "0");
		// Un port à part : un autre test en jeu (d'un autre mod) peut tourner en même temps sur 25565.
		props.setProperty("server-port", System.getenv().getOrDefault("FILON_TEST_PORT", "25591"));
		try (TestDedicatedServerContext server = ctx.worldBuilder().setUseConsistentSettings(true).createServer(props);
			 Connection connection = TestCompat.connect(server)) {
			this.ctx = ctx;
			this.server = server;
			server.runCommand("gamemode survival @a");
			// Les réglages du test précédent ne doivent pas déteindre sur celui-ci.
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			ctx.getInput().resizeWindow(1280, 720);
			ctx.waitTicks(5);

			holdModeRespectsReachAndSpeed();
			commandsToggleAndBlockList();
			correctToolRequired();
			hotReloadOfTheConfigFile();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			outlineIsDrawn();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			tunnelChosenWithTheWheel();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			treeStaysAboveTheCut();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			harvestAndReplant();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			clickQueuesAnotherVein();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			safetyAndComfort();
			settingsScreen();
			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			wallOfDiamonds();

			ctx.runOnClient(mc -> FilonClient.store().set(new FilonConfig()));
			FilonClient.LOGGER.info("[test] OK : toutes les scènes sont passées");
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	// ------------------------------------------------------------------ scène 5 : un filon dans un mur

	/**
	 * Un filon en diagonale dans un mur de pierre, avec un minerai deepslate au milieu. C'est aussi la scène
	 * des captures d'écran du README : elle passe en dernier, quand les notifications du début ont disparu.
	 */
	private void wallOfDiamonds() {
		List<BlockPos> vein = List.of(
				new BlockPos(3, 101, 6), new BlockPos(2, 100, 6), new BlockPos(3, 100, 6), new BlockPos(4, 101, 6),
				new BlockPos(4, 102, 6), new BlockPos(5, 102, 6), new BlockPos(5, 103, 6));
		BlockPos deepslate = new BlockPos(4, 102, 6);
		arena();
		server.runCommand("fill -3 100 6 9 104 7 stone");
		for (BlockPos pos : vein) {
			server.runCommand(setblock(pos, pos.equals(deepslate) ? "deepslate_diamond_ore" : "diamond_ore"));
		}
		equip("iron_pickaxe");
		// Pas d'annonce de progrès dans le tchat de l'animation du README.
		server.runCommand("gamerule show_advancement_messages false");
		// Le temps que les messages des scènes précédentes s'effacent du tchat.
		ctx.waitTicks(220);

		aim(vein.getFirst());
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == vein.size(), 40);
		ctx.waitTicks(2);
		screenshot("filon-apercu");

		// Images de l'animation du README (FILON_DEMO_FRAMES=1, voir scripts/demo-gif.sh) : un tick sur deux.
		boolean frames = System.getenv("FILON_DEMO_FRAMES") != null;
		for (int i = 0; frames && i < 25; i++) {
			frame();
		}
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		if (frames) {
			while (ctx.computeOnClient(mc -> FilonClient.session().isActive())) {
				frame();
			}
		} else {
			ctx.waitTicks(25);
			screenshot("filon-en-cours");
			ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		}
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		for (int i = 0; frames && i < 20; i++) {
			frame();
		}
		ctx.waitTicks(10);
		screenshot("filon-fini");

		Map<BlockPos, Block> blocks = onServer(concat(vein, List.of(new BlockPos(3, 102, 6), new BlockPos(3, 101, 7))));
		List<String> errors = new ArrayList<>();
		for (BlockPos pos : vein) {
			if (blocks.get(pos) != Blocks.AIR) errors.add(pos + " devrait être cassé (serveur : " + blocks.get(pos) + ")");
		}
		if (blocks.get(new BlockPos(3, 102, 6)) != Blocks.STONE) errors.add("la pierre du mur a été cassée");
		if (blocks.get(new BlockPos(3, 101, 7)) != Blocks.STONE) errors.add("la pierre derrière le filon a été cassée");
		check(errors.isEmpty(), "mur de diamants : " + String.join(" ; ", errors));
		FilonClient.LOGGER.info("[test] OK scène 5 : {} minerais (dont 1 deepslate) cassés dans le mur, la pierre est intacte", vein.size());
	}

	// ------------------------------------------------------------------ scène 7 : tunnel, choisi à la molette

	/**
	 * La molette, touche Filon tenue, passe du filon au tunnel sans changer de case. Le tunnel 3 × 3
	 * creuse deux couches dans le mur et laisse le coffre qui se trouvait sur son chemin.
	 */
	private void tunnelChosenWithTheWheel() {
		arena();
		server.runCommand("fill -3 100 6 9 104 10 stone");
		BlockPos chest = new BlockPos(4, 102, 7);
		server.runCommand(setblock(chest, "chest"));
		equip("iron_pickaxe");
		command("filon max 18");

		BlockPos target = new BlockPos(3, 101, 6);
		aim(target);
		int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitTicks(2);
		// Un cran découpé en quatre (pavé tactile) : une seule forme plus loin, pas quatre.
		for (int i = 0; i < 4; i++) {
			ctx.getInput().scroll(-0.25);
			ctx.waitTicks(1);
		}
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> FilonClient.config().shape) == MiningShape.TUNNEL,
				"quatre quarts de cran devaient passer au tunnel, forme : " + ctx.computeOnClient(mc -> FilonClient.config().shape));
		// Un cran de plus, puis un cran en arrière.
		ctx.getInput().scroll(-1);
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> FilonClient.config().shape) == MiningShape.CORRIDOR, "un cran de plus devait donner le couloir");
		ctx.getInput().scroll(1);
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> FilonClient.config().shape) == MiningShape.TUNNEL, "un cran en arrière devait revenir au tunnel");
		check(ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot()) == slot, "la molette a changé de case alors que la touche Filon était tenue");
		// 8 blocs autour du bloc visé + 8 dans la couche suivante (le coffre reste) + le bloc visé.
		ctx.waitFor(mc -> FilonClient.previewCount() == 17, 40);

		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		// Capture du README : le tunnel à moitié creusé, le reste entouré, le bloc en cours en ambre.
		ctx.waitTicks(70);
		galleryShot("forme-tunnel");
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 3000);
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);

		List<BlockPos> tunnel = new ArrayList<>();
		for (int z = 6; z <= 7; z++) {
			for (int x = 2; x <= 4; x++) {
				for (int y = 100; y <= 102; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (!pos.equals(chest)) {
						tunnel.add(pos);
					}
				}
			}
		}
		List<BlockPos> walls = List.of(new BlockPos(3, 101, 8), new BlockPos(1, 101, 6), new BlockPos(5, 101, 7), new BlockPos(3, 103, 6), new BlockPos(3, 99, 6));
		Map<BlockPos, Block> blocks = onServer(concat(tunnel, walls, List.of(chest)));
		List<String> errors = new ArrayList<>();
		for (BlockPos pos : tunnel) {
			if (blocks.get(pos) != Blocks.AIR) errors.add(pos + " devrait être creusé (serveur : " + blocks.get(pos) + ")");
		}
		for (BlockPos pos : walls) {
			if (blocks.get(pos) != Blocks.STONE) errors.add(pos + " est hors du tunnel (serveur : " + blocks.get(pos) + ")");
		}
		if (blocks.get(chest) != Blocks.CHEST) errors.add("le coffre a été cassé");
		check(errors.isEmpty(), "tunnel : " + String.join(" ; ", errors));
		FilonClient.LOGGER.info("[test] OK scène 7 : forme changée à la molette sans changer de case, tunnel 3×3 de {} blocs, le coffre et les murs intacts", tunnel.size());
	}

	// ------------------------------------------------------------------ scène 8 : arbre

	/** En mode arbre, les bûches au-dessus de la coupe partent, celle du dessous et les feuilles restent. */
	private void treeStaysAboveTheCut() {
		arena();
		List<BlockPos> above = List.of(new BlockPos(3, 102, 5), new BlockPos(3, 103, 5), new BlockPos(3, 104, 5),
				new BlockPos(4, 104, 6), new BlockPos(2, 104, 5));
		BlockPos cut = new BlockPos(3, 101, 5);
		BlockPos stump = new BlockPos(3, 100, 5);
		BlockPos leaves = new BlockPos(3, 105, 5);
		for (BlockPos pos : concat(above, List.of(cut, stump))) {
			server.runCommand(setblock(pos, "oak_log"));
		}
		server.runCommand(setblock(leaves, "oak_leaves[persistent=true]"));
		equip("iron_axe");
		command("filon shape tree");

		aim(cut);
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == above.size() + 1, 40);
		galleryShot("forme-arbre");
		breakBlock(cut);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);

		Map<BlockPos, Block> blocks = onServer(concat(above, List.of(stump, leaves)));
		List<String> errors = new ArrayList<>();
		for (BlockPos pos : above) {
			if (blocks.get(pos) != Blocks.AIR) errors.add(pos + " devrait être abattu (serveur : " + blocks.get(pos) + ")");
		}
		if (blocks.get(stump) != Blocks.OAK_LOG) errors.add("la bûche sous la coupe a été cassée");
		if (blocks.get(leaves) != Blocks.OAK_LEAVES) errors.add("les feuilles ont été cassées");
		check(errors.isEmpty(), "arbre : " + String.join(" ; ", errors));
		FilonClient.LOGGER.info("[test] OK scène 8 : arbre abattu au-dessus de la coupe ({} bûches), souche et feuilles intactes", above.size() + 1);
	}

	// ------------------------------------------------------------------ scène 9 : récolte

	/**
	 * Clic droit sur une plante mûre, touche tenue : tout le champ mûr est cueilli puis replanté avec les
	 * graines de la barre d'outils, la plante pas encore mûre reste, et la houe revient en main.
	 */
	private void harvestAndReplant() {
		arena();
		// Les plantes ne poussent pas pendant la scène : l'âge vérifié à la fin est celui qu'on a mis.
		server.runCommand("gamerule random_tick_speed 0");
		// Un champ de 9 × 9 plus grand que la portée du bras : seules les plantes dont la terre est à
		// portée sont cueillies, et chacune d'elles est replantée.
		server.runCommand("fill -1 99 4 7 99 12 farmland");
		server.runCommand("fill -1 100 4 7 100 12 wheat[age=7]");
		BlockPos young = new BlockPos(3, 100, 6);
		server.runCommand(setblock(young, "wheat[age=3]"));
		server.runCommand("clear @a");
		server.runCommand("give @a iron_hoe");
		server.runCommand("item replace entity @a hotbar.3 with wheat_seeds 64");
		command("filon max 100");
		ctx.waitTicks(30);
		List<BlockPos> field = new ArrayList<>();
		for (int x = -1; x <= 7; x++) {
			for (int z = 4; z <= 12; z++) {
				BlockPos pos = new BlockPos(x, 100, z);
				if (!pos.equals(young)) {
					field.add(pos);
				}
			}
		}

		BlockPos clicked = new BlockPos(3, 100, 4);
		aim(clicked);
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == field.size(), 40);
		galleryShot("recolte");
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);

		Map<BlockPos, BlockState> states = server.computeOnServer(s -> {
			Map<BlockPos, BlockState> result = new LinkedHashMap<>();
			for (BlockPos pos : concat(field, List.of(young))) {
				result.put(pos, s.overworld().getBlockState(pos));
			}
			return result;
		});
		List<String> errors = new ArrayList<>();
		int picked = 0;
		for (BlockPos pos : field) {
			BlockState state = states.get(pos);
			if (!state.is(Blocks.WHEAT)) {
				errors.add(pos + " cueillie sans être replantée (serveur : " + state + ")");
			} else if (state.getValue(CropBlock.AGE) == 0) {
				picked++;
			} else if (state.getValue(CropBlock.AGE) != 7) {
				errors.add(pos + " : âge inattendu (serveur : " + state + ")");
			}
		}
		if (picked < 14) errors.add("seulement " + picked + " plantes cueillies et replantées");
		if (!states.get(young).is(Blocks.WHEAT) || states.get(young).getValue(CropBlock.AGE) != 3) errors.add("la jeune pousse a été touchée");
		int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		if (slot != 0) errors.add("la case de la houe n'est pas revenue (case " + slot + ")");
		int replanted = ctx.computeOnClient(mc -> FilonClient.session().replanted());
		if (replanted != picked) errors.add(replanted + " clics de semis réussis pour " + picked + " plantes replantées");
		check(errors.isEmpty(), "récolte : " + String.join(" ; ", errors));
		command("filon max 64");
		FilonClient.LOGGER.info("[test] OK scène 9 : {} plantes à portée cueillies et toutes replantées, {} hors de portée laissées mûres, la jeune pousse intacte, la houe revenue en main",
				picked, field.size() - picked);
	}

	// ------------------------------------------------------------------ scène 11 : file d'attente

	/**
	 * Pendant un filon de fer, un clic sur un filon d'or voisin l'ajoute à la file (Filon enchaîne les
	 * deux) ; un clic sur un coffre est refusé. Avec /filon queue off, le clic arrête le filon comme avant.
	 */
	private void clickQueuesAnotherVein() {
		List<BlockPos> iron = List.of(new BlockPos(3, 100, 5), new BlockPos(3, 101, 5), new BlockPos(3, 102, 5), new BlockPos(4, 102, 6));
		List<BlockPos> gold = List.of(new BlockPos(0, 100, 5), new BlockPos(0, 101, 5), new BlockPos(0, 102, 5));
		BlockPos chest = new BlockPos(6, 101, 5);
		arena();
		for (BlockPos pos : iron) server.runCommand(setblock(pos, "iron_ore"));
		for (BlockPos pos : gold) server.runCommand(setblock(pos, "gold_ore"));
		server.runCommand(setblock(chest, "chest"));
		equip("iron_pickaxe");

		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(iron.get(1));
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		int before = ctx.computeOnClient(mc -> FilonClient.session().remainingCount());
		aim(gold.get(1));
		ctx.getInput().pressKey(options -> options.keyAttack);
		ctx.waitTicks(3);
		boolean active = ctx.computeOnClient(mc -> FilonClient.session().isActive());
		int queued = ctx.computeOnClient(mc -> FilonClient.session().queued());
		check(active, "un clic pendant le filon l'a arrêté au lieu de remplir la file");
		check(queued == gold.size(), "le clic sur l'or devait ajouter " + gold.size() + " blocs à la file, pas " + queued + " (restants avant : " + before + ")");
		aim(chest);
		ctx.getInput().pressKey(options -> options.keyAttack);
		ctx.waitTicks(3);
		check(ctx.computeOnClient(mc -> FilonClient.session().queued()) == gold.size(), "le coffre ne devait pas entrer dans la file");
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);

		Map<BlockPos, Block> blocks = onServer(concat(iron, gold, List.of(chest)));
		List<String> errors = new ArrayList<>();
		for (BlockPos pos : concat(iron, gold)) {
			if (blocks.get(pos) != Blocks.AIR) errors.add(pos + " devrait être cassé (serveur : " + blocks.get(pos) + ")");
		}
		if (blocks.get(chest) != Blocks.CHEST) errors.add("le coffre a été cassé");

		// File coupée : le clic rend la main au joueur, comme en 1.2.
		command("filon queue off");
		arena();
		for (BlockPos pos : iron) server.runCommand(setblock(pos, "iron_ore"));
		server.runCommand(setblock(gold.get(1), "stone"));
		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(iron.get(1));
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		aim(gold.get(1));
		ctx.getInput().pressKey(options -> options.keyAttack);
		ctx.waitTicks(3);
		if (ctx.computeOnClient(mc -> FilonClient.session().isActive())) errors.add("/filon queue off : le clic devait arrêter le filon");
		ctx.getInput().releaseKey(FilonClient.veinKey());
		command("filon queue on");
		check(errors.isEmpty(), "file d'attente : " + String.join(" ; ", errors));
		FilonClient.LOGGER.info("[test] OK scène 11 : un clic pendant le filon a ajouté le filon d'or ({} blocs) à la file, le coffre refusé, tout cassé côté serveur ; queue off : le clic arrête", gold.size());
	}

	// ------------------------------------------------------------------ scène 12 : sécurité et confort

	/**
	 * La lave reste derrière son bloc, l'inventaire plein arrête Filon, un clic droit retire un bloc de
	 * la file, le gravier retombé dans un tunnel est miné, le carré prend la taille réglée, et l'outil se
	 * choisit tout seul quand on le demande.
	 */
	private void safetyAndComfort() {
		List<String> errors = new ArrayList<>();

		// a. Lave : le minerai qui la retient reste, le reste du filon part.
		arena();
		server.runCommand("fill 1 101 4 2 103 6 stone");
		BlockPos lava = new BlockPos(2, 102, 5);
		server.runCommand(setblock(lava, "lava"));
		BlockPos holding = new BlockPos(3, 102, 5);
		List<BlockPos> free = List.of(new BlockPos(3, 101, 5), new BlockPos(4, 101, 6));
		BlockPos start = new BlockPos(3, 100, 5);
		for (BlockPos pos : concat(free, List.of(holding, start))) server.runCommand(setblock(pos, "iron_ore"));
		equip("iron_pickaxe");
		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(start);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 1200);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		Map<BlockPos, Block> a = onServer(concat(free, List.of(holding, lava, new BlockPos(3, 101, 5))));
		for (BlockPos pos : free) if (a.get(pos) != Blocks.AIR) errors.add("lave : " + pos + " devait être miné");
		if (a.get(holding) != Blocks.IRON_ORE) errors.add("lave : le minerai qui retient la lave a été cassé");

		// b. Inventaire plein : Filon s'arrête avant de casser le bloc suivant.
		arena();
		List<BlockPos> column = List.of(LOW, MIDDLE, HIGH, HIGH.above());
		for (BlockPos pos : column) server.runCommand(setblock(pos, "iron_ore"));
		server.runCommand("clear @a");
		server.runCommand("item replace entity @a hotbar.0 with iron_pickaxe");
		for (int i = 1; i < 9; i++) server.runCommand("item replace entity @a hotbar." + i + " with cobblestone 64");
		for (int i = 0; i < 27; i++) server.runCommand("item replace entity @a inventory." + i + " with cobblestone 64");
		ctx.waitTicks(20);
		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(MIDDLE);
		ctx.waitTicks(40);
		boolean stillMining = ctx.computeOnClient(mc -> FilonClient.session().isActive());
		ctx.getInput().releaseKey(FilonClient.veinKey());
		long left = onServer(List.of(LOW, HIGH, HIGH.above())).values().stream().filter(block -> block == Blocks.IRON_ORE).count();
		if (stillMining || left != 3) errors.add("inventaire plein : Filon devait s'arrêter tout de suite (" + left + " minerais restés sur 3)");

		// c. Clic droit sur un bloc de la file : il en sort, il reste en place.
		arena();
		List<BlockPos> iron = List.of(new BlockPos(3, 100, 5), new BlockPos(3, 101, 5), new BlockPos(3, 102, 5), new BlockPos(4, 102, 6));
		List<BlockPos> gold = List.of(new BlockPos(0, 100, 5), new BlockPos(0, 101, 5), new BlockPos(0, 102, 5));
		for (BlockPos pos : iron) server.runCommand(setblock(pos, "iron_ore"));
		for (BlockPos pos : gold) server.runCommand(setblock(pos, "gold_ore"));
		equip("iron_pickaxe");
		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(iron.get(1));
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		aim(gold.get(1));
		ctx.getInput().pressKey(options -> options.keyAttack);
		ctx.waitTicks(3);
		aim(gold.get(1));
		ctx.getInput().pressKey(options -> options.keyUse);
		ctx.waitTicks(3);
		int queued = ctx.computeOnClient(mc -> FilonClient.session().queued());
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		Map<BlockPos, Block> c = onServer(gold);
		if (queued != 2) errors.add("clic droit : la file devait garder 2 blocs d'or, pas " + queued);
		if (c.get(gold.get(1)) != Blocks.GOLD_ORE) errors.add("clic droit : le bloc retiré de la file a été cassé");
		if (c.get(gold.get(0)) != Blocks.AIR || c.get(gold.get(2)) != Blocks.AIR) errors.add("clic droit : les autres blocs d'or devaient être minés");

		// d. Gravier au-dessus d'un tunnel : il retombe dans le trou et repart dans la file.
		arena();
		server.runCommand("fill -3 100 6 9 104 10 stone");
		List<BlockPos> gravel = List.of(new BlockPos(3, 103, 6), new BlockPos(3, 104, 6));
		for (BlockPos pos : gravel) server.runCommand(setblock(pos, "gravel"));
		equip("iron_pickaxe");
		command("filon shape tunnel");
		command("filon max 9");
		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(new BlockPos(3, 101, 6));
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(30);
		List<BlockPos> layer = new ArrayList<>();
		for (int x = 2; x <= 4; x++) for (int y = 100; y <= 102; y++) layer.add(new BlockPos(x, y, 6));
		Map<BlockPos, Block> d = onServer(concat(layer, gravel));
		for (BlockPos pos : concat(layer, gravel)) {
			if (d.get(pos) != Blocks.AIR) errors.add("gravier : " + pos + " devait être vide (serveur : " + d.get(pos) + ")");
		}

		// e. Carré 5 × 5 : l'aperçu compte 25 blocs.
		arena();
		server.runCommand("fill -3 98 6 9 104 7 stone");
		command("filon shape square");
		command("filon size 5");
		command("filon max 64");
		aim(new BlockPos(3, 101, 6));
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitTicks(15);
		int preview = ctx.computeOnClient(mc -> FilonClient.previewCount());
		ctx.getInput().releaseKey(FilonClient.veinKey());
		if (preview != 25) errors.add("taille 5 : le carré devait compter 25 blocs, pas " + preview);

		// f. Choix de l'outil : pelle pour la terre, pioche pour la pierre, et la case d'origine revient.
		arena();
		server.runCommand("fill -3 100 6 9 104 7 stone");
		server.runCommand("fill 3 100 6 3 102 6 dirt");
		server.runCommand("clear @a");
		server.runCommand("item replace entity @a hotbar.0 with iron_shovel");
		server.runCommand("item replace entity @a hotbar.1 with iron_pickaxe");
		command("filon shape square");
		command("filon size 3");
		command("filon autotool on");
		ctx.waitTicks(20);
		ctx.getInput().holdKey(FilonClient.veinKey());
		breakBlock(new BlockPos(3, 101, 6));
		ctx.waitFor(mc -> FilonClient.session().isActive(), 40);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2400);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		List<BlockPos> square = new ArrayList<>();
		for (int x = 2; x <= 4; x++) for (int y = 100; y <= 102; y++) square.add(new BlockPos(x, y, 6));
		Map<BlockPos, Block> f = onServer(square);
		for (BlockPos pos : square) if (f.get(pos) != Blocks.AIR) errors.add("outil auto : " + pos + " devait être miné (serveur : " + f.get(pos) + ")");
		int slot = ctx.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
		if (slot != 0) errors.add("outil auto : la pelle (case 0) devait revenir en main, case " + slot);
		command("filon autotool off");

		check(errors.isEmpty(), "sécurité et confort : " + String.join(" ; ", errors));
		FilonClient.LOGGER.info("[test] OK scène 12 : lave retenue, arrêt inventaire plein, clic droit retire de la file, gravier retombé miné, carré 5×5, outil choisi tout seul");
	}

	// ------------------------------------------------------------------ scène 10 : écran de réglages

	/**
	 * Avec -PwithScreens (YACL) ou -PwithCloth (Cloth Config, comme dans Lunar), et Mod Menu : /filon config
	 * et le bouton de Mod Menu ouvrent l'écran de la bibliothèque présente. Sans aucune des deux, la
	 * commande le dit au lieu de planter.
	 */
	private void settingsScreen() {
		boolean yacl = FabricLoader.getInstance().isModLoaded(SettingsScreens.YACL);
		boolean cloth = FabricLoader.getInstance().isModLoaded(SettingsScreens.CLOTH);
		if (!yacl && !cloth) {
			command("filon config");
			check(ctx.computeOnClient(mc -> Compat.screen(mc) == null), "/filon config sans bibliothèque d'écran ne doit rien ouvrir");
			FilonClient.LOGGER.info("[test] scène 10 sautée : ni YACL ni Cloth Config (lancer avec -PwithScreens ou -PwithCloth), /filon config le signale sans planter");
			return;
		}
		String expected = yacl ? "YACLScreen" : "clothconfig";
		command("filon shape stairs_down");
		command("filon config");
		ctx.waitTicks(5);
		String opened = ctx.computeOnClient(mc -> Compat.screen(mc) == null ? "rien" : Compat.screen(mc).getClass().getName());
		check(opened.contains(expected), "/filon config devait ouvrir l'écran " + expected + ", ouvert : " + opened);
		ctx.waitTicks(10);
		galleryShot(yacl ? "ecran-reglages" : "ecran-reglages-cloth");
		if (!yacl) {
			// Enregistrer depuis l'écran remet en service ce qu'il affiche, même si la forme a changé entre-temps.
			command("filon shape vein");
			ctx.runOnClient(mc -> ((me.shedaniel.clothconfig2.gui.AbstractConfigScreen) Compat.screen(mc)).saveAll(false));
			ctx.waitTicks(2);
			check(ctx.computeOnClient(mc -> FilonClient.config().shape) == MiningShape.STAIRS_DOWN,
					"« Enregistrer » dans l'écran Cloth Config n'a pas mis les réglages en service");
		}
		ctx.runOnClient(mc -> Compat.openScreen(mc, null));
		ctx.waitTicks(2);
		if (FabricLoader.getInstance().isModLoaded("modmenu")) {
			String fromModMenu = ctx.computeOnClient(mc -> {
				var screen = new FilonModMenu().getModConfigScreenFactory().create(null);
				return screen == null ? "rien" : screen.getClass().getName();
			});
			check(fromModMenu.contains(expected), "le bouton de Mod Menu devait donner l'écran " + expected + " : " + fromModMenu);
		}
		FilonClient.LOGGER.info("[test] OK scène 10 : écran de réglages ({}) ouvert par /filon config et par Mod Menu", yacl ? "YACL" : "Cloth Config");
	}

	// ------------------------------------------------------------------ scène 6 : le contour se voit

	/**
	 * Le contour est vérifié sur l'image elle-même : en magenta (aucun bloc de la scène n'a cette couleur),
	 * on compte les pixels magenta de la capture, contour allumé puis éteint.
	 */
	private void outlineIsDrawn() throws IOException {
		List<BlockPos> vein = List.of(MIDDLE, HIGH, HIGH.east(), LOW.west());
		arena();
		server.runCommand("fill -3 100 6 9 104 7 stone");
		for (BlockPos pos : vein) {
			server.runCommand(setblock(pos, "gold_ore"));
		}
		equip("iron_pickaxe");
		command("filon color #FF00FF");
		aim(MIDDLE);
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == vein.size(), 40);
		ctx.waitTicks(3);
		ctx.runOnClient(TestCompat::clearToasts);
		ctx.waitTicks(1);
		int lit = magentaPixels(ctx.takeScreenshot(TestScreenshotOptions.of("contour-magenta").disableCounterPrefix()));

		command("filon highlight off");
		ctx.waitTicks(3);
		ctx.runOnClient(TestCompat::clearToasts);
		ctx.waitTicks(1);
		int off = magentaPixels(ctx.takeScreenshot(TestScreenshotOptions.of("contour-eteint").disableCounterPrefix()));
		ctx.getInput().releaseKey(FilonClient.veinKey());

		// Le contour de quatre blocs à 2 m fait plusieurs milliers de pixels de trait et de voile.
		check(lit > 2000, "contour allumé : seulement " + lit + " pixels magenta à l'écran");
		check(off < 20, "contour éteint : encore " + off + " pixels magenta à l'écran");
		FilonClient.LOGGER.info("[test] OK scène 6 : contour tracé ({} pixels magenta), rien une fois éteint ({})", lit, off);
	}

	/**
	 * Pixels proches du magenta pur (le voile translucide sur le minerai d'or compte aussi), dans la zone
	 * du monde : ni le tchat ni la barre d'outils du bas, ni les notifications en haut à droite.
	 */
	private static int magentaPixels(Path screenshot) throws IOException {
		BufferedImage image = ImageIO.read(screenshot.toFile());
		int count = 0;
		int bottom = image.getHeight() * 2 / 3;
		int right = image.getWidth() * 3 / 4;
		for (int y = image.getHeight() / 6; y < bottom; y++) {
			for (int x = 0; x < right; x++) {
				int rgb = image.getRGB(x, y);
				int r = (rgb >> 16) & 0xFF;
				int g = (rgb >> 8) & 0xFF;
				int b = rgb & 0xFF;
				// Rouge et bleu nettement au-dessus du vert : c'est la teinte du contour, pas celle d'un bloc.
				if (r - g > 60 && b - g > 60) {
					count++;
				}
			}
		}
		return count;
	}

	// ------------------------------------------------------------------ scène 1 : portée et vitesse

	private void holdModeRespectsReachAndSpeed() {
		BlockPos first = new BlockPos(3, 100, 5);
		// À portée (4,5 blocs) depuis (3.5, 100, 3.5) : doivent être cassés.
		List<BlockPos> reachable = List.of(
				first, new BlockPos(3, 101, 5), new BlockPos(3, 102, 5), new BlockPos(4, 101, 6),
				new BlockPos(4, 102, 6), new BlockPos(2, 100, 6), new BlockPos(3, 100, 7));
		// Reliés au filon mais hors de portée : doivent rester.
		List<BlockPos> outOfReach = List.of(new BlockPos(3, 100, 8), new BlockPos(3, 100, 9), new BlockPos(3, 100, 10));
		// Minerai de fer isolé : pas dans le filon. Charbon collé au filon : autre type, doit rester.
		BlockPos loneOre = new BlockPos(7, 100, 3);
		BlockPos coal = new BlockPos(2, 101, 5);

		arena();
		for (BlockPos pos : reachable) {
			server.runCommand(setblock(pos, pos.equals(new BlockPos(4, 101, 6)) ? "deepslate_iron_ore" : "iron_ore"));
		}
		for (BlockPos pos : outOfReach) {
			server.runCommand(setblock(pos, "iron_ore"));
		}
		server.runCommand(setblock(loneOre, "iron_ore"));
		server.runCommand(setblock(coal, "coal_ore"));
		equip("iron_pickaxe");

		aim(first);
		ctx.getInput().holdKey(FilonClient.veinKey());
		int expected = reachable.size() + outOfReach.size();
		ctx.waitFor(mc -> FilonClient.previewCount() == expected, 40);

		long start = ctx.computeOnClient(mc -> mc.level.getGameTime());
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 200);
		// Les blocs à portée cassés, il reste ceux hors de portée : la flèche montre le plus proche.
		ctx.waitFor(mc -> {
			BlockPos target = FilonClient.session().waitingFor(mc.player);
			return target != null && outOfReach.contains(target);
		}, 2000);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		long ticks = ctx.computeOnClient(mc -> mc.level.getGameTime()) - start;
		ctx.getInput().releaseKey(options -> options.keyAttack);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);

		Map<BlockPos, Block> blocks = onServer(concat(reachable, outOfReach, List.of(loneOre, coal)));
		List<String> errors = new ArrayList<>();
		for (BlockPos pos : reachable) {
			if (blocks.get(pos) != Blocks.AIR) errors.add(pos + " devrait être cassé (serveur : " + blocks.get(pos) + ")");
		}
		for (BlockPos pos : outOfReach) {
			if (blocks.get(pos) != Blocks.IRON_ORE) errors.add(pos + " (hors de portée) ne devrait pas être cassé");
		}
		if (blocks.get(loneOre) != Blocks.IRON_ORE) errors.add("le minerai isolé a été cassé");
		if (blocks.get(coal) != Blocks.COAL_ORE) errors.add("le charbon voisin a été cassé");
		check(errors.isEmpty(), "portée : " + String.join(" ; ", errors));
		// Pioche en fer : ~15 ticks par minerai + 5 de pause entre deux blocs, donc pas de minage instantané.
		check(ticks >= reachable.size() * 15L, "filon trop rapide (" + ticks + " ticks) : le temps de cassage n'est pas respecté");
		FilonClient.LOGGER.info("[test] OK scène 1 : {} blocs cassés côté serveur en {} ticks, 3 hors de portée laissés, charbon et minerai isolé intacts",
				reachable.size(), ticks);
	}

	// ------------------------------------------------------------------ scène 2 : commandes, bascule, liste

	private void commandsToggleAndBlockList() throws IOException {
		command("filon mode toggle");
		command("filon list deny");
		arena();
		column("coal_ore");
		equip("iron_pickaxe");
		aim(MIDDLE);
		command("filon add");
		command("filon add #minecraft:dirt");
		FilonConfig config = ctx.computeOnClient(mc -> FilonClient.config());
		check(config.mode == FilonConfig.Mode.TOGGLE, "/filon mode toggle n'a pas changé le mode");
		check(config.listMode == FilonConfig.ListMode.DENY, "/filon list deny n'a pas changé la liste");
		check(config.blocks.equals(List.of("minecraft:coal_ore", "#minecraft:dirt")),
				"/filon add devait ajouter le bloc visé puis le tag, liste : " + config.blocks);
		String json = Files.readString(FilonClient.store().file());
		check(json.contains("\"mode\": \"toggle\"") && json.contains("minecraft:coal_ore"), "les commandes n'ont pas écrit config/filon.json : " + json);

		// Un appui bref active la bascule : plus besoin de tenir la touche.
		ctx.getInput().pressKey(FilonClient.veinKey());
		ctx.waitTicks(2);
		check(ctx.computeOnClient(mc -> FilonClient.armed()), "un appui devait activer le mode bascule");

		// Charbon : exclu par son identifiant.
		breakBlock(MIDDLE);
		ctx.waitTicks(40);
		check(!ctx.computeOnClient(mc -> FilonClient.session().isActive()), "un filon a démarré sur un bloc exclu");
		Map<BlockPos, Block> coal = onServer(List.of(LOW, MIDDLE, HIGH));
		check(coal.get(MIDDLE) == Blocks.AIR && coal.get(LOW) == Blocks.COAL_ORE && coal.get(HIGH) == Blocks.COAL_ORE,
				"charbon exclu : seul le bloc cassé à la main devait partir, serveur : " + coal);

		// Terre : exclue par le tag #minecraft:dirt (les tags viennent du serveur).
		arena();
		column("dirt");
		breakBlock(MIDDLE);
		ctx.waitTicks(40);
		Map<BlockPos, Block> dirt = onServer(List.of(LOW, MIDDLE, HIGH));
		check(dirt.get(MIDDLE) == Blocks.AIR && dirt.get(LOW) == Blocks.DIRT && dirt.get(HIGH) == Blocks.DIRT,
				"terre exclue par tag : seul le bloc cassé à la main devait partir, serveur : " + dirt);

		// Cuivre : pas dans la liste, et la bascule suffit (aucune touche tenue pendant le filon).
		arena();
		column("copper_ore");
		breakBlock(MIDDLE);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 20);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		ctx.waitTicks(20);
		Map<BlockPos, Block> copper = onServer(List.of(LOW, MIDDLE, HIGH));
		check(copper.values().stream().allMatch(block -> block == Blocks.AIR), "mode bascule : le cuivre devait être miné, serveur : " + copper);

		// Un second appui coupe la bascule.
		ctx.getInput().pressKey(FilonClient.veinKey());
		ctx.waitTicks(2);
		check(!ctx.computeOnClient(mc -> FilonClient.armed()), "un second appui devait couper le mode bascule");
		arena();
		column("copper_ore");
		breakBlock(MIDDLE);
		ctx.waitTicks(40);
		Map<BlockPos, Block> off = onServer(List.of(LOW, HIGH));
		check(off.values().stream().allMatch(block -> block == Blocks.COPPER_ORE), "bascule coupée : rien d'autre ne devait être miné, serveur : " + off);

		command("filon list off");
		command("filon clear");
		command("filon mode hold");
		FilonClient.LOGGER.info("[test] OK scène 2 : commandes écrites dans le fichier, charbon (identifiant) et terre (tag) exclus, cuivre miné en mode bascule");
	}

	// ------------------------------------------------------------------ scène 3 : outil adapté

	private void correctToolRequired() {
		// Après le bloc du milieu, il reste en haut deux blocs qui se touchent et en bas un bloc seul.
		BlockPos beside = HIGH.east();
		arena();
		column("sandstone");
		server.runCommand(setblock(beside, "sandstone"));
		server.runCommand("clear @a");
		ctx.waitTicks(10);
		ctx.getInput().holdKey(FilonClient.veinKey());

		// À la main, le grès ne donne rien : pas de filon.
		breakBlock(MIDDLE);
		ctx.waitTicks(30);
		check(!ctx.computeOnClient(mc -> FilonClient.session().isActive()), "un filon a démarré sans l'outil adapté");
		Map<BlockPos, Block> kept = onServer(List.of(LOW, HIGH, beside));
		check(kept.values().stream().allMatch(block -> block == Blocks.SANDSTONE), "outil adapté requis : le reste du grès devait rester, serveur : " + kept);

		// Réglage coupé : le filon part, toujours à la vitesse de la main.
		command("filon tool off");
		long start = ctx.computeOnClient(mc -> mc.level.getGameTime());
		breakBlock(HIGH);
		ctx.waitFor(mc -> FilonClient.session().isActive(), 20);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		long ticks = ctx.computeOnClient(mc -> mc.level.getGameTime()) - start;
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		Map<BlockPos, Block> after = onServer(List.of(LOW, HIGH, beside));
		check(after.get(HIGH) == Blocks.AIR && after.get(beside) == Blocks.AIR, "/filon tool off : le bloc voisin devait être miné, serveur : " + after);
		check(after.get(LOW) == Blocks.SANDSTONE, "le bloc du bas ne touche pas le filon : il devait rester, serveur : " + after);
		// Grès à la main : 80 ticks par bloc.
		check(ticks >= 150, "grès miné trop vite à la main (" + ticks + " ticks pour 2 blocs)");
		command("filon tool on");
		FilonClient.LOGGER.info("[test] OK scène 3 : pas de filon sans l'outil adapté, filon à la main en {} ticks une fois le réglage coupé", ticks);
	}

	// ------------------------------------------------------------------ scène 4 : fichier modifié à la main

	private void hotReloadOfTheConfigFile() throws IOException {
		List<BlockPos> ores = List.of(LOW, MIDDLE, HIGH, HIGH.above());
		arena();
		for (BlockPos pos : ores) {
			server.runCommand(setblock(pos, "iron_ore"));
		}
		equip("iron_pickaxe");

		// Comme un joueur qui édite le fichier pendant la partie, avec l'ancien nom français du réglage.
		Path file = FilonClient.store().file();
		Files.writeString(file, "{\n  \"maxBlocs\": 2\n}\n");
		Files.setLastModifiedTime(file, FileTime.fromMillis(System.currentTimeMillis() + 5000));
		ctx.waitFor(mc -> FilonClient.config().maxBlocks == 2, 100);

		aim(MIDDLE);
		ctx.getInput().holdKey(FilonClient.veinKey());
		ctx.waitFor(mc -> FilonClient.previewCount() == 2, 40);
		breakBlock(MIDDLE);
		ctx.waitFor(mc -> !FilonClient.session().isActive(), 2000);
		ctx.getInput().releaseKey(FilonClient.veinKey());
		ctx.waitTicks(20);
		long broken = onServer(ores).values().stream().filter(block -> block == Blocks.AIR).count();
		check(broken == 2, "maxBlocks = 2 rechargé à chaud : 2 blocs devaient être cassés, pas " + broken);
		FilonClient.LOGGER.info("[test] OK scène 4 : fichier modifié à la main rechargé en jeu, filon limité à 2 blocs");
	}

	// ------------------------------------------------------------------ outils

	/** Connexion au serveur de test (l'API change d'une version de Fabric à l'autre, voir TestCompat). */
	interface Connection extends AutoCloseable {
		@Override
		void close();
	}

	/** Sol de pierre, rien au-dessus ni par terre, joueur au centre qui regarde vers le sud. */
	private void arena() {
		server.runCommand("fill -3 99 -3 9 99 12 stone");
		server.runCommand("fill -3 100 -3 9 106 12 air");
		server.runCommand("kill @e[type=item]");
		server.runCommand("tp @a 3.5 100 3.5 0 0");
		ctx.waitTicks(10);
	}

	private void column(String block) {
		for (BlockPos pos : List.of(LOW, MIDDLE, HIGH)) {
			server.runCommand(setblock(pos, block));
		}
		ctx.waitTicks(10);
	}

	private void equip(String item) {
		server.runCommand("clear @a");
		server.runCommand("give @a " + item);
		ctx.waitTicks(30);
	}

	private void aim(BlockPos pos) {
		ctx.getInput().lookAt(pos);
		ctx.waitTicks(2);
		BlockPos aimed = ctx.computeOnClient(mc -> mc.hitResult instanceof BlockHitResult hit ? hit.getBlockPos() : null);
		check(pos.equals(aimed), "le joueur devrait viser " + pos + " mais vise " + aimed);
	}

	/** Casse un bloc comme un joueur : on le vise et on tient le clic gauche jusqu'à ce qu'il cède. */
	private void breakBlock(BlockPos pos) {
		aim(pos);
		ctx.getInput().holdKey(options -> options.keyAttack);
		ctx.waitFor(mc -> mc.level.getBlockState(pos).isAir(), 600);
		ctx.getInput().releaseKey(options -> options.keyAttack);
	}

	/** Commande tapée par le joueur. « /filon » est une commande client : elle ne part pas au serveur. */
	private void command(String text) {
		ctx.runOnClient(mc -> mc.player.connection.sendCommand(text));
		ctx.waitTicks(2);
	}

	private int frameNumber;

	/** Capture pour le README : sans le tchat des scènes précédentes ni les notifications. */
	private void galleryShot(String name) {
		ctx.runOnClient(mc -> {
			TestCompat.clearChat(mc);
			TestCompat.clearToasts(mc);
		});
		ctx.waitTicks(2);
		screenshot(name);
	}

	private void frame() {
		ctx.waitTicks(2);
		ctx.runOnClient(TestCompat::clearToasts);
		screenshot(String.format("demo-frame-%04d", frameNumber++));
	}

	private void screenshot(String name) {
		ctx.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
	}

	private Map<BlockPos, Block> onServer(List<BlockPos> positions) {
		return server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			Map<BlockPos, Block> result = new LinkedHashMap<>();
			for (BlockPos pos : positions) {
				result.put(pos, level.getBlockState(pos).getBlock());
			}
			return result;
		});
	}

	@SafeVarargs
	private static List<BlockPos> concat(List<BlockPos>... lists) {
		List<BlockPos> all = new ArrayList<>();
		for (List<BlockPos> list : lists) {
			all.addAll(list);
		}
		return all;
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
