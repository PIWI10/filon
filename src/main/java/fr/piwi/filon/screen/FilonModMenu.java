package fr.piwi.filon.screen;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/** Le bouton « Configurer » de Mod Menu : l'écran de réglages si YACL est là, rien sinon. */
public final class FilonModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		if (FabricLoader.getInstance().isModLoaded(FilonConfigScreen.YACL_ID)) {
			return FilonConfigScreen::create;
		}
		return ModMenuApi.super.getModConfigScreenFactory();
	}
}
