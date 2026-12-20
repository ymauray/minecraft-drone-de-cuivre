package fr.dronecuivre;

import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

/**
 * Point d'entrée du mod, commun au client et au serveur : enregistre le drone, son objet,
 * la télécommande et la donnée qui lie une télécommande à son drone.
 * L'affichage est dans {@link DroneCuivreClient}.
 */
public class DroneCuivre implements ModInitializer {
	public static final String MOD_ID = "dronecuivre";

	/** Le drone, une petite créature volante de la catégorie « divers » (ni animal, ni monstre). */
	public static final ResourceKey<EntityType<?>> DRONE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("copper_drone"));
	public static final EntityType<CopperDrone> COPPER_DRONE = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			DRONE_KEY,
			EntityType.Builder.of(CopperDrone::new, MobCategory.MISC)
					.sized(0.75F, 0.5F)
					.eyeHeight(0.25F)
					.clientTrackingRange(10)
					.fireImmune()
					.build(DRONE_KEY));

	/** Le drone en objet : un clic droit sur un bloc le pose. */
	public static final ResourceKey<Item> DRONE_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("copper_drone"));
	public static final Item DRONE_ITEM = Registry.register(
			BuiltInRegistries.ITEM,
			DRONE_ITEM_KEY,
			new DroneItem(new Item.Properties().setId(DRONE_ITEM_KEY).stacksTo(16)));

	/** La télécommande : on la lie à un drone, puis on lui désigne ses coffres. */
	public static final ResourceKey<Item> REMOTE_KEY = ResourceKey.create(Registries.ITEM, id("drone_remote"));
	public static final Item REMOTE = Registry.register(
			BuiltInRegistries.ITEM,
			REMOTE_KEY,
			new RemoteItem(new Item.Properties().setId(REMOTE_KEY).stacksTo(1)));

	/** Le drone auquel une télécommande est liée (son identifiant unique). */
	public static final DataComponentType<UUID> LINKED_DRONE = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			id("linked_drone"),
			DataComponentType.<UUID>builder().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build());

	/** Le lien d'un panneau avec son drone, enregistré dans le panneau. */
	public static final AttachmentType<DroneSigns.Link> SIGN_LINK = AttachmentRegistry.createPersistent(id("sign_link"), DroneSigns.Link.CODEC);

	/** Un identifiant dans l'espace de noms du mod, par exemple {@code dronecuivre:copper_drone}. */
	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/**
	 * Donne au drone ses caractéristiques, range ses objets dans l'onglet créatif « Outils et utilitaires »
	 * et intercepte le clic droit d'une télécommande sur un coffre ou un panneau, avant que celui-ci ne s'ouvre.
	 */
	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(COPPER_DRONE, CopperDrone.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.accept(DRONE_ITEM);
			output.accept(REMOTE);
		});
		UseBlockCallback.EVENT.register(RemoteItem::useOnBlock);
	}
}
