# Copper Drone

A small copper drone that empties your chests on a regular route and brings everything back to copper chests in your storage room, where copper golems can sort it.

It was made to empty the chests that farmer golems fill in the fields, but it works with any chest.

## Crafting

| Item | Recipe |
|---|---|
| Copper Drone | 4 copper ingots in the corners, a chest in the center, a redstone dust on each side of the chest |
| Drone Remote | a lightning rod, a copper ingot and a redstone dust, stacked vertically |

## How to use it

1. Right-click a block to place the drone.
2. Right-click the drone with the remote. The remote starts to shine: it is linked to this drone.
3. Right-click each chest to empty with the remote. They join the route.
4. Right-click one or more copper chests with the remote. They become its drop-offs.

Right-click a chest again to remove it. While you hold the remote, green particles mark the chests to empty and orange particles mark the drop-offs.

## The route

- Every **2 in-game minutes**, the drone empties each chest into its **27-slot cargo hold**, then stores everything in the drop-offs, starting with the first one.
- If its hold fills up on the way, it unloads first, then comes back.
- If every drop-off is full, it keeps the rest and stops. The next route starts at the following chest, so a chest that is always full does not block the others.
- Between routes, it waits above the first drop-off.

It flies over buildings and terrain. Near its goal, it finds its way through open doors and windows. If it is really stuck, it goes through a few blocks.

Its side lights, eye and LED glow in the dark.

## Countdown signs

From version 1.1.0, for Minecraft 26.4: right-click any sign with the remote, and the side you clicked shows the time before the next route, *En route*, or *No route* if a chest to empty or a drop-off is missing. Dye and glow ink are kept. Right-click it again to unlink it: it keeps its last text, and you can edit it by hand again.

A drone can have several signs. The first line is its name, so a name tag helps tell drones apart.

## Other controls

- Right-click in the air with the remote: a summary of the route and the time before the next one.
- Right-click the drone with its remote: start a route now.
- Hit it, or sneak and right-click it with an empty hand: you get the drone back. Its cargo drops on the ground.

Only players can harm it: mobs, fire and falls do nothing. Like every mob, it only works in loaded chunks.

## Jade

With [Jade](https://modrinth.com/mod/jade) installed, looking at the drone shows the time before its next route, or *On its route*. Jade is optional.

## Installation

Requires **Fabric Loader 0.20** or newer and **Fabric API**, for Minecraft **26.3** and **26.4**. The mod adds a new creature, so it must be installed on the client and, in multiplayer, on the server as well.

The mod is translated into English and French.

## License

[CC0 1.0](https://github.com/ymauray/minecraft-drone-de-cuivre/blob/main/LICENSE): do whatever you like with it. All textures are original, drawn by a script included in the [source code](https://github.com/ymauray/minecraft-drone-de-cuivre).

---

# Drone de cuivre (français)

Un petit drone de cuivre qui vide vos coffres au cours d'une tournée régulière et rapporte tout dans des coffres de cuivre de votre entrepôt, où les golems de cuivre peuvent trier.

Il a été pensé pour vider les coffres que les golems fermiers remplissent dans les champs, mais il marche avec n'importe quel coffre.

## Fabrication

| Objet | Recette |
|---|---|
| Drone de cuivre | 4 lingots de cuivre aux coins, un coffre au centre, une poudre de redstone de chaque côté du coffre |
| Télécommande de drone | un paratonnerre, un lingot de cuivre et une poudre de redstone, l'un au-dessus de l'autre |

## Utilisation

1. Posez le drone avec un clic droit sur un bloc.
2. Faites un clic droit sur le drone avec la télécommande. Elle se met à briller : elle est liée à ce drone.
3. Faites un clic droit avec la télécommande sur chaque coffre à vider. Ils entrent dans la tournée.
4. Faites un clic droit avec la télécommande sur un ou plusieurs coffres de cuivre. Ils deviennent ses dépôts.

Un second clic droit sur un coffre le retire. Tant que vous tenez la télécommande, des particules vertes marquent les coffres à vider et des particules orange marquent les dépôts.

## La tournée

- Toutes les **2 minutes de jeu**, le drone vide chaque coffre dans sa **soute de 27 cases**, puis range tout dans les dépôts en commençant par le premier.
- Si sa soute est pleine en cours de route, il va d'abord la vider, puis il revient.
- Si tous les dépôts sont pleins, il garde le reste et s'arrête. La tournée suivante reprend au coffre d'après : un coffre toujours plein ne bloque pas les autres.
- Entre deux tournées, il attend au-dessus du premier dépôt.

Il vole par-dessus les bâtiments et le relief. Près du but, il passe par les portes ouvertes et les fenêtres. S'il est vraiment coincé, il traverse quelques blocs.

Ses feux de position, son œil et sa diode brillent dans le noir.

## Panneaux

À partir de la version 1.1.0, pour Minecraft 26.4 : faites un clic droit sur un panneau avec la télécommande, et la face cliquée affiche le temps avant la prochaine tournée, « En tournée », ou « Pas de tournée » s'il manque un coffre à vider ou un dépôt. La couleur et l'encre luisante sont conservées. Un second clic droit le dissocie : il garde son dernier texte et se modifie de nouveau à la main.

Un drone peut avoir plusieurs panneaux. La première ligne est son nom : une étiquette aide à distinguer plusieurs drones.

## Autres commandes

- Clic droit dans le vide avec la télécommande : le résumé de la tournée et le temps avant la prochaine.
- Clic droit sur le drone avec sa télécommande : départ immédiat.
- Un coup, ou un clic droit accroupi avec la main vide : on récupère le drone. Le contenu de sa soute tombe au sol.

Seul un joueur peut l'abîmer : les monstres, le feu et les chutes ne lui font rien. Comme toutes les créatures, il ne travaille que dans les chunks chargés.

## Jade

Avec [Jade](https://modrinth.com/mod/jade), viser le drone affiche le temps avant sa prochaine tournée, ou « En tournée ». Jade est facultatif.

## Installation

Il faut **Fabric Loader 0.20** ou plus récent et **Fabric API**, pour Minecraft **26.3** et **26.4**. Le mod ajoute une créature : il s'installe sur le client et, en multijoueur, aussi sur le serveur.

Le mod est traduit en français et en anglais.

## Licence

[CC0 1.0](https://github.com/ymauray/minecraft-drone-de-cuivre/blob/main/LICENSE) : faites-en ce que vous voulez. Toutes les textures sont originales, dessinées par un script inclus dans le [code source](https://github.com/ymauray/minecraft-drone-de-cuivre).
