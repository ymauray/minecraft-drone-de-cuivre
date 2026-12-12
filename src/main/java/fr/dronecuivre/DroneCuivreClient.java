package fr.dronecuivre;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Point d'entrée côté client : le modèle du drone et son rendu. */
public class DroneCuivreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(CopperDroneModel.LAYER, CopperDroneModel::createBodyLayer);
		EntityRendererRegistry.register(DroneCuivre.COPPER_DRONE, CopperDroneRenderer::new);
	}
}
