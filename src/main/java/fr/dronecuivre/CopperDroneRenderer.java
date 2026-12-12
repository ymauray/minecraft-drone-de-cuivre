package fr.dronecuivre;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * Le rendu du drone : son modèle, sa texture de cuivre et une petite ombre. Comme les yeux du golem de cuivre,
 * les feux des flancs, l'œil et la diode brillent dans le noir (une seconde texture, dessinée sans ombrage).
 */
public class CopperDroneRenderer extends MobRenderer<CopperDrone, LivingEntityRenderState, CopperDroneModel> {
	private static final Identifier TEXTURE = DroneCuivre.id("textures/entity/copper_drone.png");
	private static final Identifier GLOW_TEXTURE = DroneCuivre.id("textures/entity/copper_drone_glow.png");

	public CopperDroneRenderer(EntityRendererProvider.Context context) {
		super(context, new CopperDroneModel(context.bakeLayer(CopperDroneModel.LAYER)), 0.3F);
		this.addLayer(new LivingEntityEmissiveLayer<>(
				this,
				state -> GLOW_TEXTURE,
				(state, ageInTicks) -> 1.0F,
				new CopperDroneModel(context.bakeLayer(CopperDroneModel.LAYER)),
				RenderTypes::eyes,
				false));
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
