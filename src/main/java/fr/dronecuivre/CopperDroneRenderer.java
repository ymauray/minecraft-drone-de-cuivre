package fr.dronecuivre;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Le rendu du drone : son modèle, sa texture de cuivre et une petite ombre. */
public class CopperDroneRenderer extends MobRenderer<CopperDrone, LivingEntityRenderState, CopperDroneModel> {
	private static final Identifier TEXTURE = DroneCuivre.id("textures/entity/copper_drone.png");

	public CopperDroneRenderer(EntityRendererProvider.Context context) {
		super(context, new CopperDroneModel(context.bakeLayer(CopperDroneModel.LAYER)), 0.3F);
	}

	@Override
	public LivingEntityRenderState createRenderState() {
		return new LivingEntityRenderState();
	}

	@Override
	public Identifier getTextureLocation(LivingEntityRenderState state) {
		return TEXTURE;
	}
}
