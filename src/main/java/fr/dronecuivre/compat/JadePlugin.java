package fr.dronecuivre.compat;

import fr.dronecuivre.CopperDrone;
import fr.dronecuivre.DroneCuivre;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;

/**
 * Extension pour Jade, chargée seulement si Jade est installé : sous le nom du drone,
 * le temps avant sa prochaine tournée, à la manière du délai de reproduction des animaux.
 */
@WailaPlugin
public class JadePlugin implements IWailaPlugin {
	@Override
	public void registerClient(IWailaClientRegistration registration) {
		registration.registerEntityComponent(NextTourProvider.INSTANCE, CopperDrone.class);
	}

	/** « Prochaine tournée : 1:20 », « En tournée » ou « Pas de tournée… ». */
	enum NextTourProvider implements IEntityComponentProvider {
		INSTANCE;

		private static final Identifier UID = DroneCuivre.id("tour");

		@Override
		public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
			if (!(accessor.getEntity() instanceof CopperDrone drone)) {
				return;
			}
			long departure = drone.getDeparture();
			if (departure == CopperDrone.ON_TOUR) {
				tooltip.add(Component.translatable("jade.dronecuivre.on_tour"));
			} else if (departure == CopperDrone.NO_ROUTE) {
				tooltip.add(Component.translatable("jade.dronecuivre.no_route"));
			} else {
				int ticks = (int) Math.max(0L, departure - accessor.getLevel().getGameTime());
				tooltip.add(Component.translatable("jade.dronecuivre.next_tour", IThemeHelper.get().seconds(ticks, accessor.tickRate())));
			}
		}

		@Override
		public Identifier getUid() {
			return UID;
		}
	}
}
