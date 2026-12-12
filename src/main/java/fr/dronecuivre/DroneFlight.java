package fr.dronecuivre;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Le vol du drone vers un point.
 *
 * <ul>
 *   <li>Près du but (moins de {@link #DIRECT_RANGE} blocs à l'horizontale), il cherche son chemin
 *       comme l'allay : il contourne les obstacles, passe les portes ouvertes et les fenêtres.</li>
 *   <li>Plus loin, il vise une étape à {@link #STEP} blocs dans la direction du but, à une altitude
 *       de croisière qui passe au-dessus du relief et des bâtiments, puis la suivante, etc.</li>
 *   <li>S'il ne progresse plus (coincé, chemin introuvable), il traverse les blocs en ligne droite
 *       pendant {@link #DIRECT_BURST} ticks, vers son étape, puis reprend un vol normal dès qu'il est
 *       à l'air libre : il finit toujours par arriver, sans passer tout le trajet à travers les murs.</li>
 * </ul>
 */
final class DroneFlight {
	private static final double DIRECT_RANGE = 40.0;
	private static final double STEP = 32.0;
	/** Marge au-dessus du plus haut bloc rencontré sur le trajet. */
	private static final int CRUISE_MARGIN = 4;
	private static final double SPEED = 1.2;
	/** Vitesse du vol direct, en blocs par tick. */
	private static final double DIRECT_SPEED = 0.35;
	/** Durée minimale d'une traversée de blocs, en ticks (une douzaine de blocs). */
	private static final int DIRECT_BURST = 35;
	/** Tous les combien de ticks on vérifie qu'il se rapproche du but. */
	private static final int PROGRESS_CHECK = 100;
	/** Il doit avoir gagné au moins ça entre deux vérifications. */
	private static final double MIN_PROGRESS = 2.0;

	private final CopperDrone drone;

	private @Nullable Vec3 goal;
	private @Nullable Vec3 waypoint;
	private boolean direct;
	private int directTicks;
	/** Pas de chemin vers l'étape : il y va tout droit, en restant arrêté par les blocs. */
	private boolean straight;
	/** L'étape a été choisie sous un toit, à sa hauteur : à recalculer dès qu'il voit le ciel. */
	private boolean lowWaypoint;
	private int ticksSinceCheck;
	private double distanceAtCheck;

	DroneFlight(CopperDrone drone) {
		this.drone = drone;
	}

	/** À appeler à chaque tick tant qu'il n'est pas arrivé. */
	void flyTo(ServerLevel level, Vec3 target) {
		if (goal == null || goal.distanceToSqr(target) > 0.01) {
			start(target);
		}
		double distance = drone.position().distanceTo(target);
		if (direct) {
			tickDirect(level, target, distance);
			return;
		}
		if (++ticksSinceCheck >= PROGRESS_CHECK) {
			if (distanceAtCheck - distance < MIN_PROGRESS) {
				direct = true; // coincé : il traverse quelques blocs
				directTicks = DIRECT_BURST;
				drone.getNavigation().stop();
				return;
			}
			ticksSinceCheck = 0;
			distanceAtCheck = distance;
		}
		if (straight && waypoint != null) {
			double toWaypoint = drone.position().distanceTo(waypoint);
			if (toWaypoint > 1.0) {
				flyDirect(waypoint, toWaypoint); // pas de chemin trouvé : tout droit, sans traverser les blocs
				return;
			}
			straight = false;
			waypoint = null;
		}
		if (lowWaypoint && waypoint != null && level.canSeeSky(drone.blockPosition().above())) {
			waypoint = null; // sorti : il peut monter à l'altitude de croisière
			straight = false;
		}
		if (waypoint == null || drone.getNavigation().isDone()) {
			waypoint = nextWaypoint(level, target);
			straight = !drone.getNavigation().moveTo(waypoint.x, waypoint.y, waypoint.z, SPEED);
		}
	}

	/** Traversée : vers l'étape en cours (ou le but), jusqu'à la fin du délai et à l'air libre. */
	private void tickDirect(ServerLevel level, Vec3 target, double distance) {
		Vec3 aim = waypoint != null && !straight ? waypoint : target;
		double toAim = drone.position().distanceTo(aim);
		if (aim != target && toAim < 1.0) {
			waypoint = null; // étape atteinte : on continue vers le but
			aim = target;
			toAim = distance;
		}
		flyDirect(aim, toAim);
		if (--directTicks <= 0 && level.noCollision(drone)) {
			direct = false;
			drone.noPhysics = false;
			waypoint = null;
			straight = false;
			ticksSinceCheck = 0;
			distanceAtCheck = distance;
		}
	}

	/** Arrivé ou en attente : il reste sur place (le contrôle de vol le maintient en l'air). */
	void stop() {
		drone.getNavigation().stop();
		drone.setDeltaMovement(drone.getDeltaMovement().scale(0.5));
		goal = null;
		waypoint = null;
		straight = false;
		if (direct) {
			direct = false;
			drone.noPhysics = false;
		}
	}

	private void start(Vec3 target) {
		goal = target;
		waypoint = null;
		direct = false;
		straight = false;
		drone.noPhysics = false;
		ticksSinceCheck = 0;
		distanceAtCheck = drone.position().distanceTo(target);
		drone.getNavigation().stop();
	}

	/** Le but s'il est proche, sinon une étape sur le chemin, à l'altitude de croisière (dehors). */
	private Vec3 nextWaypoint(ServerLevel level, Vec3 target) {
		Vec3 here = drone.position();
		double dx = target.x - here.x;
		double dz = target.z - here.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		if (horizontal <= DIRECT_RANGE) {
			return target;
		}
		double k = STEP / horizontal;
		double x = here.x + dx * k;
		double z = here.z + dz * k;
		// Sous un toit, l'étape reste à sa hauteur : le chemin passe alors par la porte ou la fenêtre
		// au lieu de buter contre le plafond. Il prendra de l'altitude une fois dehors.
		lowWaypoint = !level.canSeeSky(drone.blockPosition().above());
		double y = lowWaypoint ? here.y : cruiseAltitude(level, here, target);
		return new Vec3(x, y, z);
	}

	/** Assez haut pour passer au-dessus de tout ce qu'il y a entre ici et le but (parties chargées). */
	private static double cruiseAltitude(ServerLevel level, Vec3 from, Vec3 to) {
		int top = (int) Math.max(from.y, to.y);
		double length = Math.sqrt(from.distanceToSqr(to.x, from.y, to.z));
		int samples = Math.max(1, (int) (length / 4.0));
		for (int i = 0; i <= samples; i++) {
			double t = (double) i / samples;
			int x = Mth.floor(Mth.lerp(t, from.x, to.x));
			int z = Mth.floor(Mth.lerp(t, from.z, to.z));
			if (level.isLoaded(new BlockPos(x, 0, z))) {
				top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
			}
		}
		return Math.min(top + CRUISE_MARGIN, level.getMaxY() - 2);
	}

	/** Tout droit, à travers les blocs ; redevient normal une fois arrivé. */
	private void flyDirect(Vec3 target, double distance) {
		drone.getNavigation().stop();
		Vec3 delta = target.subtract(drone.position());
		if (distance < DIRECT_SPEED) {
			drone.setDeltaMovement(Vec3.ZERO);
			drone.setPos(target);
			return;
		}
		drone.noPhysics = direct;
		Vec3 motion = delta.scale(DIRECT_SPEED / distance);
		drone.setDeltaMovement(motion);
		float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90.0F;
		drone.setYRot(yaw);
		drone.setYBodyRot(yaw);
		drone.setYHeadRot(yaw);
	}
}
