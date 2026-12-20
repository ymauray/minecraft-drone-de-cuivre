package fr.dronecuivre;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * La télécommande du drone.
 *
 * <ul>
 *   <li>Clic droit sur un drone : la télécommande lui est liée (elle brille). Re-clic : tournée immédiate.</li>
 *   <li>Clic droit sur un coffre : il entre dans la tournée (ou en sort). Sur un coffre de cuivre : il devient
 *       un dépôt (ou cesse de l'être).</li>
 *   <li>Clic droit sur un panneau : il affiche le temps avant la prochaine tournée (ou cesse de l'afficher).</li>
 *   <li>Clic droit dans le vide : le résumé de la tournée.</li>
 * </ul>
 * Tant qu'on la tient, des particules marquent les coffres de la tournée (vert) et les dépôts (orange).
 */
public class RemoteItem extends Item {
	public RemoteItem(Properties properties) {
		super(properties);
	}

	/** Elle brille une fois liée à un drone. */
	@Override
	public boolean isFoil(ItemStack stack) {
		return stack.has(DroneCuivre.LINKED_DRONE);
	}

	/** Le joueur tient-il, dans une main ou l'autre, une télécommande liée à ce drone ? */
	static boolean isHoldingRemoteFor(Player player, CopperDrone drone) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.is(DroneCuivre.REMOTE) && drone.getUUID().equals(stack.get(DroneCuivre.LINKED_DRONE))) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Clic droit sur un coffre ou un panneau, appelé avant que le bloc ne réagisse (sinon on ouvrirait
	 * l'inventaire ou l'écran d'écriture). Renvoie {@code PASS} pour tout ce qui n'est pas une télécommande
	 * sur l'un de ces blocs. Le mode aventure ne permet pas d'écrire sur un panneau.
	 */
	static InteractionResult useOnBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(DroneCuivre.REMOTE) || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		BlockPos clicked = hit.getBlockPos();
		BlockState state = level.getBlockState(clicked);
		SignBlockEntity sign = level.getBlockEntity(clicked) instanceof SignBlockEntity found && player.mayBuild() ? found : null;
		if (sign == null && !(state.getBlock() instanceof ChestBlock)) {
			return InteractionResult.PASS;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}
		CopperDrone drone = linkedDrone(serverLevel, player, stack);
		if (drone == null) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = CopperDrone.chestKey(state, clicked);
		Component message;
		if (sign != null) {
			boolean added = drone.getSigns().toggle(sign, sign.getSlotPlayerIsFacing(player));
			message = Component.translatable(added ? "message.dronecuivre.sign_added" : "message.dronecuivre.sign_removed");
		} else if (state.is(BlockTags.COPPER_CHESTS)) {
			boolean added = drone.toggleDepot(pos);
			message = Component.translatable(added ? "message.dronecuivre.depot_added" : "message.dronecuivre.depot_removed", drone.getDepots().size());
		} else {
			boolean added = drone.toggleSource(pos);
			message = Component.translatable(added ? "message.dronecuivre.source_added" : "message.dronecuivre.source_removed", drone.getSources().size());
		}
		player.sendOverlayMessage(message);
		level.playSound(null, clicked, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
		return InteractionResult.SUCCESS;
	}

	/** Clic droit dans le vide : où en est la tournée. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel) {
			CopperDrone drone = linkedDrone(serverLevel, player, player.getItemInHand(hand));
			if (drone != null) {
				int seconds = (drone.getTour().getCooldown() + 19) / 20;
				player.sendOverlayMessage(Component.translatable("message.dronecuivre.summary",
						drone.getSources().size(), drone.getDepots().size(), seconds / 60, String.format("%02d", seconds % 60)));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Le drone lié, s'il est chargé dans ce monde ; sinon un message au joueur et {@code null}. */
	private static @Nullable CopperDrone linkedDrone(ServerLevel level, Player player, ItemStack stack) {
		UUID id = stack.get(DroneCuivre.LINKED_DRONE);
		if (id == null) {
			player.sendOverlayMessage(Component.translatable("message.dronecuivre.not_linked"));
			return null;
		}
		Entity entity = level.getEntity(id);
		if (entity instanceof CopperDrone drone && drone.isAlive()) {
			return drone;
		}
		player.sendOverlayMessage(Component.translatable("message.dronecuivre.drone_missing"));
		return null;
	}
}
