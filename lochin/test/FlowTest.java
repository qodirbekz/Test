import java.awt.image.BufferedImage;
import java.lang.reflect.*;

import javax.microedition.lcdui.*;

/** Last chapter won -> choice -> both endings; shop and saved progress. */
public class FlowTest {
	static void ok(boolean c, String s) {
		if (!c) throw new RuntimeException("FAIL " + s);
		System.out.println("ok " + s);
	}

	public static void main(String[] a) throws Exception {
		Constructor<Graphics> c = Graphics.class.getDeclaredConstructor(BufferedImage.class);
		c.setAccessible(true);
		Displayable.W = 640;
		Displayable.H = 360;
		Graphics g = c.newInstance(new BufferedImage(640, 360, 1));
		for (int e = 1; e < 3; e++) {
			Save.open = 4;
			Save.shards = 100;
			Save.hp = 0;
			View v = new View(new LochinMIDlet());
			v.keyPressed('5');
			v.keyPressed('5');
			ok(v.state == View.STORY && v.chapter == 4, "continue opens chapter 5");
			v.keyPressed('*');
			for (int i = 0; i < 75; i++) v.tick();
			v.w.shards = 50;
			v.w.won = true;
			for (int i = 0; i < 90; i++) v.tick();
			v.paint(g);
			ok(v.state == View.STORY && Save.shards == 150, "win pays the shards");
			v.keyPressed('*');
			ok(v.state == View.CHOICE, "choice");
			v.paint(g);
			if (e == 2) v.keyPressed('8');
			v.keyPressed('5');
			int n = 0;
			while (v.state == View.STORY && n++ < 40) { for (int i = 0; i < 100; i++) v.tick(); v.paint(g); v.keyPressed('5'); }
			for (int i = 0; i < 20; i++) v.tick();
			v.paint(g);
			ok(v.state == View.RESULT && Save.ending == e, "ending " + e + " after " + n + " pages");
			v.keyPressed('5');
			ok(v.state == View.TITLE, "back to the title");
			v.go(View.SHOP);
			int h = Save.hp;
			v.keyPressed('5');
			ok(Save.hp == h + 1, "upgrade bought, left " + Save.shards);
			for (int i = 0; i < 3; i++) v.keyPressed('8');
			v.keyPressed('5');
			int sh = Save.shards, hp = Save.hp;
			Save.shards = Save.hp = Save.open = 0;
			Save.load();
			ok(Save.shards == sh && Save.hp == hp && Save.open == 4 && Save.ending == e, "progress survives a restart");
		}
		System.out.println("PASS");
	}
}
