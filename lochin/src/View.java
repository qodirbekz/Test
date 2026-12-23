import java.util.Vector;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Screen, main loop, keys, touch, menus and HUD. */
final class View extends Canvas implements Runnable {
	static final int TITLE = 0, MENU = 1, CHAPTERS = 2, SHOP = 3, HELP = 4, STORY = 5, INTRO = 6, PLAY = 7, PAUSE = 8, OVER = 9,
			RESULT = 10, CHOICE = 11, OPTIONS = 12;
	private final LochinMIDlet mid;
	private volatile boolean run = true;
	int state = TITLE, t, sel, back = MENU;
	World w;
	int chapter;

	// story player
	private String[] pages;
	private int page, after; // after: 0 start chapter, 1 result, 2 choice, 3 the end
	private String who, text;
	private int scene;
	private Vector lines;

	// menu
	private String[] items = {};
	private final int[] itY = new int[12];
	private int itX, itW, itH;

	private int lastShown = -1, resShards, fadeIn;

	View(LochinMIDlet m) {
		mid = m;
		setFullScreenMode(true);
		Gfx.size(getWidth(), getHeight());
		go(TITLE);
	}

	// ------------------------------------------------------------------
	// Loop
	// ------------------------------------------------------------------
	public void run() {
		Snd.init();
		Snd.tune(0);
		long next = System.currentTimeMillis();
		while (run) {
			long now = System.currentTimeMillis();
			int n = 0;
			while (next <= now && n < 3) { // always 30 game steps per second
				tick();
				next += 33;
				n++;
			}
			if (next < now) next = now;
			if (n > 0) {
				repaint();
				serviceRepaints();
			}
			long left = next - System.currentTimeMillis();
			try {
				Thread.sleep(left > 1 ? left : 1);
			} catch (InterruptedException e) {
				// go on
			}
		}
	}

	void quit() {
		run = false;
		Save.store();
		Snd.quit();
	}

	void pause() {
		if (state == PLAY && w != null && !w.won) go(PAUSE);
	}

	protected void hideNotify() {
		pause();
		Snd.tune(-1);
	}

	protected void showNotify() {
		Snd.tune(state == PLAY || state == PAUSE ? w != null && w.locked ? 2 : 1 : 0);
	}

	protected void sizeChanged(int a, int b) {
		if (a > 0 && b > 0) Gfx.size(a, b);
	}

	void go(int s) {
		state = s;
		t = 0;
		sel = 0;
		clearInput();
		if (s == MENU) {
			items = new String[] {Save.open == 0 ? "O'YINNI BOSHLASH" : "DAVOM ETISH", "BOBLAR", "KUCH OSHIRISH", "SOZLAMALAR", "YORDAM", "CHIQISH"};
		} else if (s == CHAPTERS) {
			items = new String[6];
			for (int i = 0; i < 5; i++) items[i] = i <= Save.open ? i + 1 + ". " + Story.NAME[i] : i + 1 + ". ???";
			items[5] = "ORQAGA";
			sel = Save.open < 5 ? Save.open : 0;
		} else if (s == SHOP) {
			shop();
		} else if (s == OPTIONS) {
			options();
		} else if (s == PAUSE) {
			items = new String[] {"DAVOM ETISH", "OVOZ: " + (Snd.sfx ? "HA" : "YO'Q"), "MUSIQA: " + (Snd.music ? "HA" : "YO'Q"), "MENYUGA CHIQISH"};
		} else if (s == OVER) {
			items = new String[] {"QAYTA URINISH", "MENYUGA CHIQISH"};
		} else if (s == CHOICE) {
			items = new String[] {"O'ZAKNI QAYTARISH", "O'ZAKNI SINDIRISH"};
		} else {
			items = new String[0];
		}
		if (s == TITLE || s == MENU) Snd.tune(0);
	}

	private void options() {
		items = new String[] {"OVOZ: " + (Snd.sfx ? "HA" : "YO'Q"), "MUSIQA: " + (Snd.music ? "HA" : "YO'Q"), "ORQAGA"};
	}

	private static final int[] COST_HP = {80, 160, 280}, COST_D = {150, 320}, COST_L = {90, 200};

	private void shop() {
		items = new String[] {row("YURAK", Save.hp, COST_HP), row("ZARBA", Save.dmg, COST_D), row("NUR-ARQON", Save.line, COST_L), "ORQAGA"};
	}

	private static String row(String n, int lv, int[] c) {
		return n + " " + lv + "/" + c.length + (lv < c.length ? " - " + c[lv] : " - MAX");
	}

	private boolean buy(int lv, int[] c) {
		if (lv < c.length && Save.shards >= c[lv]) {
			Save.shards -= c[lv];
			Snd.play(Snd.POWER);
			return true;
		}
		Snd.play(Snd.BLOCK);
		return false;
	}

