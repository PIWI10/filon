package fr.piwi.filon.screen;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Le bouton « Configurer » de Mod Menu : l'écran de réglages si YACL ou Cloth Config est là, rien sinon. */
public final class FilonModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		if (SettingsScreens.available()) {
			return SettingsScreens::create;
		}
		return ModMenuApi.super.getModConfigScreenFactory();
	}
}
