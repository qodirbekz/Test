import java.awt.image.BufferedImage;
import java.lang.reflect.*;

import javax.microedition.lcdui.*;

/** Two fingers on the screen: run right with one, jump, hold LINE and swing with the other. */
public class TouchTest {
	static View v;

	static void ptr(String id, int kind, int x, int y) {
		System.setProperty("com.nokia.pointer.number", id);
		if (kind == 0) v.pointerPressed(x, y);
		else if (kind == 1) v.pointerDragged(x, y);
		else v.pointerReleased(x, y);
	}

	static void ok(boolean c, String s) {
		if (!c) throw new RuntimeException("FAIL " + s);
		System.out.println("ok " + s);
	}

	static int[] arr(String n) throws Exception {
		Field f = View.class.getDeclaredField(n);
		f.setAccessible(true);
		return (int[]) f.get(v);
	}

	public static void main(String[] a) throws Exception {
		int W = Displayable.W = Integer.parseInt(a[0]), H = Displayable.H = Integer.parseInt(a[1]);
		Constructor<Graphics> c = Graphics.class.getDeclaredConstructor(BufferedImage.class);
		c.setAccessible(true);
		Graphics g = c.newInstance(new BufferedImage(W, H, 1));
		v = new View(new LochinMIDlet());
		v.paint(g);
		ptr("0", 0, W / 2, H / 2);
		ptr("0", 2, W / 2, H / 2);
		ok(v.state == View.MENU, "tap opens the menu");
		v.paint(g);
		ptr("0", 0, W / 2, arr("itY")[0] + 4);
		ok(v.state == View.STORY, "tap on the first item starts the story");
		v.paint(g);
		ptr("0", 0, W - 10, 8);
		ok(v.state == View.INTRO, "SKIP jumps to the chapter");
		for (int i = 0; i < 80; i++) v.tick();
		v.paint(g);
		ok(v.state == View.PLAY, "play");
		int[] bx = arr("bx"), by = arr("by");
		int m = Math.min(W, H), sx = m / 4, sy = H - m / 4;
		ptr("0", 0, sx, sy);
		ptr("0", 1, sx + m / 8, sy);
		float x0 = v.w.x;
		int f = 0;
		boolean swung = false;
		while (f++ < 1200 && !swung) {
			World w = v.w;
			boolean edge = true;
			for (int i = 0; i < w.ns; i++) if (w.x + 20 > w.sx[i] && w.x + 20 < w.sx[i] + w.sw[i] && w.sy[i] > w.y - 5) edge = false;
			boolean crate = false;
			for (int i = 0; i < w.ns; i++) if (w.sk[i] == 1 && w.sx[i] - w.x > 0 && w.sx[i] - w.x < 26) crate = true;
			if (w.ground && (edge || crate)) { ptr("1", 0, bx[0], by[0]); }
			if (w.ground && f % 9 == 0) { ptr("2", 0, bx[1], by[1]); ptr("2", 2, bx[1], by[1]); }
			v.tick();
			if (!w.ground && w.vy > 0) ptr("1", 2, bx[0], by[0]);
			if (!w.ground && w.vy > -3 && w.target >= 0 && !w.swing) {
				ptr("1", 0, bx[2], by[2]);
				v.tick();
				swung = v.w.swing;
			}
		}
		ok(v.w.x > x0 + 200, "stick runs right: " + (int) (v.w.x - x0));
		ok(swung, "LINE held by the second finger swings while the first still steers");
		for (int i = 0; i < 6; i++) v.tick();
		ok(v.w.swing, "still swinging while held");
		ptr("1", 2, bx[2], by[2]);
		v.tick();
		v.tick();
		ok(!v.w.swing, "letting go releases the line");
		ptr("0", 2, sx, sy);
		ptr("0", 0, W - 8, 6);
		ok(v.state == View.PAUSE, "pause button");
		System.out.println("PASS " + W + "x" + H);
	}
}
