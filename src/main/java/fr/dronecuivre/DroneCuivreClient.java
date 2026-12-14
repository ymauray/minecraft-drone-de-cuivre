package fr.dronecuivre;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Point d'entrée côté client : le modèle du drone et son rendu. */
public class DroneCuivreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(CopperDroneModel.LAYER, CopperDroneModel::createBodyLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, DroneCuivre.COPPER_DRONE, CopperDroneRenderer::new);
	}
}