	private void story(String[] p, int next) {
		pages = p;
		after = next;
		page = -1;
		go(STORY);
		turn();
	}

	private void turn() {
		page++;
		t = 0;
		if (page >= pages.length) {
			if (after == 0) {
				w = new World(chapter, 5 + Save.hp, 1 + Save.dmg, 190 + Save.line * 22);
				Gfx.cx = w.x - Gfx.vw / 2;
				Gfx.cy = w.y - Gfx.vh * 0.6f;
				Draw.prepare(chapter, chapter);
				go(INTRO);
				Snd.tune(1);
			} else if (after == 1) {
				go(RESULT);
			} else if (after == 2) {
				go(CHOICE);
			} else {
				Save.store();
				go(RESULT);
			}
			return;
		}
		String s = pages[page];
		int a = s.indexOf('|'), b = s.indexOf('|', a + 1);
		scene = Integer.parseInt(s.substring(0, a));
		who = s.substring(a + 1, b);
		text = s.substring(b + 1);
		lines = null;
	}

	private void start(int ch) {
		chapter = ch;
		story(Story.BEFORE[ch], 0);
	}

	/** One game step. */
	void tick() {
		t++;
		if (state == PLAY) {
			w.left = kL || stick < 0;
			w.right = kR || stick > 0;
			w.up = kU;
			w.down = kD || stickDown;
			w.jumpHeld = kU || down[JUMP];
			w.lineHeld = kLine || down[LINE];
			w.jumpHit = eJump;
			w.hitHit = eHit;
			w.lineHit = eLine;
			eJump = eHit = eLine = false;
			boolean was = w.locked;
			w.step();
			if (w.locked && !was) Snd.tune(2);
			if (!w.locked && was) Snd.tune(1);
			camera(0.14f);
			if (w.hint >= 0 && w.hintT > 0 && lastShown != w.hint * 1000 + w.ch) {
				lastShown = w.hint * 1000 + w.ch;
				hintLines = null;
			}
			if (w.over) go(OVER);
			if (w.won && w.wonT > 75) {
				resShards = w.shards;
				Save.shards += w.shards;
				if (Save.open < chapter + 1) Save.open = chapter + 1;
				if (Save.open > 4) Save.open = 4;
				Save.store();
				Snd.tune(0);
				story(Story.AFTER[chapter], chapter == 4 ? 2 : 1);
			}
		} else if (state == INTRO) {
			camera(0.2f);
			w.time++;
			if (t > 70) go(PLAY);
		}
	}

	private void camera(float k) {
		float gx = w.x + w.dir * Gfx.vw * 0.09f + World.clamp(w.vx * 7, -50, 50) - Gfx.vw / 2;
		boolean tall = Gfx.H > Gfx.W;
		float gy = w.y - Gfx.vh * (w.ground ? tall ? 0.5f : 0.62f : tall ? 0.42f : 0.46f); // in the air show what is below
		if (w.locked) {
			float mid = (w.arena0 + w.arena1) / 2 - Gfx.vw / 2, sp = (w.arena1 - w.arena0 + 40 - Gfx.vw) / 2;
			gx = sp > 0 ? World.clamp(gx, mid - sp, mid + sp) : mid;
			gy = Math.min(gy, w.boss.home - Gfx.vh * 0.76f);
		}
		float low = tall && showTouch ? Gfx.vh * 0.24f : 14; // keep the hero above the buttons
		if (gy + Gfx.vh > low) gy = low - Gfx.vh;
		Gfx.cx += (gx - Gfx.cx) * k;
		Gfx.cy += (gy - Gfx.cy) * k * 0.9f;
	}

