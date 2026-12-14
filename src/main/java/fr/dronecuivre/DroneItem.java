package fr.dronecuivre;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Le drone en objet : un clic droit sur un bloc le pose juste devant la face visée. */
public class DroneItem extends Item {
	public DroneItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		CopperDrone drone = DroneCuivre.COPPER_DRONE.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
		if (drone == null) {
			return InteractionResult.FAIL;
		}
		float yaw = context.getPlayer() != null ? context.getPlayer().getYRot() : 0.0F;
		drone.snapTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, yaw, 0.0F);
		drone.setHome(pos);
		level.addFreshEntity(drone);
		SoundEvents.COPPER.placeSound().ifPresent(sound -> drone.playSound(sound, 1.0F, 1.2F));
		context.getItemInHand().consume(1, context.getPlayer());
		return InteractionResult.SUCCESS;
	}
}
