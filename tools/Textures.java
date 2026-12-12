import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Dessine toutes les textures du drone de cuivre, sans partir d'aucune image du jeu :
 * la texture du modèle (64 × 32), les deux objets (16 × 16) et l'icône du mod.
 * Le découpage de la texture suit {@code CopperDroneModel} (texOffs de chaque boîte).
 *
 * Usage : java tools/Textures.java src/main/resources/assets/dronecuivre [docs]
 * Avec le second argument, écrit aussi l'icône en 512 × 512 dans ce dossier (icon-512.png), pour la page Modrinth.
 */
public class Textures {
	// Cuivre, du plus sombre au plus clair.
	static final int[] COPPER = {0x6d3420, 0x8c4a2f, 0xa8603b, 0xc06f43, 0xd38556, 0xe39a6c, 0xf0b98f};
	// Cuivre oxydé (la soute).
	static final int[] VERDIGRIS = {0x2e5d55, 0x3d7a6b, 0x4f9480, 0x63a98f, 0x7fc0a3};
	// Métal sombre (les bras).
	static final int[] STEEL = {0x2a2b30, 0x3a3c42, 0x4b4e55, 0x5e6169};
	// Pales.
	static final int[] BLADE = {0x9aa0a6, 0xb8bdc2, 0xd3d7da};
	static final int EYE = 0x151a1f;
	static final int LENS = 0x4fe3ff;
	static final int LED = 0xff4a3d;
	// Feux de position sur les flancs.
	static final int[] LAMP = {0xffb347, 0xffc861, 0xffd98a};

	/** Les pixels qui brillent dans le noir (flancs, œil, diode), recopiés dans la texture lumineuse. */
	static final int[][] GLOWING = {
			{1, 7}, {2, 7}, {3, 7}, {4, 7},     // flanc droit du boîtier, rangée du milieu
			{13, 7}, {14, 7}, {15, 7}, {16, 7}, // flanc gauche
			{25, 1}, {26, 1},                   // œil
			{8, 5}, {9, 5},                     // diode
	};

	static final Random RANDOM = new Random(26_3);

	public static void main(String[] args) throws Exception {
		File assets = new File(args[0]);
		BufferedImage entity = entity();
		write(entity, new File(assets, "textures/entity/copper_drone.png"));
		write(glow(entity), new File(assets, "textures/entity/copper_drone_glow.png"));
		write(droneItem(), new File(assets, "textures/item/copper_drone.png"));
		write(remoteItem(), new File(assets, "textures/item/drone_remote.png"));
		write(scale(droneItem(), 8), new File(assets, "icon.png"));
		if (args.length > 1) {
			write(scale(droneItem(), 32), new File(args[1], "icon-512.png"));
		}
	}

	// ---------------------------------------------------------------- modèle

	static BufferedImage entity() {
		BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		box(img, 0, 0, 6, 3, 6, COPPER);     // boîtier
		box(img, 0, 9, 4, 2, 4, VERDIGRIS);  // soute
		box(img, 24, 0, 2, 1, 1, new int[] {EYE, EYE});    // œil
		box(img, 0, 16, 16, 1, 1, STEEL);    // bras
		box(img, 0, 18, 16, 1, 1, STEEL);
		box(img, 32, 0, 1, 1, 1, STEEL);     // moyeu
		box(img, 32, 4, 7, 0, 1, BLADE);     // pales
		box(img, 32, 6, 1, 0, 7, BLADE);

		// Dessus du boîtier : une plaque rivetée et une diode rouge à l'arrière.
		int tx = 6, ty = 0; // face du dessus : (u+d, v) de taille w × d
		for (int x = 0; x < 6; x++) {
			for (int y = 0; y < 6; y++) {
				boolean edge = x == 0 || y == 0 || x == 5 || y == 5;
				set(img, tx + x, ty + y, edge ? COPPER[1] : shade(COPPER, 3, 5));
			}
		}
		set(img, tx, ty, COPPER[0]);
		set(img, tx + 5, ty, COPPER[0]);
		set(img, tx, ty + 5, COPPER[0]);
		set(img, tx + 5, ty + 5, COPPER[0]);
		set(img, tx + 2, ty + 5, LED);
		set(img, tx + 3, ty + 5, LED);
		// Face avant du boîtier : une bande sombre.
		for (int x = 0; x < 6; x++) {
			set(img, 6 + x, 6 + 1, COPPER[1]);
		}
		// Œil : une lentille au centre de la face avant (u+d, v+d) = (25, 1), 2 × 1.
		set(img, 25, 1, LENS);
		set(img, 26, 1, 0x1e8fb0);
		// Flancs : des feux de position ambrés.
		for (int x = 1; x <= 4; x++) {
			set(img, x, 7, LAMP[x % 2 == 0 ? 1 : 2]);
			set(img, 12 + x, 7, LAMP[x % 2 == 0 ? 1 : 2]);
		}
		// Soute : des sangles plus sombres.
		for (int y = 9; y < 15; y++) {
			set(img, 1, y, VERDIGRIS[0]);
			set(img, 6, y, VERDIGRIS[0]);
			set(img, 10, y, VERDIGRIS[0]);
			set(img, 14, y, VERDIGRIS[0]);
		}
		return img;
	}