	// ------------------------------------------------------------------
	// Painting
	// ------------------------------------------------------------------
	protected void paint(Graphics g) {
		Gfx.g = g;
		int W = getWidth(), H = getHeight();
		if (W != Gfx.W || H != Gfx.H) Gfx.size(W, H);
		g.setClip(0, 0, W, H);
		int s = Gfx.ts;
		if (state == PLAY || state == PAUSE || state == OVER || state == INTRO) {
			Draw.prepare(chapter, chapter);
			float ox = Gfx.cx, oy = Gfx.cy;
			if (w.shake > 0 && state == PLAY) {
				Gfx.cx += (w.time & 1) == 0 ? w.shake * 0.4f : -w.shake * 0.4f;
				Gfx.cy += (w.time & 2) == 0 ? w.shake * 0.3f : -w.shake * 0.3f;
			}
			Draw.world(w);
			Gfx.cx = ox;
			Gfx.cy = oy;
			if (w.fade > 0) Gfx.shade(0, 0, W, H, 0xB0000000);
			if (w.flash > 0) border(0xFF3A4A);
			if (state == PLAY) {
				hud(W, H, s);
				if (showTouch) controls(s);
			}
			if (state == INTRO) {
				Gfx.shade(0, H / 2 - 24 * s, W, 48 * s, 0xB0050812);
				Gfx.textS(chapter + 1 + "-BOB", W / 2, H / 2 - 18 * s, s, 0xFFB84A, 1);
				Gfx.textS(Story.NAME[chapter], W / 2, H / 2 - 6 * s, fit(Story.NAME[chapter], W - 10 * s, s * 2), 0xFFFFFF, 1);
				Gfx.textS("Maqsad: " + Story.GOAL[chapter], W / 2, H / 2 + 13 * s, fit("Maqsad: " + Story.GOAL[chapter], W - 8, s), 0x7FF6FF, 1);
			}
			if (state == PAUSE || state == OVER) {
				Gfx.shade(0, 0, W, H, 0xB0050812);
				Gfx.textS(state == PAUSE ? "PAUZA" : "YIQILDING...", W / 2, H / 6, s * 2, state == PAUSE ? 0xFFFFFF : 0xFF6A6A, 1);
				list(W, H, s, H * 2 / 5);
			}
			return;
		}
		if (state == STORY) {
			cutscene(W, H, s);
			return;
		}
		// menus share the title picture
		float z = Gfx.z, vw = Gfx.vw, vh = Gfx.vh;
		boolean side = state == TITLE && W > H;
		Story.heroX = side ? -Gfx.W * 160f / Gfx.H * 0.24f : -4;
		picture(state == CHOICE ? 8 : 4, t);
		Story.heroX = -4;
		Gfx.z = z;
		Gfx.vw = vw;
		Gfx.vh = vh;
		if (state == TITLE) {
			title(W, H, s);
		} else {
			Gfx.shade(0, 0, W, H, 0x90050812);
			if (state == MENU) {
				logo(W, H / 9, s * 2);
				list(W, H, s, H * 3 / 10);
			} else if (state == CHAPTERS) {
				head("BOBLAR", W, H, s);
				list(W, H, s, H / 4);
			} else if (state == OPTIONS) {
				head("SOZLAMALAR", W, H, s);
				list(W, H, s, H / 3);
			} else if (state == SHOP) {
				head("KUCH OSHIRISH", W, H, s);
				Gfx.textS("Nur parchalari: " + Save.shards, W / 2, H / 4, s, 0x7FF6FF, 1);
				list(W, H, s, H * 3 / 8);
			} else if (state == CHOICE) {
				head("TANLOV SENIKI", W, H, s);
				Gfx.textS("Shaharga nur kerakmi yoki tushlar?", W / 2, H / 4, fit("Shaharga nur kerakmi yoki tushlar?", W - 8, s), 0xE8C8FF, 1);
				list(W, H, s, H / 2);
			} else if (state == HELP) {
				help(W, H, s);
			} else if (state == RESULT) {
				result(W, H, s);
			}
		}
	}

	private static int fit(String x, int w, int s) {
		while (s > 1 && Gfx.textW(x, s) > w) s--;
		return s;
	}

	private void border(int c) {
		Gfx.g.setColor(c);
		int b = 3 * Gfx.ts;
		Gfx.g.fillRect(0, 0, Gfx.W, b);
		Gfx.g.fillRect(0, Gfx.H - b, Gfx.W, b);
		Gfx.g.fillRect(0, 0, b, Gfx.H);
		Gfx.g.fillRect(Gfx.W - b, 0, b, Gfx.H);
	}

	private void picture(int id, int time) {
		Gfx.z = Gfx.H / 160f;
		if (Gfx.W / Gfx.z < 130) Gfx.z = Gfx.W / 130f;
		Gfx.vw = Gfx.W / Gfx.z;
		Gfx.vh = Gfx.H / Gfx.z;
		float cx = Gfx.cx, cy = Gfx.cy;
		Gfx.cx = -Gfx.vw / 2;
		Gfx.cy = Gfx.vh > 165 ? -(Gfx.vh - 160) * 0.35f : 0;
		Story.scene(id, time);
		Gfx.cx = cx;
		Gfx.cy = cy;
	}

	private void logo(int W, int y, int s) {
		s = fit("TUNGI LOCHIN", W - 8 * Gfx.ts, s);
		word("TUNGI LOCHIN", W / 2, y, s);
	}

	private void word(String x, int cx, int y, int s) {
		Gfx.text(x, cx + s, y + s, s, 0x0A3A48, 1);
		Gfx.text(x, cx, y, s, 0xFFFFFF, 1);
		int w0 = Gfx.textW(x, s);
		Gfx.g.setColor(0x35E8D8);
		Gfx.g.fillRect(cx - w0 / 2, y + 9 * s, w0, s);
	}

