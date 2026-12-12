package fr.dronecuivre;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * Le modèle du drone, vu en seizièmes de bloc (l'axe y descend, 24 = le sol) : un boîtier de cuivre
 * avec un œil à l'avant et une soute en dessous, deux bras en croix et une hélice au bout de chaque bras.
 * Les hélices tournent (deux dans un sens, deux dans l'autre) et le drone flotte doucement.
 */
public class CopperDroneModel extends EntityModel<LivingEntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(DroneCuivre.id("copper_drone"), "main");

	/** Distance du centre au bout d'un bras, le long de la diagonale. */
	private static final float ARM_END = 5.3F;
	private static final String[] ROTORS = {"rotor_front_left", "rotor_front_right", "rotor_back_left", "rotor_back_right"};

	private final ModelPart frame;
	private final ModelPart[] rotors = new ModelPart[ROTORS.length];

	public CopperDroneModel(ModelPart root) {
		super(root);
		this.frame = root.getChild("frame");
		for (int i = 0; i < ROTORS.length; i++) {
			rotors[i] = frame.getChild(ROTORS[i]);
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition frame = mesh.getRoot().addOrReplaceChild("frame", CubeListBuilder.create(), PartPose.offset(0.0F, 19.0F, 0.0F));
		frame.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 3.0F, 6.0F)
				.texOffs(0, 9).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 2.0F, 4.0F)
				.texOffs(24, 0).addBox(-1.0F, 0.0F, -4.0F, 2.0F, 1.0F, 1.0F), PartPose.ZERO);
		frame.addOrReplaceChild("arm_a", CubeListBuilder.create().texOffs(0, 16).addBox(-8.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F),
				PartPose.rotation(0.0F, Mth.PI / 4.0F, 0.0F));
		frame.addOrReplaceChild("arm_b", CubeListBuilder.create().texOffs(0, 18).addBox(-8.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F),
				PartPose.rotation(0.0F, -Mth.PI / 4.0F, 0.0F));
		float[][] ends = {{ARM_END, -ARM_END}, {-ARM_END, -ARM_END}, {ARM_END, ARM_END}, {-ARM_END, ARM_END}};
		for (int i = 0; i < ROTORS.length; i++) {
			frame.addOrReplaceChild(ROTORS[i], CubeListBuilder.create()
					.texOffs(32, 0).addBox(-0.5F, -1.5F, -0.5F, 1.0F, 1.0F, 1.0F)
					.texOffs(32, 4).addBox(-3.5F, -1.6F, -0.5F, 7.0F, 0.0F, 1.0F)
					.texOffs(32, 6).addBox(-0.5F, -1.6F, -3.5F, 1.0F, 0.0F, 7.0F),
					PartPose.offset(ends[i][0], 0.0F, ends[i][1]));
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		frame.y = 19.0F + Mth.sin(state.ageInTicks * 0.1F) * 0.6F;
		for (int i = 0; i < rotors.length; i++) {
			float direction = (i == 0 || i == 3) ? 1.0F : -1.0F;
			rotors[i].yRot = direction * state.ageInTicks * 1.3F;
		}
	}
}
