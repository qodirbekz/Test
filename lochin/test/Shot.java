import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Constructor;

import javax.microedition.lcdui.*;

/** Plays the real game screen through key events and saves pictures. Args: w h outdir jobs... */
public class Shot {
	static View v;
	static BufferedImage img;
	static Graphics g;
	static File dir;
	static boolean L, R, U, N;

	static boolean touch;

	static void snap(String n) throws Exception {
		v.showTouch = touch;
		v.paint(g);
		javax.imageio.ImageIO.write(img, "png", new File(dir, n + ".png"));
	}

	static void key(boolean want, boolean have, int k) {
		if (want && !have) v.keyPressed(k);
		if (!want && have) v.keyReleased(k);
	}

	static void drive(Bot b) {
		World w = v.w;
		b.think();
		boolean jh = w.jumpHit, hh = w.hitHit, lh = w.lineHit;
		if (jh && U) { v.keyReleased('2'); U = false; }
		boolean u = w.jumpHeld || jh;
		key(w.left, L, '4'); L = w.left;
		key(w.right, R, '6'); R = w.right;
		key(u, U, '2'); U = u;
		if (lh && N) { v.keyReleased('0'); N = false; }
		key(w.lineHeld, N, '0'); N = w.lineHeld;
		if (hh) { v.keyPressed('5'); v.keyReleased('5'); }
	}

	public static void main(String[] a) throws Exception {
		Displayable.W = Integer.parseInt(a[0]);
		Displayable.H = Integer.parseInt(a[1]);
		dir = new File(a[2]);
		dir.mkdirs();
		img = new BufferedImage(Displayable.W, Displayable.H, 1);
		Constructor<Graphics> c = Graphics.class.getDeclaredConstructor(BufferedImage.class);
		c.setAccessible(true);
		g = c.newInstance(img);
		v = new View(new LochinMIDlet());
		for (int i = 3; i < a.length; i++) {
			String[] p = a[i].split(":");
			if (p[0].equals("touch")) touch = true;
			else if (p[0].equals("menu")) {
				for (int k = 0; k < 40; k++) v.tick();
				snap("title");
				v.keyPressed('5');
				v.tick();
				snap("menu");
				int[] st = {View.CHAPTERS, View.SHOP, View.HELP, View.OPTIONS, View.CHOICE};
				for (int s : st) { v.go(s); snap("menu" + s); }
			} else if (p[0].equals("scenes")) {
				for (int s = 0; s <= 10; s++) {
					java.lang.reflect.Method m = View.class.getDeclaredMethod("story", String[].class, int.class);
					m.setAccessible(true);
					String[][] all = {Story.BEFORE[0], Story.BEFORE[1], Story.BEFORE[2], Story.BEFORE[3], Story.BEFORE[4], Story.END_B, Story.END_A};
					String pg = null;
					for (String[] x : all) for (String y : x) if (pg == null && y.startsWith(s + "|")) pg = y;
					m.invoke(v, new String[] {pg}, 3);
					for (int k = 0; k < 110; k++) v.tick();
					snap("scene" + s);
				}
			} else if (p[0].equals("play")) { // play:chapter:frame,frame,...
				int ch = Integer.parseInt(p[1]);
				Save.open = 4;
				Save.hp = 2;
				v.go(View.CHAPTERS);
				for (int k = 0; k < 10; k++) v.keyPressed('8');
				v.go(View.CHAPTERS);
				while (true) { // move the selection to the chapter
					java.lang.reflect.Field f = View.class.getDeclaredField("sel");
					f.setAccessible(true);
					if (f.getInt(v) == ch) break;
					v.keyPressed('8');
				}
				v.keyPressed('5');
				v.keyPressed('*');
				if (v.state != View.INTRO) throw new RuntimeException("state " + v.state);
				for (int k = 0; k < 30; k++) v.tick();
				snap("ch" + ch + "_intro");
				while (v.state == View.INTRO) v.tick();
				L = R = U = N = false;
				Bot b = new Bot(v.w, 1);
				String want = "," + p[2] + ",";
				int f = 0;
				int retry = 0;
				int[] seen = new int[12];
				while (v.state == View.PLAY && f < 12000) {
					drive(b);
					v.tick();
					f++;
					if (v.state == View.OVER) { if (f < 11000) snap("over"); v.keyPressed('5'); L = R = U = N = false; retry++; }
					if (want.contains("," + f + ",")) snap(String.format("ch%d_%05d", ch, f));
					World w = v.w;
					if (w.locked && w.boss.st < 12 && w.boss.t == 16 && seen[w.boss.st]++ == 0) snap("ch" + ch + "_boss" + w.boss.st);
				}
				snap("ch" + ch + "_end");
				System.out.println("ch" + ch + " state " + v.state + " after " + f + " frames, won " + v.w.won + ", retries " + retry);
			}
		}
	}
}