	private void title(int W, int H, int s) {
		int y;
		if (W > H) { // hero on the left, name on the right
			int cx = W * 68 / 100, q = fit("LOCHIN", W * 56 / 100, s * 5);
			Gfx.text("TUNGI", cx + q, H / 8 + q, q, 0x0A3A48, 1);
			Gfx.text("TUNGI", cx, H / 8, q, 0xFFB84A, 1);
			word("LOCHIN", cx, H / 8 + 10 * q, q);
			Gfx.textS("Nurobod qissasi", cx, H / 8 + 23 * q, s, 0xC8FBFF, 1);
		} else {
			int q = fit("LOCHIN", W - 20 * s, s * 6);
			Gfx.text("TUNGI", W / 2 + q, H / 14 + q, q, 0x0A3A48, 1);
			Gfx.text("TUNGI", W / 2, H / 14, q, 0xFFB84A, 1);
			word("LOCHIN", W / 2, H / 14 + 10 * q, q);
		}
		String a = "Ekranga teging yoki tugma bosing";
		if ((t / 15 & 1) == 0) Gfx.textS(a, W / 2, H - 16 * s, fit(a, W - 8, s), 0xFFFFFF, 1);
	}

	private void head(String x, int W, int H, int s) {
		Gfx.textS(x, W / 2, H / 10, fit(x, W - 8, s * 2), 0xFFB84A, 1);
	}

	private void list(int W, int H, int s, int y) {
		itH = 15 * s;
		int room = (H - y - 4 * s) / (items.length > 0 ? items.length : 1);
		if (itH > room) itH = room;
		if (room > itH + 4 * s) itH += 3 * s;
		int mw = 0;
		for (int i = 0; i < items.length; i++) mw = Math.max(mw, Gfx.textW(items[i], s));
		itW = Math.min(W - 6 * s, mw + 22 * s);
		itX = (W - itW) / 2;
		for (int i = 0; i < items.length; i++) {
			itY[i] = y + i * itH;
			boolean on = i == sel;
			Gfx.g.setColor(on ? 0x1A6A78 : 0x10182C);
			Gfx.g.fillRect(itX, itY[i], itW, itH - 2 * s);
			Gfx.g.setColor(on ? 0x35E8D8 : 0x24365A);
			Gfx.g.fillRect(itX, itY[i], 2 * s, itH - 2 * s);
			boolean locked = items[i].endsWith("???");
			Gfx.text(items[i], W / 2, itY[i] + (itH - 9 * s) / 2, fit(items[i], itW - 8 * s, s), locked ? 0x5A6478 : on ? 0xFFFFFF : 0xB8C4DC, 1);
		}
	}

	private static final String[] HELP_T = {
			"Yurish: chap ekrandagi stik yoki 4 / 6",
			"JUMP: sakrash (2). Uzoqroq bossang, balandroq.",
			"LINE: nur-arqon (0, 1 yoki 3). Havoda bosib tur - uchasan, qo'yib yubor - otilasan.",
			"LINE yerda: dushmanni o'zingga tortadi.",
			"HIT: zarba (5). O'qni ham qaytaradi.",
			"Devor: devor tomonga bosib tur - tirmashasan. JUMP - devordan sakrash.",
			"Pauza: II yoki *"};

	private void help(int W, int H, int s) {
		head("YORDAM", W, H, s);
		int y = H / 10 + 24 * s, f = s;
		while (f > 1 && helpH(W, f) > H - y - 8 * s) f--;
		for (int i = 0; i < HELP_T.length; i++) {
			Vector v = Gfx.wrap(HELP_T[i], W - 16 * f, f);
			for (int k = 0; k < v.size(); k++) {
				Gfx.textS((String) v.elementAt(k), 8 * f, y, f, k == 0 && i % 2 == 0 ? 0xFFFFFF : 0xD8E0F0, 0);
				y += 10 * f;
			}
			y += 3 * f;
		}
	}

	private static int helpH(int W, int f) {
		int h = 0;
		for (int i = 0; i < HELP_T.length; i++) h += Gfx.wrap(HELP_T[i], W - 16 * f, f).size() * 10 * f + 3 * f;
		return h;
	}

