package fr.dronecuivre;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Le drone de cuivre : il vole de coffre en coffre, vide ceux de sa tournée et range tout
 * dans ses coffres de cuivre (les dépôts), où les golems de cuivre peuvent ensuite trier.
 *
 * <p>Cette classe porte la créature : sa soute de 27 cases, sa tournée (coffres à vider et dépôts),
 * le clic droit, les dégâts et la sauvegarde. Le déroulement de la tournée est dans {@link DroneTour},
 * le vol dans {@link DroneFlight}, les panneaux dans {@link DroneSigns}, l'affichage dans {@code CopperDroneRenderer}.
 */
public class CopperDrone extends PathfinderMob implements ContainerUser {
	/** La soute a la taille d'un coffre simple. */
	public static final int CARGO_SLOTS = 27;

	/** {@link #departure} quand il est en tournée. */
	public static final long ON_TOUR = -1L;
	/** {@link #departure} quand il lui manque des coffres à vider ou un dépôt. */
	public static final long NO_ROUTE = -2L;

	/**
	 * L'heure de jeu du prochain départ (ou {@link #ON_TOUR}, {@link #NO_ROUTE}), partagée avec le client
	 * pour l'infobulle de Jade. Elle ne change qu'au début et à la fin d'une tournée, donc rarement envoyée.
	 */
	private static final EntityDataAccessor<Long> DATA_DEPARTURE = SynchedEntityData.defineId(CopperDrone.class, EntityDataSerializers.LONG);

	private final SimpleContainer cargo = new SimpleContainer(CARGO_SLOTS);
	/** Les coffres à vider, dans l'ordre de la tournée. */
	private final List<BlockPos> sources = new ArrayList<>();
	/** Les coffres de cuivre où tout est déposé, remplis dans l'ordre. */
	private final List<BlockPos> depots = new ArrayList<>();
	/** Là où il attend entre deux tournées s'il n'a pas encore de dépôt : là où on l'a posé. */
	private @Nullable BlockPos home;
	/** Le coffre ouvert en ce moment, pour l'animation du couvercle. */
	private @Nullable BlockPos openedChestPos;

	private final DroneTour tour = new DroneTour(this);
	private final DroneSigns signs = new DroneSigns(this);

	/** Appelé par le jeu pour toute création : objet posé, commande, chargement d'une sauvegarde. */
	public CopperDrone(EntityType<? extends PathfinderMob> type, Level level) {
		super(type, level);
		this.moveControl = new FlyingMoveControl<>(this, 20, true);
		this.setNoGravity(true);
		this.setPersistenceRequired();
	}