	/**
	 * Remplit toute la zone d'une boîte (le patron déplié : dessus et dessous sur la première rangée,
	 * les quatre côtés sur la seconde) avec du grain, et assombrit le bord de chaque face.
	 */
	static void box(BufferedImage img, int u, int v, int w, int h, int d, int[] palette) {
		fillFace(img, u + d, v, w, d, palette);             // dessus
		fillFace(img, u + d + w, v, w, d, palette);         // dessous
		fillFace(img, u, v + d, d, h, palette);             // côté droit
		fillFace(img, u + d, v + d, w, h, palette);         // avant
		fillFace(img, u + d + w, v + d, d, h, palette);     // côté gauche
		fillFace(img, u + d + w + d, v + d, w, h, palette); // arrière
	}

	static void fillFace(BufferedImage img, int x0, int y0, int w, int h, int[] palette) {
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				boolean edge = w > 2 && h > 2 && (x == 0 || y == 0 || x == w - 1 || y == h - 1);
				int lo = palette.length > 3 ? 1 : 0;
				int color = edge ? palette[lo] : shade(palette, Math.min(lo + 1, palette.length - 1), palette.length - 1);
				set(img, x0 + x, y0 + y, color);
			}
		}
	}

	/** La texture lumineuse : transparente, sauf les pixels de {@link #GLOWING}, copiés de la texture du modèle. */
	static BufferedImage glow(BufferedImage entity) {
		BufferedImage img = new BufferedImage(entity.getWidth(), entity.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int[] p : GLOWING) {
			img.setRGB(p[0], p[1], entity.getRGB(p[0], p[1]));
		}
		return img;
	}

	// ---------------------------------------------------------------- objets

	/** Le drone vu de dessus : deux bras en croix, quatre hélices, le boîtier au centre. */
	static BufferedImage droneItem() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int i = 2; i <= 13; i++) {
			set(img, i, i, STEEL[2]);
			set(img, 15 - i, i, STEEL[2]);
		}
		int[][] rotors = {{3, 3}, {12, 3}, {3, 12}, {12, 12}};
		for (int[] r : rotors) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					int dist = dx * dx + dy * dy;
					if (dist <= 5 && dist >= 3) {
						set(img, r[0] + dx, r[1] + dy, BLADE[1]);
					}
				}
			}
			set(img, r[0] - 1, r[1], BLADE[2]);
			set(img, r[0] + 1, r[1], BLADE[2]);
			set(img, r[0], r[1] - 1, BLADE[2]);
			set(img, r[0], r[1] + 1, BLADE[2]);
			set(img, r[0], r[1], STEEL[0]);
		}
		for (int x = 5; x <= 10; x++) {
			for (int y = 5; y <= 10; y++) {
				boolean edge = x == 5 || y == 5 || x == 10 || y == 10;
				set(img, x, y, edge ? COPPER[1] : shade(COPPER, 3, 5));
			}
		}
		set(img, 7, 5, LENS);
		set(img, 8, 5, LENS);
		set(img, 7, 10, LED);
		set(img, 8, 10, LED);
		return img;
	}

	/** La télécommande : un boîtier de cuivre, deux boutons, une antenne de paratonnerre. */
	static BufferedImage remoteItem() {
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		// Antenne.
		for (int y = 1; y <= 5; y++) {
			set(img, 10, y, y == 1 ? COPPER[5] : COPPER[2]);
		}
		set(img, 9, 1, COPPER[4]);
		set(img, 11, 1, COPPER[4]);
		// Boîtier.
		for (int y = 5; y <= 14; y++) {
			for (int x = 4; x <= 11; x++) {
				boolean edge = x == 4 || x == 11 || y == 5 || y == 14;
				set(img, x, y, edge ? COPPER[0] : shade(COPPER, 2, 4));
			}
		}
		// Écran et boutons.
		for (int x = 6; x <= 9; x++) {
			set(img, x, 7, EYE);
			set(img, x, 8, x == 7 ? LENS : EYE);
		}
		set(img, 6, 11, LED);
		set(img, 6, 12, 0xb3261c);
		set(img, 9, 11, VERDIGRIS[3]);
		set(img, 9, 12, VERDIGRIS[1]);
		set(img, 6, 11, LED);
		return img;
	}

	// ---------------------------------------------------------------- utilitaires

	static int shade(int[] palette, int from, int to) {
		return palette[from + RANDOM.nextInt(to - from + 1)];
	}

	static void set(BufferedImage img, int x, int y, int rgb) {
		img.setRGB(x, y, 0xff000000 | rgb);
	}

	static BufferedImage scale(BufferedImage src, int factor) {
		BufferedImage out = new BufferedImage(src.getWidth() * factor, src.getHeight() * factor, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < out.getWidth(); x++) {
			for (int y = 0; y < out.getHeight(); y++) {
				out.setRGB(x, y, src.getRGB(x / factor, y / factor));
			}
		}
		return out;
	}

	static void write(BufferedImage img, File file) throws Exception {
		file.getParentFile().mkdirs();
		ImageIO.write(img, "png", file);
	}
}