	private void result(int W, int H, int s) {
		boolean end = after == 3;
		head(end ? "O'YIN TUGADI" : chapter + 1 + "-BOB YAKUNLANDI", W, H, s);
		int y = H / 3;
		if (!end) {
			int n = t * 4 < resShards ? t * 4 : resShards;
			Gfx.textS("Yig'ilgan nur: " + n, W / 2, y, s, 0x7FF6FF, 1);
			Gfx.textS("Yengilgan dushman: " + w.kills, W / 2, y + 14 * s, s, 0xFFFFFF, 1);
			int f = w.nsh;
			int g = 0;
			for (int i = 0; i < f; i++) if (w.got[i]) g++;
			int stars = 1 + (g * 100 > f * 55 ? 1 : 0) + (g * 100 > f * 85 ? 1 : 0);
			for (int i = 0; i < 3; i++) {
				int x = W / 2 + (i - 1) * 22 * s, yy = y + 42 * s, q = 8 * s;
				Gfx.g.setColor(i < stars && t > 20 + i * 10 ? 0xFFC24A : 0x24304A);
				Gfx.g.fillTriangle(x, yy - q, x + q * 2 / 3, yy, x - q * 2 / 3, yy);
				Gfx.g.fillTriangle(x, yy + q, x + q * 2 / 3, yy, x - q * 2 / 3, yy);
			}
			Gfx.textS("Kuch oshirishni unutma!", W / 2, y + 60 * s, s, 0xFFB84A, 1);
		} else {
			Gfx.textS(Save.ending == 1 ? "YAKUN: NUR" : "YAKUN: TUSH", W / 2, y, s * 2, 0x7FF6FF, 1);
			String q = "Boshqa yakunni ko'rish uchun 5-bobni qayta o'yna";
			Vector v = Gfx.wrap(q, W - 20 * s, s);
			for (int i = 0; i < v.size(); i++) Gfx.textS((String) v.elementAt(i), W / 2, y + (30 + i * 11) * s, s, 0xD8E0F0, 1);
		}
		if ((t / 15 & 1) == 0) Gfx.textS("Davom etish: teging", W / 2, H - 16 * s, s, 0xFFFFFF, 1);
	}

	private void cutscene(int W, int H, int s) {
		float z = Gfx.z, vw = Gfx.vw, vh = Gfx.vh;
		picture(scene, t);
		Gfx.z = z;
		Gfx.vw = vw;
		Gfx.vh = vh;
		int bh = 50 * s;
		if (lines == null) lines = Gfx.wrap(text, W - 20 * s, s);
		if (lines.size() * 11 * s + 20 * s > bh) bh = lines.size() * 11 * s + 20 * s;
		int y = H - bh;
		Gfx.shade(0, y, W, bh, 0xD0060A16);
		Gfx.g.setColor(0x35E8D8);
		Gfx.g.fillRect(0, y, W, s);
		int ty = y + 7 * s;
		if (who.length() > 0) {
			int nw = Gfx.textW(who, s) + 10 * s;
			int c = who.equals("ZULMAT") ? 0xB02A4E : who.equals("LAYLO") ? 0x1F88A8 : 0xC07A18;
			Gfx.g.setColor(c);
			Gfx.g.fillRect(8 * s, y - 7 * s, nw, 13 * s);
			Gfx.text(who, 13 * s, y - 4 * s, s, 0xFFFFFF, 0);
			ty = y + 11 * s;
		}
		int left = t * 2;
		for (int i = 0; i < lines.size() && left > 0; i++) {
			String l = (String) lines.elementAt(i);
			Gfx.text(left < l.length() ? l.substring(0, left) : l, 10 * s, ty + i * 11 * s, s, 0xF0F4FF, 0);
			left -= l.length();
		}
		if (left > 0 && (t / 10 & 1) == 0) Gfx.g.setColor(0xFFB84A);
		else Gfx.g.setColor(0x060A16);
		int ax = W - 10 * s, ay = H - 7 * s;
		if (left > 0) Gfx.g.fillTriangle(ax - 4 * s, ay - 3 * s, ax + 4 * s, ay - 3 * s, ax, ay + 2 * s);
		Gfx.textS("SKIP", W - 6 * s, 6 * s, s, 0xB8C4DC, 2);
	}

	private Vector hintLines;
	private int hintFor;

