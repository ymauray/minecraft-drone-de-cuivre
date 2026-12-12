package fr.dronecuivre;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Le déroulement d'une tournée, côté serveur.
 *
 * <p>Toutes les {@link #TOUR_INTERVAL} ticks (2 minutes), le drone visite chacun de ses coffres à vider,
 * dans l'ordre, et en charge tout le contenu. Quand la soute est pleine, il va la décharger dans ses
 * dépôts puis revient finir le coffre. À la fin, il décharge tout et attend au-dessus du premier dépôt.
 * Si les dépôts sont pleins, il garde le reste dans sa soute et réessaiera à la tournée suivante.
 */
public final class DroneTour {
	/** Deux minutes de jeu entre deux tournées. */
	public static final int TOUR_INTERVAL = 2 * 60 * 20;
	/** Première tournée peu après la pose ou le chargement. */
	private static final int FIRST_DELAY = 10 * 20;
	/** Durée d'une visite : le couvercle s'ouvre, les objets passent au milieu, le couvercle se ferme. */
	private static final int TRANSFER_AT = 15;
	private static final int VISIT_TICKS = 30;
	/** Distance (centre du drone, dessus du coffre) à partir de laquelle il est arrivé. */
	private static final double ARRIVAL_DISTANCE = 1.6;

	private enum Step { IDLE, TO_SOURCE, TO_DEPOT }

	private final CopperDrone drone;
	private final DroneFlight flight;

	private Step step = Step.IDLE;
	private int cooldown = FIRST_DELAY;
	/**
	 * Rang, dans la liste, du premier coffre de la tournée. Une tournée interrompue (dépôts pleins)
	 * reprendra au coffre suivant celui où elle s'est arrêtée : un coffre toujours plein en tête de liste
	 * n'empêche pas de vider les autres.
	 */
	private int startIndex;
	/** Nombre de coffres déjà vidés pendant cette tournée ; le coffre en cours est le suivant. */
	private int sourceIndex;
	/** Rang du dépôt essayé en ce moment. */
	private int depotIndex;
	/** Ticks écoulés depuis l'ouverture du coffre ; 0 quand aucun n'est ouvert. */
	private int visitTicks;
	private @Nullable Container openContainer;

	DroneTour(CopperDrone drone) {
		this.drone = drone;
		this.flight = new DroneFlight(drone);
	}

	/** En tournée (en vol vers un coffre, ou en train d'en vider un) ? */
	public boolean isRunning() {
		return step != Step.IDLE || visitTicks > 0;
	}

	public int getCooldown() {
		return step == Step.IDLE ? cooldown : 0;
	}

	void setCooldown(int ticks) {
		this.cooldown = Math.max(ticks, FIRST_DELAY);
	}

	/** Lance la tournée sans attendre ; {@code false} s'il manque des coffres à vider ou un dépôt. */
	public boolean startNow() {
		if (drone.getSources().isEmpty() || drone.getDepots().isEmpty()) {
			return false;
		}
		if (step == Step.IDLE) {
			cooldown = 0;
		}
		return true;
	}

	void tick(ServerLevel level) {
		if (visitTicks > 0) {
			tickVisit(level);
			return;
		}
		switch (step) {
			case IDLE -> tickIdle(level);
			case TO_SOURCE -> tickTravel(level, drone.getSources(), currentSource());
			case TO_DEPOT -> tickTravel(level, drone.getDepots(), depotIndex);
		}
	}

	/** Attente au-dessus du point d'attache, puis départ quand le délai est écoulé. */
	private void tickIdle(ServerLevel level) {
		BlockPos home = drone.getHome();
		Vec3 hover = hoverPoint(home);
		if (drone.position().distanceTo(hover) > ARRIVAL_DISTANCE) {
			flight.flyTo(level, hover);
		} else {
			flight.stop();
		}
		if (--cooldown > 0) {
			return;
		}
		cooldown = TOUR_INTERVAL;
		if (drone.getSources().isEmpty() || drone.getDepots().isEmpty()) {
			return;
		}
		sourceIndex = 0;
		depotIndex = 0;
		nextLeg();
	}

	/** Vol vers le coffre visé ; arrivé, il l'ouvre. Un coffre disparu est retiré de la tournée. */
	private void tickTravel(ServerLevel level, List<BlockPos> list, int index) {
		if (index >= list.size()) {
			nextLeg();
			return;
		}
		BlockPos target = list.get(index);
		if (!level.isLoaded(target)) {
			flight.flyTo(level, hoverPoint(target)); // le coffre se chargera quand le drone approchera
			return;
		}
		Container container = containerAt(level, target);
		if (container == null) {
			drone.forget(target);
			nextLeg();
			return;
		}
		Vec3 hover = hoverPoint(target);
		if (drone.position().distanceTo(hover) > ARRIVAL_DISTANCE) {
			flight.flyTo(level, hover);
			return;
		}
		flight.stop();
		container.startOpen(drone);
		openContainer = container;
		drone.setOpenedChestPos(target);
		visitTicks = 1;
	}

	/** Pendant la visite : transfert à mi-parcours, puis fermeture et étape suivante. */
	private void tickVisit(ServerLevel level) {
		visitTicks++;
		if (openContainer == null) {
			visitTicks = 0;
			return;
		}
		if (visitTicks == TRANSFER_AT) {
			if (step == Step.TO_SOURCE) {
				load(level, openContainer);
			} else {
				unload(level, openContainer);
			}
		}
		if (visitTicks >= VISIT_TICKS) {
			closeChest(level);
			afterVisit(level);
		}
	}

	/** Prend tout ce qui rentre dans la soute. */
	private void load(ServerLevel level, Container container) {
		SimpleContainer cargo = drone.getCargo();
		boolean moved = false;
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			ItemStack rest = cargo.addItem(stack.copy());
			if (rest.getCount() != stack.getCount()) {
				moved = true;
				container.setItem(i, rest);
			}
		}
		if (moved) {
			container.setChanged();
			drone.playSound(SoundEvents.BUNDLE_INSERT, 1.0F, 1.0F);
		}
	}

	/** Range toute la soute dans le dépôt : d'abord sur les piles identiques, puis dans les cases vides. */
	private void unload(ServerLevel level, Container container) {
		SimpleContainer cargo = drone.getCargo();
		boolean moved = false;
		for (int i = 0; i < cargo.getContainerSize(); i++) {
			ItemStack stack = cargo.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			ItemStack rest = insert(container, stack);
			if (rest.getCount() != stack.getCount()) {
				moved = true;
			}
			cargo.setItem(i, rest);
		}
		if (moved) {
			container.setChanged();
			drone.playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 1.0F, 1.0F);
		}
	}

	/** Le rang dans la liste du coffre à vider en cours, en partant de {@link #startIndex}. */
	private int currentSource() {
		int size = drone.getSources().size();
		return size == 0 ? 0 : (startIndex + sourceIndex) % size;
	}

	/** Décide où aller après avoir vidé un coffre ou rempli un dépôt. */
	private void afterVisit(ServerLevel level) {
		boolean cargoEmpty = drone.getCargo().isEmpty();
		if (step == Step.TO_SOURCE) {
			if (sourceIndex >= drone.getSources().size()) {
				nextLeg();
				return;
			}
			Container container = containerAt(level, drone.getSources().get(currentSource()));
			if (container != null && !container.isEmpty() && isCargoFull()) {
				step = Step.TO_DEPOT; // soute pleine : décharger, puis revenir finir ce coffre
				depotIndex = 0;
				return;
			}
			sourceIndex++;
			nextLeg();
			return;
		}
		// Dans un dépôt.
		if (cargoEmpty) {
			depotIndex = 0;
			nextLeg();
			return;
		}
		depotIndex++;
		if (depotIndex >= drone.getDepots().size()) {
			// Tous les dépôts sont pleins : on garde le reste, on abandonne la tournée,
			// et la prochaine commencera au coffre suivant celui-ci.
			level.sendParticles(ParticleTypes.ANGRY_VILLAGER, drone.getX(), drone.getY() + 0.5, drone.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
			abandon();
		}
	}

	/** L'étape suivante : le prochain coffre à vider, sinon le déchargement, sinon la fin. */
	private void nextLeg() {
		if (sourceIndex < drone.getSources().size() && !(isCargoFull() && step != Step.TO_DEPOT)) {
			step = Step.TO_SOURCE;
		} else if (!drone.getCargo().isEmpty() && !drone.getDepots().isEmpty()) {
			if (step != Step.TO_DEPOT) {
				depotIndex = 0;
			}
			if (depotIndex < drone.getDepots().size()) {
				step = Step.TO_DEPOT;
			} else {
				abandon();
			}
		} else {
			finish();
		}
	}

	/** Tournée interrompue : la suivante commencera au coffre d'après celui en cours. */
	private void abandon() {
		int size = drone.getSources().size();
		startIndex = size == 0 ? 0 : (startIndex + sourceIndex + 1) % size;
		finish();
	}

	/** Le rang du premier coffre de la prochaine tournée, pour la sauvegarde. */
	public int getStartIndex() {
		return startIndex;
	}

	void setStartIndex(int index) {
		this.startIndex = Math.max(0, index);
	}

	private void finish() {
		step = Step.IDLE;
		cooldown = TOUR_INTERVAL;
		sourceIndex = 0;
		depotIndex = 0;
	}

	/** Plus aucune case libre dans la soute. */
	private boolean isCargoFull() {
		SimpleContainer cargo = drone.getCargo();
		for (int i = 0; i < cargo.getContainerSize(); i++) {
			if (cargo.getItem(i).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/** Referme le coffre ouvert, s'il y en a un (aussi quand le drone est repris pendant une visite). */
	void closeChest(ServerLevel level) {
		if (openContainer != null) {
			if (openContainer.getEntitiesWithContainerOpen().contains(drone)) {
				openContainer.stopOpen(drone);
			}
			openContainer = null;
		}
		drone.setOpenedChestPos(null);
		visitTicks = 0;
	}

	/** Le point où le drone se tient pour ouvrir un coffre : juste au-dessus, centré. */
	static Vec3 hoverPoint(BlockPos chest) {
		return new Vec3(chest.getX() + 0.5, chest.getY() + 1.1, chest.getZ() + 0.5);
	}

	/** L'inventaire du coffre en {@code pos} (les deux moitiés pour un grand coffre), ou {@code null}. */
	static @Nullable Container containerAt(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof ChestBlock chest ? ChestBlock.getContainer(chest, state, level, pos, true) : null;
	}

	/** Range la pile dans le coffre ; renvoie le reste. */
	private static ItemStack insert(Container container, ItemStack stack) {
		ItemStack rest = stack.copy();
		for (int i = 0; i < container.getContainerSize() && !rest.isEmpty(); i++) {
			ItemStack s = container.getItem(i);
			if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, rest)) {
				int moved = Math.min(rest.getCount(), s.getMaxStackSize() - s.getCount());
				if (moved > 0) {
					s.grow(moved);
					rest.shrink(moved);
				}
			}
		}
		for (int i = 0; i < container.getContainerSize() && !rest.isEmpty(); i++) {
			if (container.getItem(i).isEmpty()) {
				container.setItem(i, rest);
				rest = ItemStack.EMPTY;
			}
		}
		return rest;
	}
}
