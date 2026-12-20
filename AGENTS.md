# AGENTS.md

Mod Fabric pour Minecraft 26.4 (mappings Mojang, Java 25) qui ajoute un drone de cuivre : il fait la tournée de coffres désignés à la télécommande et range leur contenu dans des coffres de cuivre. Le comportement attendu est décrit dans le `README.md`.

## Commandes

```sh
./gradlew build       # compile ; le jar est dans build/libs/
./gradlew runClient   # jeu avec le mod
./gradlew runServer   # serveur de test (dossier run/, non versionné)
java tools/Textures.java src/main/resources/assets/dronecuivre docs   # régénère les textures et docs/icon-512.png
```

Il n'y a pas de tests automatisés. Un changement de comportement se vérifie en jeu ou sur un serveur de test (`./gradlew runServer --console=plain`, commandes envoyées sur l'entrée standard). Sans joueur, la tournée se règle à l'invocation : `summon dronecuivre:copper_drone X Y Z {dronecuivre_sources:[[I;x,y,z]],dronecuivre_depots:[[I;x,y,z]]}`, et `tick sprint` fait passer l'attente entre deux tournées. Mettre `pause-when-empty-seconds=-1` dans `run/server.properties`, sinon le monde se fige au bout d'une minute.

## Architecture (`src/main/java/fr/dronecuivre/`)

- `DroneCuivre` / `DroneCuivreClient` : enregistrement de l'entité, des objets, du composant qui lie la télécommande, du clic sur les coffres et les panneaux et du rendu.
- `CopperDrone` : l'entité volante. Soute, coffres à vider et dépôts, clic droit, dégâts, sauvegarde, heure du prochain départ synchronisée au client.
- `DroneTour` : la tournée, une machine à états (attente, vol vers un coffre, visite, dépôt), reprise au coffre suivant après une interruption.
- `DroneFlight` : le vol (navigation de l'allay près du but, étapes à l'altitude de croisière au loin, courte traversée des blocs s'il est coincé).
- `DroneSigns` : les panneaux associés au drone, réécrits chaque seconde ; le lien (drone, face) est enregistré dans le panneau par une donnée attachée de Fabric.
- `DroneItem`, `RemoteItem` : le drone en objet et la télécommande.
- `CopperDroneModel`, `CopperDroneRenderer` : le modèle, les hélices et la couche lumineuse.
- `compat/JadePlugin` : la ligne « Prochaine tournée » dans Jade, chargée seulement si Jade est installé (dépendance `compileOnly`).

## Conventions

- Commits au format Conventional Commits, en français.
- Code commenté en français : chaque classe et chaque méthode a sa description.
- Ne jamais versionner de fichier de Minecraft (textures, données, code décompilé). Les textures sont générées par `tools/Textures.java` : modifier le script, pas les PNG.
- Tout texte affiché en jeu passe par `en_us.json` et `fr_fr.json`.
- Côté client, ne jamais créer d'`ItemStack` dans un initialiseur statique : les composants ne sont pas encore liés et le jeu plante au démarrage.
- Un changement de comportement met à jour le README et `docs/modrinth.md`.
- Publier une version ou passer à une nouvelle version de Minecraft : suivre la section « Publier une version » de `CONTRIBUTING.md`.
- `main` est protégée : toute modification passe par une branche et une pull request, mergée en squash une fois la CI verte.