	private void hud(int W, int H, int s) {
		float z = Gfx.z, cx = Gfx.cx, cy = Gfx.cy;
		Gfx.z = s;
		Gfx.cx = Gfx.cy = 0;
		for (int i = 0; i < w.maxHp; i++) {
			if (i < w.hp) Draw.heart(8 + i * 11, 8, 4.4f);
			else Gfx.circ(8 + i * 11, 8, 2.4f, 0x3A2430);
		}
		Gfx.quad(8, 17, 11, 22, 8, 27, 5, 22, 0x2FC8E8);
		Gfx.z = z;
		Gfx.cx = cx;
		Gfx.cy = cy;
		Gfx.textS("" + w.shards, 15 * s, 18 * s, s, 0xC8FBFF, 0);
		int n = w.left();
		if (w.no > 0) Gfx.textS((w.ch == 1 ? "Asirlar: " : "Generator: ") + (w.no - n) + "/" + w.no, 5 * s, 31 * s, s, n == 0 ? 0x7FF6A0 : 0xFFB84A, 0);
		if (w.combo > 2) Gfx.textS("x" + w.combo, W - 8 * s, 26 * s, s * 2, 0xFFB84A, 2);
		// pause button
		int b = 20 * s;
		Gfx.g.setColor(0xB8C4DC);
		Gfx.g.fillRect(W - b + 5 * s, 6 * s, 3 * s, 10 * s);
		Gfx.g.fillRect(W - b + 11 * s, 6 * s, 3 * s, 10 * s);
		// direction to the goal
		if (!w.locked && !w.won) {
			float gx = w.goalX();
			int d = gx > Gfx.cx + Gfx.vw - 20 ? 1 : gx < Gfx.cx + 20 ? -1 : 0;
			if (d != 0) {
				int m = ((int) World.abs(gx - w.x)) / 20;
				int x = d > 0 ? W - 8 * s : 8 * s, y = H * 2 / 5 - (showTouch ? H / 8 : 0);
				int o = (w.time / 5 & 3) * s * d;
				Gfx.g.setColor(0x35E8D8);
				Gfx.g.fillTriangle(x + o, y, x + o - d * 8 * s, y - 6 * s, x + o - d * 8 * s, y + 6 * s);
				Gfx.textS(m + "m", x - d * 2 * s, y + 9 * s, s, 0xC8FBFF, d > 0 ? 2 : 0);
			}
		}
		if (w.locked) { // boss bar
			String nm = w.boss.type == Foe.EAGLE ? "TEMIR BURGUT" : "GENERAL ZULMAT";
			int bw = W / 2, x = (W - bw) / 2, y = 16 * s;
			Gfx.textS(nm, W / 2, y - 10 * s, s, 0xFFFFFF, 1);
			Gfx.g.setColor(0x1A0A14);
			Gfx.g.fillRect(x - s, y - s, bw + 2 * s, 7 * s);
			Gfx.g.setColor(0xFF3A5A);
			Gfx.g.fillRect(x, y, bw * w.boss.hp / w.boss.max, 5 * s);
		}
		if (w.hintT > 0) {
			String x = Story.hint(w.ch, w.hint, n);
			int tw = Math.min(W - 24 * s, 250 * s);
			if (W > H && !w.locked) tw = Math.min(tw, W - (w.maxHp * 11 + 34) * s);
			if (hintLines == null || hintFor != w.hint * 100 + n) {
				hintLines = Gfx.wrap(x, tw - 12 * s, s);
				hintFor = w.hint * 100 + n;
			}
			int hh = hintLines.size() * 10 * s + 8 * s, hy = (w.locked ? 26 : W > H ? 6 : 42) * s;
			int hx = (W - tw) / 2, clear = (w.maxHp * 11 + 8) * s;
			if (W > H && !w.locked) { // between the hearts and the pause button
				if (hx < clear) hx = clear;
				if (hx + tw > W - 26 * s) tw = W - 26 * s - hx;
			}
			Gfx.shade(hx, hy, tw, hh, 0xC0081020);
			Gfx.g.setColor(x.startsWith("ZULMAT") ? 0xFF4A6A : x.startsWith("TEMUR") ? 0xFFB84A : 0x35E8D8);
			Gfx.g.fillRect(hx, hy, 2 * s, hh);
			for (int i = 0; i < hintLines.size(); i++) {
				Gfx.text((String) hintLines.elementAt(i), hx + 7 * s, hy + 5 * s + i * 10 * s, s, 0xF0F4FF, 0);
			}
		}
	}

	// ------------------------------------------------------------------
	// Touch
	// ------------------------------------------------------------------
	private static final int JUMP = 0, HIT = 1, LINE = 2;
	private static final String[] LABEL = {"JUMP", "HIT", "LINE"};
	private static final int[] COLOR = {0x3C8CFF, 0xFF5A4A, 0x35E8D8};
	private final int[] bx = new int[3], by = new int[3], br = new int[3];
	private final boolean[] down = new boolean[3];
	private int laidW, laidH, joyR, jx, jy, kx, ky, joyP = -1;
	private int stick;
	boolean showTouch = hasPointerEvents();
	private boolean stickDown;
	private final Image[] bi = new Image[3], bo = new Image[3];
	private Image joyI, knobI;
	private final int[] role = new int[10]; // 0 none, 1 stick, 2.. button + 2

	private void lay() {
		if (laidW == Gfx.W && laidH == Gfx.H) return;
		laidW = Gfx.W;
		laidH = Gfx.H;
		int m = Math.min(laidW, laidH), W = laidW, H = laidH;
		boolean wide = W > H;
		br[LINE] = m * 13 / 100;
		br[JUMP] = m * (wide ? 12 : 11) / 100;
		br[HIT] = m * (wide ? 11 : 10) / 100;
		bx[LINE] = W - m * 17 / 100;
		by[LINE] = H - m * 19 / 100;
		bx[JUMP] = W - m * 45 / 100;
		by[JUMP] = H - m * 14 / 100;
		bx[HIT] = W - m * (wide ? 40 : 41) / 100;
		by[HIT] = H - m * 41 / 100;
		joyR = m * 17 / 100;
		home();
		for (int i = 0; i < 3; i++) {
			bi[i] = Gfx.disc(br[i], COLOR[i], 0x48, 0xB0, false);
			bo[i] = Gfx.disc(br[i], COLOR[i], 0xB0, 0xFF, false);
		}
		joyI = Gfx.disc(joyR, 0xFFFFFF, 0x20, 0x70, false);
		knobI = Gfx.disc(joyR * 45 / 100, 0xFFFFFF, 0x80, 0xD0, false);
	}

