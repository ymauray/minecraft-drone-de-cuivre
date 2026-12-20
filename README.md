# Drone de cuivre

[![CI](https://github.com/ymauray/minecraft-drone-de-cuivre/actions/workflows/ci.yml/badge.svg)](https://github.com/ymauray/minecraft-drone-de-cuivre/actions/workflows/ci.yml)
[![Licence : CC0 1.0](https://img.shields.io/badge/licence-CC0%201.0-blue)](LICENSE)
[![Release](https://img.shields.io/github/v/release/ymauray/minecraft-drone-de-cuivre)](https://github.com/ymauray/minecraft-drone-de-cuivre/releases)
[![repocheck](https://img.shields.io/badge/repocheck%201.3.0-100%2F100-brightgreen)](https://github.com/ymauray/repocheck)

Mod Fabric pour Minecraft 26.4. Un drone de cuivre fait la tournée de vos coffres et rapporte tout leur contenu dans des coffres de cuivre. Les golems de cuivre peuvent ensuite trier ces coffres, comme d'habitude.

Il a été pensé pour vider les coffres que les golems fermiers remplissent dans les champs, mais il marche avec n'importe quel coffre.

## Fabrication

| Objet | Recette |
| --- | --- |
| Drone de cuivre | 4 lingots de cuivre aux coins, un coffre au centre, une poudre de redstone de chaque côté du coffre |
| Télécommande de drone | Un paratonnerre, un lingot de cuivre et une poudre de redstone, l'un au-dessus de l'autre |

## Utilisation

1. Posez le drone avec un clic droit sur un bloc.
2. Faites un clic droit sur le drone avec la télécommande. Elle se met à briller : elle est liée à ce drone.
3. Faites un clic droit avec la télécommande sur chaque coffre à vider. Ils entrent dans la tournée.
4. Faites un clic droit avec la télécommande sur un ou plusieurs coffres de cuivre. Ils deviennent ses dépôts.

Un second clic droit sur un coffre le retire. Tant que vous tenez la télécommande, des particules vertes marquent les coffres à vider et des particules orange marquent les dépôts.

Le drone part en tournée toutes les 2 minutes de jeu. Il vide chaque coffre dans sa soute (27 cases), puis range tout dans les dépôts en commençant par le premier. Si sa soute est pleine en cours de route, il va d'abord la vider, puis il revient. Entre deux tournées, il attend au-dessus du premier dépôt.

### Afficher le temps restant sur un panneau

Faites un clic droit avec la télécommande sur un panneau, posé, mural ou suspendu. La face cliquée affiche le temps avant la prochaine tournée, « En tournée », ou « Pas de tournée » s'il manque un coffre à vider ou un dépôt.

- Le texte de cette face est remplacé. L'autre face n'est pas touchée, ni la couleur ni l'encre luisante.
- La première ligne est le nom du drone : une étiquette permet de distinguer plusieurs drones.
- Un second clic droit dissocie le panneau. Il garde son dernier texte et se modifie de nouveau à la main.
- Un drone peut avoir plusieurs panneaux, mais un panneau ne suit qu'un drone : le dernier associé.
- Comme le drone, le panneau ne change que dans les chunks chargés.

### Autres commandes

- Clic droit dans le vide avec la télécommande : le résumé de la tournée et le temps avant le prochain départ.
- Clic droit sur le drone avec sa télécommande : départ immédiat.
- Un coup, ou un clic droit accroupi avec la main vide : on récupère le drone. Le contenu de sa soute tombe au sol.

## Bon à savoir

- Le drone vole par-dessus les bâtiments et le relief. Près du but, il cherche son chemin et passe par les portes ouvertes et les fenêtres. S'il est vraiment bloqué, il traverse les blocs.
- Seul un joueur peut le récupérer. Les monstres, le feu et les chutes ne lui font rien.
- Il ne vole que dans les chunks chargés. Restez à portée de la tournée (distance de simulation) pour qu'il travaille.
- Avec Jade, l'infobulle du drone affiche le temps avant la prochaine tournée (ou « En tournée »). Jade reste facultatif.
- Si tous les dépôts sont pleins, il garde le reste dans sa soute et interrompt la tournée. La suivante reprend au coffre d'après : un coffre toujours plein en tête de liste n'empêche pas de vider les autres.

## Installation

Il faut **Fabric Loader 0.20** ou plus récent et **Fabric API**, pour Minecraft **26.4**. [Jade](https://modrinth.com/mod/jade) est facultatif. Le mod ajoute une créature : il s'installe sur le client et, en multijoueur, aussi sur le serveur.

Téléchargez le jar `dronecuivre-X.Y.Z+26.4.jar` (pas le `-sources`) sur la [page des releases](https://github.com/ymauray/minecraft-drone-de-cuivre/releases) et placez-le dans le dossier `mods` de votre instance.

Le mod est traduit en français et en anglais.

## Compilation

Il faut Java 25.

```sh
./gradlew build
```

Le jar se trouve dans `build/libs/`, par exemple `dronecuivre-1.1.0+26.4.jar` : la version du mod, puis celle de Minecraft visée.

## Intégration continue et releases

- **CI** (`.github/workflows/ci.yml`) : à chaque push sur `main` et à chaque pull request, GitHub Actions compile le mod avec `./gradlew build` sous Java 25 et garde le jar en artefact. Les tests en jeu (un serveur lancé avec `./gradlew runServer`) se font à la main : la CI ne les lance pas.
- **Release** (`.github/workflows/release.yml`) : pousser un tag `vX.Y.Z` compile le mod et crée la release GitHub avec les jars joints. Le tag doit correspondre à `version` dans `gradle.properties`, sans le suffixe de Minecraft : `v1.1.0` publie `dronecuivre-1.1.0+26.4.jar`.
- **Modrinth** : la publication sur Modrinth est manuelle, hors de ce dépôt. Le texte de la page est dans [`docs/modrinth.md`](docs/modrinth.md). La procédure complète est dans [« Publier une version »](CONTRIBUTING.md#publier-une-version).
- **Dependabot** propose chaque semaine les mises à jour de Gradle et des actions.

## Textures

Toutes les textures sont dessinées par programme, sans partir d'aucune image du jeu : le modèle du drone et sa couche lumineuse, les deux objets et l'icône du mod. Pour les régénérer :

```sh
java tools/Textures.java src/main/resources/assets/dronecuivre docs
```

Le second argument, facultatif, écrit aussi `docs/icon-512.png` : l'icône agrandie sans lissage, pour la page Modrinth.

## Contribuer

Les contributions sont les bienvenues : voir [CONTRIBUTING.md](CONTRIBUTING.md). Pour une question ou une idée, passez par les [Discussions](https://github.com/ymauray/minecraft-drone-de-cuivre/discussions).

## Licence

[CC0 1.0](LICENSE).
