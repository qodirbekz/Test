import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Constructor;

import javax.microedition.lcdui.*;

/** Pictures of the present art, used as sketches for the image prompts. Arg: output directory. */
public class Ref {
	static BufferedImage img;
	static File dir;

	static void canvas(int w, int h, int c) throws Exception {
		img = new BufferedImage(w, h, 1);
		Constructor<Graphics> k = Graphics.class.getDeclaredConstructor(BufferedImage.class);
		k.setAccessible(true);
		Gfx.g = k.newInstance(img);
		Gfx.g.setColor(c);
		Gfx.g.fillRect(0, 0, w, h);
	}

	static void save(String n) throws Exception {
		javax.imageio.ImageIO.write(img, "png", new File(dir, n + ".png"));
	}

	static void size(int w, int h, float z) {
		Gfx.W = w;
		Gfx.H = h;
		Gfx.z = z;
		Gfx.vw = w / z;
		Gfx.vh = h / z;
		Gfx.cx = -w / z / 2;
		Gfx.cy = -h / z + 5;
	}

	public static void main(String[] a) throws Exception {
		dir = new File(a[0]);
		String[] n = {"hero", "thug", "gunner", "heavy", "zulmat", "laylo", "civil", "temur"};
		boolean[] mag = {true, false, false, false, false, true, true, true};
		for (int i = 0; i < 8; i++) {
			size(480, 480, i == Fig.ZULMAT ? 9 : i == Fig.HEAVY ? 10 : 11);
			canvas(480, 480, mag[i] ? 0xFF00FF : 0x00FF00);
			Fig.draw(i, 0, 0, 1, Fig.pose(0.05f, 0.35f, 0.75f, -0.35f, 0.1f, 0.22f, 0.05f, -0.22f, -0.32f, 0), 1, true, 0);
			save(n[i]);
		}
		size(480, 480, 13);
		canvas(480, 480, 0x00FF00);
		Fig.drone(0, -10, 1, 1, 0, false);
		save("drone");
		size(720, 480, 5.6f);
		canvas(720, 480, 0x00FF00);
		Foe f = new Foe(Foe.EAGLE, 0, -22, 0, 0, 1);
		f.dir = 1;
		Fig.eagle(f, 0);
		save("eagle");
		for (int s = 0; s <= 10; s++) {
			Gfx.W = 960;
			Gfx.H = 540;
			Gfx.z = 540 / 160f;
			Gfx.vw = 960 / Gfx.z;
			Gfx.vh = 160;
			Gfx.cx = -Gfx.vw / 2;
			Gfx.cy = 0;
			canvas(960, 540, 0);
			Story.scene(s, 40);
			save("scene" + s);
		}
		// a clean game picture: the hero on the line, no HUD
		Displayable.W = 1600;
		Displayable.H = 700;
		Gfx.size(1600, 700);
		canvas(1600, 700, 0);
		World w = new World(1, 7, 1, 190);
		Bot b = new Bot(w, 1);
		int hold = 0;
		for (int t = 0; t < 3000; t++) {
			b.think();
			w.step();
			w.hp = 7;
			hold = w.swing ? hold + 1 : 0;
			Gfx.cx = w.x - Gfx.vw * 0.42f;
			Gfx.cy = w.y - Gfx.vh * 0.5f;
			if (hold >= 1) Draw.hero(w); // lets the pose settle
			if (hold == 11 && w.vy < 1 && w.x > 1500) break;
		}
		if (Gfx.cy + Gfx.vh > 14) Gfx.cy = 14 - Gfx.vh;
		Draw.prepare(1, 3);
		for (int i = 0; i < 6; i++) w.fl[i] = 0;
		Draw.world(w);
		save("game"); // the page uses it as game.jpg
	}
}