	private void home() {
		int m = Math.min(laidW, laidH);
		kx = jx = m * 25 / 100;
		ky = jy = laidH - m * 24 / 100;
	}

	private void controls(int s) {
		lay();
		Graphics g = Gfx.g;
		g.drawImage(joyI, jx - joyR, jy - joyR, 20);
		int k = knobI.getWidth() / 2, dx = kx - jx, dy = ky - jy;
		dx = dx > joyR ? joyR : dx < -joyR ? -joyR : dx;
		dy = dy > joyR ? joyR : dy < -joyR ? -joyR : dy;
		g.setColor(0xD8E0F0);
		int q = joyR / 6;
		g.fillTriangle(jx - joyR + q, jy, jx - joyR + 2 * q, jy - q, jx - joyR + 2 * q, jy + q);
		g.fillTriangle(jx + joyR - q, jy, jx + joyR - 2 * q, jy - q, jx + joyR - 2 * q, jy + q);
		g.drawImage(knobI, jx + dx - k, jy + dy - k, 20);
		for (int i = 0; i < 3; i++) {
			g.drawImage(down[i] ? bo[i] : bi[i], bx[i] - br[i], by[i] - br[i], 20);
			Gfx.textS(LABEL[i], bx[i], by[i] - 3 * s, s, 0xFFFFFF, 1);
		}
	}

	private static int pointer() {
		int p = 0;
		try {
			String v = System.getProperty("com.nokia.pointer.number");
			if (v != null) p = Integer.parseInt(v);
		} catch (Throwable e) {
			p = 0;
		}
		return p < 0 || p > 9 ? 0 : p;
	}

	protected void pointerPressed(int x, int y) {
		showTouch = true;
		if (state != PLAY) {
			tap(x, y);
			return;
		}
		int p = pointer();
		if (role[p] != 0) up(p);
		lay();
		int s = Gfx.ts;
		if (x > Gfx.W - 26 * s && y < 24 * s) {
			go(PAUSE);
			return;
		}
		int best = -1, bd = 0;
		for (int i = 0; i < 3; i++) {
			int dx = x - bx[i], dy = y - by[i], r = br[i] * 13 / 10, d = dx * dx + dy * dy;
			if (d < r * r && (best < 0 || d < bd)) {
				best = i;
				bd = d;
			}
		}
		if (best >= 0) {
			role[p] = 2 + best;
			down[best] = true;
			act(best);
		} else if (x < Gfx.W * 9 / 20 && joyP < 0) {
			role[p] = 1;
			joyP = p;
			jx = Math.max(x, joyR);
			jy = Math.min(Math.max(y, joyR), Gfx.H - joyR / 2);
			if (World.abs(x - laidH / 4) < joyR && World.abs(y - (laidH - joyR * 3 / 2)) < joyR) home(); // near the drawn stick: keep it
			move(x, y);
		}
	}

	private void act(int b) {
		if (b == JUMP) eJump = true;
		else if (b == HIT) eHit = true;
		else eLine = true;
	}

	private void move(int x, int y) {
		kx = x;
		ky = y;
		int dead = joyR / 4;
		stick = x - jx > dead ? 1 : x - jx < -dead ? -1 : 0;
		stickDown = y - jy > joyR * 6 / 10;
	}

	protected void pointerDragged(int x, int y) {
		int p = pointer();
		if (state == PLAY && role[p] == 1) move(x, y);
	}

	protected void pointerReleased(int x, int y) {
		up(pointer());
	}

	private void up(int p) {
		if (role[p] == 1) {
			joyP = -1;
			stick = 0;
			stickDown = false;
			home();
		} else if (role[p] > 1) {
			down[role[p] - 2] = false;
		}
		role[p] = 0;
	}

	private void clearInput() {
		if (down == null) return;
		for (int i = 0; i < 10; i++) if (role[i] != 0) up(i);
		kL = kR = kU = kD = kLine = eJump = eHit = eLine = false;
	}

	private void tap(int x, int y) {
		if (state == STORY && x > Gfx.W - 40 * Gfx.ts && y < 24 * Gfx.ts) {
			page = pages.length - 1;
			turn();
			return;
		}
		if (items.length == 0) {
			ok();
			return;
		}
		for (int i = 0; i < items.length; i++) {
			if (x >= itX && x < itX + itW && y >= itY[i] && y < itY[i] + itH) {
				sel = i;
				ok();
				return;
			}
		}
	}

