package fr.piwi.filon.screen;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/**
 * L'écran de réglages, construit avec la bibliothèque installée : YetAnotherConfigLib, sinon Cloth
 * Config (celle de Lunar et de beaucoup de modpacks). Les deux sont facultatives : les classes qui s'en
 * servent ne sont chargées que si la bibliothèque est là, et sans elles tout passe par /filon.
 */
public final class SettingsScreens {
	public static final String YACL = "yet_another_config_lib_v3";
	public static final String CLOTH = "cloth-config";

	private SettingsScreens() {
	}

	/** Une bibliothèque d'écran de réglages est-elle installée ? */
	public static boolean available() {
		return FabricLoader.getInstance().isModLoaded(YACL) || FabricLoader.getInstance().isModLoaded(CLOTH);
	}

	/** L'écran de réglages, ou null si aucune bibliothèque n'est installée. */
	public static Screen create(Screen parent) {
		if (FabricLoader.getInstance().isModLoaded(YACL)) {
			return FilonConfigScreen.create(parent);
		}
		if (FabricLoader.getInstance().isModLoaded(CLOTH)) {
			return FilonClothScreen.create(parent);
		}
		return null;
	}
}
