package fr.dronecuivre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.jspecify.annotations.Nullable;

/**
 * Les panneaux d'un drone, côté serveur : il y écrit, chaque seconde, le temps avant sa prochaine tournée.
 *
 * <p>Le drone retient la position de ses panneaux ; chaque panneau retient son drone et la face utilisée
 * ({@link Link}). Un panneau cassé, remplacé ou repris par un autre drone ne porte plus ce lien :
 * il est alors oublié. La couleur et l'encre luisante du panneau sont conservées.
 */
public final class DroneSigns {
	/** Largeur d'une ligne sur un panneau ordinaire ; les panneaux suspendus en ont moins. */
	private static final int FULL_LINE_WIDTH = 90;

	/** Le lien enregistré dans un panneau : son drone, et la face où il écrit (avant ou arrière). */
	public record Link(UUID drone, boolean front) {
		public static final Codec<Link> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("drone").forGetter(Link::drone),
				Codec.BOOL.fieldOf("front").forGetter(Link::front)
		).apply(i, Link::new));

		/** La face du panneau, au sens du jeu. */
		SignTextSlot slot() {
			return front ? SignTextSlot.FRONT : SignTextSlot.BACK;
		}
	}

	private final CopperDrone drone;
	private final List<BlockPos> positions = new ArrayList<>();

	DroneSigns(CopperDrone drone) {
		this.drone = drone;
	}

	/** Les positions des panneaux, pour la sauvegarde. */
	List<BlockPos> getPositions() {
		return List.copyOf(positions);
	}

	/** Reprend les panneaux d'une sauvegarde. */
	void setPositions(List<BlockPos> saved) {
		positions.clear();
		positions.addAll(saved);
	}

	/**
	 * Associe la face donnée du panneau à ce drone, ou dissocie le panneau s'il lui est déjà associé.
	 * Renvoie {@code true} s'il vient d'être associé.
	 */
	boolean toggle(SignBlockEntity sign, SignTextSlot slot) {
		BlockPos pos = sign.getBlockPos().immutable();
		Link link = linkOf(sign);
		if (link != null && positions.remove(pos)) {
			release(sign, link);
			return false;
		}
		sign.setAttached(DroneCuivre.SIGN_LINK, new Link(drone.getUUID(), slot == SignTextSlot.FRONT));
		if (!positions.contains(pos)) {
			positions.add(pos);
		}
		write(sign, slot);
		return true;
	}

	/** Met à jour les panneaux chargés et oublie ceux qui ne sont plus à ce drone. */
	void update(ServerLevel level) {
		positions.removeIf(pos -> {
			if (!level.isLoaded(pos)) {
				return false;
			}
			Link link = level.getBlockEntity(pos) instanceof SignBlockEntity sign ? linkOf(sign) : null;
			if (link == null) {
				return true;
			}
			write((SignBlockEntity) level.getBlockEntity(pos), link.slot());
			return false;
		});
	}

	/** Le drone disparaît : ses panneaux chargés annoncent « Pas de tournée » et redeviennent ordinaires. */
	void releaseAll(ServerLevel level) {
		for (BlockPos pos : positions) {
			if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
				Link link = linkOf(sign);
				if (link != null) {
					setLines(sign, link.slot(), noRouteLines(sign));
					release(sign, link);
				}
			}
		}
		positions.clear();
	}

	/** Le lien du panneau s'il désigne ce drone, sinon {@code null}. */
	private @Nullable Link linkOf(SignBlockEntity sign) {
		Link link = sign.getAttached(DroneCuivre.SIGN_LINK);
		return link != null && link.drone().equals(drone.getUUID()) ? link : null;
	}

	/**
	 * Rend le panneau au joueur avec son dernier texte. Les textes traduits deviennent du texte simple,
	 * sinon le jeu refuserait de le laisser modifier à la main.
	 */
	private static void release(SignBlockEntity sign, Link link) {
		sign.removeAttached(DroneCuivre.SIGN_LINK);
		List<Component> lines = new ArrayList<>();
		for (Component line : sign.getText(link.slot()).getMessages(false)) {
			lines.add(Component.literal(line.getString()));
		}
		setLines(sign, link.slot(), lines);
	}

	/** Écrit l'état du drone : le temps restant, « En tournée » ou « Pas de tournée ». */
	private void write(SignBlockEntity sign, SignTextSlot slot) {
		DroneTour tour = drone.getTour();
		List<Component> lines;
		if (tour.isRunning()) {
			lines = List.of(title(sign), CommonComponents.EMPTY, text("on_tour"), CommonComponents.EMPTY);
		} else if (drone.getSources().isEmpty() || drone.getDepots().isEmpty()) {
			lines = noRouteLines(sign);
		} else {
			int seconds = (tour.getCooldown() + 19) / 20;
			lines = List.of(title(sign), text("next_tour.1"), text("next_tour.2"),
					Component.literal(String.format("%d:%02d", seconds / 60, seconds % 60)));
		}
		setLines(sign, slot, lines);
	}

	/** Les lignes d'un drone sans tournée possible, ou disparu. */
	private List<Component> noRouteLines(SignBlockEntity sign) {
		return List.of(title(sign), text("no_route.1"), text("no_route.2"), CommonComponents.EMPTY);
	}

	/** Le nom du drone (son étiquette s'il en a une), abrégé sur un panneau suspendu, plus étroit. */
	private Component title(SignBlockEntity sign) {
		return !drone.hasCustomName() && sign.getMaxTextLineWidth() < FULL_LINE_WIDTH ? text("title_short") : drone.getName();
	}

	/** Un texte de panneau, traduit chez chaque joueur. */
	private static Component text(String key) {
		return Component.translatable("sign.dronecuivre." + key);
	}

	/** Remplace les quatre lignes d'une face, seulement si elles changent : rien n'est envoyé sinon. */
	private static void setLines(SignBlockEntity sign, SignTextSlot slot, List<Component> lines) {
		SignText current = sign.getText(slot);
		if (current.getMessages(false).equals(lines)) {
			return;
		}
		SignText.Mutable text = current.asMutable();
		for (int i = 0; i < SignText.LINES; i++) {
			text.setLine(i, lines.get(i));
		}
		sign.setText(text.asImmutable(), slot);
	}
}