	// ------------------------------------------------------------------
	// Keys
	// ------------------------------------------------------------------
	private boolean kL, kR, kU, kD, kLine, eJump, eHit, eLine;

	private int code(int k) { // 1 left 2 right 3 up 4 down 5 fire 6 line 7 pause/back
		if (k == KEY_NUM4) return 1;
		if (k == KEY_NUM6) return 2;
		if (k == KEY_NUM2) return 3;
		if (k == KEY_NUM8) return 4;
		if (k == KEY_NUM5) return 5;
		if (k == KEY_NUM0 || k == KEY_NUM1 || k == KEY_NUM3 || k == KEY_POUND) return 6;
		if (k == KEY_STAR || k == -7 || k == -11 || k == -8) return 7;
		if (k == -6) return 5;
		int a = 0;
		try {
			a = getGameAction(k);
		} catch (Throwable e) {
			return 0;
		}
		return a == LEFT ? 1 : a == RIGHT ? 2 : a == UP ? 3 : a == DOWN ? 4 : a == FIRE ? 5 : 0;
	}

	protected void keyPressed(int k) {
		int c = code(k);
		if (state != PLAY) {
			menuKey(c);
			return;
		}
		showTouch = false;
		if (c == 1) kL = true;
		else if (c == 2) kR = true;
		else if (c == 3) {
			kU = true;
			eJump = true;
		} else if (c == 4) kD = true;
		else if (c == 5) eHit = true;
		else if (c == 6) {
			kLine = true;
			eLine = true;
		} else if (c == 7) go(PAUSE);
	}

	protected void keyReleased(int k) {
		int c = code(k);
		if (c == 1) kL = false;
		else if (c == 2) kR = false;
		else if (c == 3) kU = false;
		else if (c == 4) kD = false;
		else if (c == 6) kLine = false;
	}

	private void menuKey(int c) {
		if (state == STORY && c == 7) {
			page = pages.length - 1;
			turn();
		} else if (items.length == 0) {
			ok();
		} else if (c == 3) {
			sel = (sel + items.length - 1) % items.length;
			Snd.play(Snd.SELECT);
		} else if (c == 4) {
			sel = (sel + 1) % items.length;
			Snd.play(Snd.SELECT);
		} else if (c == 5) {
			ok();
		} else if (c == 7) {
			if (state == PAUSE) go(PLAY);
			else if (state != MENU && state != OVER && state != CHOICE) go(MENU);
		}
	}

	private void ok() {
		if (state == INTRO) {
			if (t > 10) go(PLAY);
			return;
		}
		Snd.play(Snd.SELECT);
		if (state == TITLE) {
			go(MENU);
		} else if (state == MENU) {
			if (sel == 0) start(Save.open < 5 ? Save.open : 0);
			else if (sel == 1) go(CHAPTERS);
			else if (sel == 2) go(SHOP);
			else if (sel == 3) go(OPTIONS);
			else if (sel == 4) go(HELP);
			else mid.exit();
		} else if (state == CHAPTERS) {
			if (sel == 5) go(MENU);
			else if (sel <= Save.open) start(sel);
			else Snd.play(Snd.BLOCK);
		} else if (state == SHOP) {
			if (sel == 3) {
				Save.store();
				go(MENU);
				return;
			}
			if (sel == 0 && buy(Save.hp, COST_HP)) Save.hp++;
			if (sel == 1 && buy(Save.dmg, COST_D)) Save.dmg++;
			if (sel == 2 && buy(Save.line, COST_L)) Save.line++;
			shop();
		} else if (state == OPTIONS) {
			if (sel == 0) Snd.sfx = !Snd.sfx;
			else if (sel == 1) Snd.music = !Snd.music;
			else {
				Save.store();
				go(MENU);
				return;
			}
			Snd.play(Snd.SELECT);
			options();
		} else if (state == HELP) {
			go(MENU);
		} else if (state == STORY) {
			if (t * 2 < text.length()) t = text.length();
			else turn();
		} else if (state == PAUSE) {
			if (sel == 0) go(PLAY);
			else if (sel == 3) {
				Save.store();
				go(MENU);
			} else {
				int k = sel;
				if (sel == 1) Snd.sfx = !Snd.sfx;
				else {
					Snd.music = !Snd.music;
					Snd.tune(w.locked ? 2 : 1);
				}
				go(PAUSE);
				sel = k;
			}
		} else if (state == OVER) {
			if (sel == 0) {
				w.retry();
				go(PLAY);
			} else {
				go(MENU);
			}
		} else if (state == CHOICE) {
			Save.ending = sel + 1;
			story(sel == 0 ? Story.END_A : Story.END_B, 3);
		} else if (state == RESULT) {
			if (t > 15) go(after == 3 ? TITLE : SHOP);
		}
	}
}