	/** Peu de vie (il ne craint de toute façon que les joueurs), vol rapide, chemins jusqu'à 64 blocs. */
	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 10.0)
				.add(Attributes.FLYING_SPEED, 0.15F)
				.add(Attributes.MOVEMENT_SPEED, 0.15F)
				.add(Attributes.FOLLOW_RANGE, 64.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_DEPARTURE, NO_ROUTE);
	}

	/** L'heure de jeu du prochain départ, ou {@link #ON_TOUR}, ou {@link #NO_ROUTE} ; lisible côté client. */
	public long getDeparture() {
		return entityData.get(DATA_DEPARTURE);
	}

	/** Navigation aérienne, comme l'allay : pas de portes, pas de chute. */
	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		navigation.setRequiredPathLength(64.0F);
		return navigation;
	}

	@Override
	public void travel(Vec3 input) {
		travelFlying(input, getSpeed());
	}

	/** Le cerveau du drone : la tournée, à chaque tick côté serveur. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		tour.tick(level);
		long departure = tour.isRunning() ? ON_TOUR
				: sources.isEmpty() || depots.isEmpty() ? NO_ROUTE
				: level.getGameTime() + tour.getCooldown();
		if (departure != getDeparture()) {
			entityData.set(DATA_DEPARTURE, departure);
		}
		if (tickCount % 20 == 0) {
			showRouteToRemoteHolders(level);
			signs.update(level);
		}
	}

	// ---------------------------------------------------------------- tournée

	public SimpleContainer getCargo() {
		return cargo;
	}

	/** Les coffres à vider (vue non modifiable). */
	public List<BlockPos> getSources() {
		return Collections.unmodifiableList(sources);
	}

	/** Les dépôts (vue non modifiable). */
	public List<BlockPos> getDepots() {
		return Collections.unmodifiableList(depots);
	}

	/** Le point d'attente : au-dessus du premier dépôt, sinon là où on l'a posé. */
	public BlockPos getHome() {
		if (!depots.isEmpty()) {
			return depots.getFirst();
		}
		return home != null ? home : blockPosition();
	}

	public void setHome(BlockPos pos) {
		this.home = pos.immutable();
	}

	public DroneTour getTour() {
		return tour;
	}

	/** Les panneaux où il affiche le temps avant sa prochaine tournée. */
	public DroneSigns getSigns() {
		return signs;
	}

	/** Ajoute ou retire un coffre à vider ; renvoie {@code true} s'il a été ajouté. */
	public boolean toggleSource(BlockPos pos) {
		return toggle(sources, pos);
	}

	/** Ajoute ou retire un dépôt ; renvoie {@code true} s'il a été ajouté. */
	public boolean toggleDepot(BlockPos pos) {
		return toggle(depots, pos);
	}

	/** Oublie un coffre détruit ou remplacé par autre chose. */
	void forget(BlockPos pos) {
		sources.remove(pos);
		depots.remove(pos);
	}

	private static boolean toggle(List<BlockPos> list, BlockPos pos) {
		BlockPos key = pos.immutable();
		if (list.remove(key)) {
			return false;
		}
		list.add(key);
		return true;
	}

	/**
	 * La position qui représente un coffre : pour un grand coffre, la même moitié quelle que soit
	 * celle qu'on a cliquée, pour ne pas l'enregistrer deux fois.
	 */
	public static BlockPos chestKey(BlockState state, BlockPos pos) {
		if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			BlockPos other = ChestBlock.getConnectedBlockPos(pos, state);
			if (other.compareTo(pos) < 0) {
				return other.immutable();
			}
		}
		return pos.immutable();
	}

	/**
	 * Pour les joueurs proches qui tiennent une télécommande liée à ce drone : des étincelles vertes
	 * au-dessus des coffres à vider, orange au-dessus des dépôts. Eux seuls les voient.
	 */
	private void showRouteToRemoteHolders(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(this) > 128 * 128 || !RemoteItem.isHoldingRemoteFor(player, this)) {
				continue;
			}
			for (BlockPos pos : sources) {
				level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, false,
						pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4, 0.25, 0.15, 0.25, 0.0);
			}
			for (BlockPos pos : depots) {
				level.sendParticles(player, ParticleTypes.WAX_ON, true, false,
						pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4, 0.25, 0.15, 0.25, 0.0);
			}
		}
	}

	// ---------------------------------------------------------------- coffres

	/** Retient le coffre ouvert, pour que le couvercle reste levé tant que le drone est là. */
	void setOpenedChestPos(@Nullable BlockPos pos) {
		this.openedChestPos = pos;
	}

	@Override
	public boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos blockPos) {
		if (openedChestPos == null) {
			return false;
		}
		BlockState state = level().getBlockState(openedChestPos);
		return openedChestPos.equals(blockPos)
				|| state.getBlock() instanceof ChestBlock
						&& state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
						&& ChestBlock.getConnectedBlockPos(openedChestPos, state).equals(blockPos);
	}

	@Override
	public double getContainerInteractionRange() {
		return 3.0;
	}

	// ---------------------------------------------------------------- joueurs

	/**
	 * Clic droit. Avec une télécommande : la lier à ce drone, ou, si elle l'est déjà, lancer la tournée
	 * tout de suite. Accroupi et main vide : reprendre le drone (sa soute tombe au sol).
	 */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(DroneCuivre.REMOTE)) {
			if (level() instanceof ServerLevel) {
				if (getUUID().equals(stack.get(DroneCuivre.LINKED_DRONE))) {
					player.sendOverlayMessage(tour.startNow()
							? Component.translatable("message.dronecuivre.tour_started")
							: Component.translatable("message.dronecuivre.tour_impossible"));
				} else {
					stack.set(DroneCuivre.LINKED_DRONE, getUUID());
					playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
					player.sendOverlayMessage(Component.translatable("message.dronecuivre.linked"));
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.isEmpty() && player.isShiftKeyDown()) {
			if (level() instanceof ServerLevel level) {
				dismantle(level, player);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/**
	 * Seul un joueur peut l'abîmer : un coup suffit à le récupérer, comme un wagonnet.
	 * Le reste (monstres, chute, feu, noyade…) ne lui fait rien, sauf {@code /kill}.
	 */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof Player player) {
			dismantle(level, player);
			return true;
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, damage);
		}
		return false;
	}

	/** Le drone redevient un objet (sauf en créatif) et vide sa soute là où il est. */
	private void dismantle(ServerLevel level, Player player) {
		if (isRemoved()) {
			return;
		}
		tour.closeChest(level);
		dropCargo(level);
		if (!player.isCreative()) {
			ItemStack item = new ItemStack(DroneCuivre.DRONE_ITEM);
			if (!player.getInventory().add(item)) {
				spawnAtLocation(level, item);
			}
		}
		SoundEvents.COPPER.breakSound().ifPresent(sound -> playSound(sound, 1.0F, 1.2F));
		discard();
	}

	private void dropCargo(ServerLevel level) {
		for (ItemStack stack : cargo.removeAllItems()) {
			spawnAtLocation(level, stack);
		}
	}

	/** Tué malgré tout ({@code /kill}, vide) : la soute n'est pas perdue. */
	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		dropCargo(level);
	}

	/** Récupéré ou tué (mais pas simplement déchargé) : ses panneaux sont rendus au joueur. */
	@Override
	public void remove(RemovalReason reason) {
		if (reason.shouldDestroy() && level() instanceof ServerLevel level) {
			signs.releaseAll(level);
		}
		super.remove(reason);
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return copperSound(SoundEvents.COPPER.hitSound());
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return copperSound(SoundEvents.COPPER.breakSound());
	}

	// ---------------------------------------------------------------- sauvegarde

	@Override
	public void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		cargo.storeAsItemList(output.list("dronecuivre_cargo", ItemStack.CODEC));
		output.store("dronecuivre_sources", BlockPos.CODEC.listOf(), List.copyOf(sources));
		output.store("dronecuivre_depots", BlockPos.CODEC.listOf(), List.copyOf(depots));
		output.store("dronecuivre_signs", BlockPos.CODEC.listOf(), signs.getPositions());
		if (home != null) {
			output.store("dronecuivre_home", BlockPos.CODEC, home);
		}
		output.putInt("dronecuivre_cooldown", tour.getCooldown());
		output.putInt("dronecuivre_start", tour.getStartIndex());
	}

	@Override
	public void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		cargo.fromItemList(input.listOrEmpty("dronecuivre_cargo", ItemStack.CODEC));
		sources.clear();
		sources.addAll(input.read("dronecuivre_sources", BlockPos.CODEC.listOf()).orElse(List.of()));
		depots.clear();
		depots.addAll(input.read("dronecuivre_depots", BlockPos.CODEC.listOf()).orElse(List.of()));
		signs.setPositions(input.read("dronecuivre_signs", BlockPos.CODEC.listOf()).orElse(List.of()));
		home = input.read("dronecuivre_home", BlockPos.CODEC).orElse(null);
		tour.setCooldown(input.getIntOr("dronecuivre_cooldown", DroneTour.TOUR_INTERVAL));
		tour.setStartIndex(input.getIntOr("dronecuivre_start", 0));
	}

	/** Un son de la famille « bloc de cuivre » ; vide seulement si un pack de données l'a retiré. */
	private static @Nullable SoundEvent copperSound(Optional<Holder<SoundEvent>> sound) {
		return sound.map(Holder::value).orElse(null);
	}
}
