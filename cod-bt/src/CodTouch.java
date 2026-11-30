import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * On-screen touch controls for the game (patched in by build/PatchCod.java).
 *
 * Match canvas "t":
 *   left part   floating joystick: up/down = forward/back (keys 2/8),
 *               left/right = strafe (keys 1/3), both at once for diagonals
 *   right part  drag sideways to turn (keys 4/6), anywhere not on a button
 *   FIRE 5, SCOPE 9, WEAPON 7, AMMO *, BUY 0, MENU #
 *   While the in-match menu is open: swipe = arrows, tap = OK, BACK = #.
 * Menu canvas "b": swipe = arrows, tap = OK, BACK button = #.
 *
 * Everything becomes ordinary key presses, so the keypad and the Bluetooth
 * sync work as before. Layout follows the screen size, so any J2ME Loader
 * resolution works; landscape (e.g. 640x360) is recommended.
 */
final class CodTouch {
	private static final int K_UP = -1;
	private static final int K_DOWN = -2;
	private static final int K_LEFT = -3;
	private static final int K_RIGHT = -4;
	private static final int K_FIRE = -5;

	private static final int K_FWD = 50;
	private static final int K_BACK = 56;
	private static final int K_STRAFE_L = 49;
	private static final int K_STRAFE_R = 51;
	private static final int K_TURN_L = 52;
	private static final int K_TURN_R = 54;

	// match buttons
	private static final int B_FIRE = 0;
	private static final int B_SCOPE = 1;
	private static final int B_WEAPON = 2;
	private static final int B_AMMO = 3;
	private static final int B_BUY = 4;
	private static final int B_MENU = 5;
	private static final int B_BACK = 6; // menus
	private static final int NB = 7;
	private static final int[] BKEY = {53, 57, 55, 42, 48, 35, 35};
	private static final String[] BLABEL = {"FIRE", "SCOPE", "WEAPON", "AMMO", "BUY", "MENU", "BACK"};
	private static final int[] BCOLOR = {0xFF4B3A, 0x2E9BFF, 0xFFC21A, 0xFFFFFF, 0x3CCB5A, 0xFFFFFF, 0xFFFFFF};
	private static final int[] bx = new int[NB];
	private static final int[] by = new int[NB];
	private static final int[] br = new int[NB];

	private static final int MAXP = 10;
	private static final int R_NONE = 0;
	private static final int R_MOVE = 1;
	private static final int R_LOOK = 2;
	private static final int R_BTN = 3;
	private static final int R_MENU = 4;
	private static final int[] role = new int[MAXP];
	private static final int[] pBtn = new int[MAXP];
	private static final int[] pSX = new int[MAXP];
	private static final int[] pSY = new int[MAXP];
	private static final int[] pKey = new int[MAXP];

	private static int sw;
	private static int sh;
	private static int s;
	private static int joyR;
	private static int knobR;
	private static int joyDefX;
	private static int joyDefY;
	private static int jcx;
	private static int jcy;
	private static int kx;
	private static int ky;
	private static int movePtr = -1;
	private static int lookPtr = -1;
	private static int moveKeys;  // bit 0 fwd, 1 back, 2 strafe L, 3 strafe R
	private static int turnKey;
	private static boolean used;

	private static t game;
	private static w menu;
	private static final boolean[] btnDown = new boolean[NB];

	// keys stay down at least 2 frames so short taps are seen by the game loop
	private static final int MAXK = 20;
	private static final int[] kCode = new int[MAXK];
	private static final int[] kCount = new int[MAXK];
	private static final int[] kSince = new int[MAXK];
	private static final boolean[] kPending = new boolean[MAXK];
	private static final boolean[] kMenu = new boolean[MAXK];
	private static int nk;
	private static int frameNo;

	private static Image[] imgOff;
	private static Image[] imgOn;
	private static Image joyBase;
	private static Image joyKnob;
	private static Font font;
	private static int builtFor = -1;

	private CodTouch() {
	}

	// =====================================================================
	// Match canvas
	// =====================================================================

	static void press(t c, int x, int y) {
		game = c;
		used = true;
		layout(c.getWidth(), c.getHeight());
		int p = pointer();
		if (role[p] != R_NONE) {
			release(c, x, y);
		}
		if (menuOpen()) {
			if (hit(x, y, B_BACK, B_BACK) == B_BACK) {
				role[p] = R_BTN;
				pBtn[p] = B_BACK;
				btnDown[B_BACK] = true;
				hold(BKEY[B_BACK], false);
				return;
			}
			startMenuTouch(p, x, y, true);
			return;
		}
		int bi = hit(x, y, B_FIRE, B_MENU);
		if (bi >= 0) {
			role[p] = R_BTN;
			pBtn[p] = bi;
			btnDown[bi] = true;
			hold(BKEY[bi], false);
			return;
		}
		if (x < sw * 2 / 5 && movePtr < 0) {
			role[p] = R_MOVE;
			movePtr = p;
			jcx = clamp(x, joyR + 4, sw * 2 / 5 - joyR / 2);
			jcy = clamp(y, joyR + 4, sh - joyR - 4);
			kx = x;
			ky = y;
			setMove(x, y);
			return;
		}
		if (x >= sw * 2 / 5 && lookPtr < 0) {
			role[p] = R_LOOK;
			lookPtr = p;
			pSX[p] = x;
			pSY[p] = y;
			return;
		}
		role[p] = R_NONE;
	}

	static void drag(t c, int x, int y) {
		game = c;
		int p = pointer();
		switch (role[p]) {
			case R_MOVE:
				kx = x;
				ky = y;
				setMove(x, y);
				break;
			case R_LOOK: {
				int dx = x - pSX[p];
				int dead = s / 24 + 4;
				int k = dx < -dead ? K_TURN_L : (dx > dead ? K_TURN_R : 0);
				if (k != turnKey) {
					if (turnKey != 0) {
						unhold(turnKey);
					}
					turnKey = k;
					if (k != 0) {
						hold(k, false);
					}
				}
				break;
			}
			case R_MENU:
				dragMenu(p, x, y);
				break;
			default:
				break;
		}
	}

	static void release(t c, int x, int y) {
		game = c;
		int p = pointer();
		switch (role[p]) {
			case R_MOVE:
				movePtr = -1;
				applyMove(0);
				kx = jcx = joyDefX;
				ky = jcy = joyDefY;
				break;
			case R_LOOK:
				lookPtr = -1;
				if (turnKey != 0) {
					unhold(turnKey);
					turnKey = 0;
				}
				break;
			case R_BTN:
				btnDown[pBtn[p]] = false;
				unhold(BKEY[pBtn[p]]);
				break;
			case R_MENU:
				endMenuTouch(p);
				break;
			default:
				break;
		}
		role[p] = R_NONE;
	}

	/** End of t.e(): the HUD is drawn, draw the controls on top. */
	static void draw(Graphics g, t c) {
		game = c;
		frameNo++;
		tick();
		if (!used || g == null) {
			return;
		}
		try {
			layout(c.getWidth(), c.getHeight());
			ensureImages();
			g.setClip(0, 0, sw, sh);
			g.setFont(font);
			if (menuOpen()) {
				releaseMatchControls();
				drawButton(g, B_BACK);
				return;
			}
			g.drawImage(joyBase, jcx - joyR, jcy - joyR, 20);
			int dx = kx - jcx;
			int dy = ky - jcy;
			int d2 = dx * dx + dy * dy;
			if (d2 > joyR * joyR) {
				int d = isqrt(d2);
				dx = dx * joyR / d;
				dy = dy * joyR / d;
			}
			g.drawImage(joyKnob, jcx + dx - knobR, jcy + dy - knobR, 20);
			for (int i = B_FIRE; i <= B_MENU; i++) {
				drawButton(g, i);
			}
		} catch (Throwable t) {
			used = false; // never break the game because of the overlay
		}
	}

	// =====================================================================
	// Menu canvas
	// =====================================================================

	static void menuPress(w c, int x, int y) {
		menu = c;
		layout(c.getWidth(), c.getHeight());
		int p = pointer();
		if (hit(x, y, B_BACK, B_BACK) == B_BACK) {
			role[p] = R_BTN;
			pBtn[p] = B_BACK;
			btnDown[B_BACK] = true;
			c.keyPressed(BKEY[B_BACK]);
			return;
		}
		startMenuTouch(p, x, y, false);
	}

	static void menuDrag(w c, int x, int y) {
		menu = c;
		int p = pointer();
		if (role[p] == R_MENU) {
			dragMenu(p, x, y);
		}
	}

	static void menuRelease(w c, int x, int y) {
		menu = c;
		int p = pointer();
		if (role[p] == R_BTN) {
			btnDown[pBtn[p]] = false;
		} else if (role[p] == R_MENU) {
			endMenuTouch(p);
		}
		role[p] = R_NONE;
	}

	/** Replaces flushGraphics() in the menu canvas: add the BACK button first. */
	static void menuFlush(w c) {
		menu = c;
		try {
			Graphics g = c.g;
			if (g != null) {
				layout(c.getWidth(), c.getHeight());
				ensureImages();
				int cx = g.getClipX();
				int cy = g.getClipY();
				int cw = g.getClipWidth();
				int ch = g.getClipHeight();
				Font f = g.getFont();
				int col = g.getColor();
				g.setClip(0, 0, sw, sh);
				g.setFont(font);
				drawButton(g, B_BACK);
				g.setClip(cx, cy, cw, ch);
				g.setFont(f);
				g.setColor(col);
			}
		} catch (Throwable t) {
			// keep the menu working
		}
		c.flushGraphics();
	}

	// =====================================================================
	// Shared touch logic
	// =====================================================================

	private static void startMenuTouch(int p, int x, int y, boolean fromGame) {
		role[p] = R_MENU;
		pSX[p] = x;
		pSY[p] = y;
		pKey[p] = fromGame ? 2 : 0; // bit 0: swiped, bit 1: match canvas
	}

	private static void dragMenu(int p, int x, int y) {
		int dx = x - pSX[p];
		int dy = y - pSY[p];
		int ax = dx < 0 ? -dx : dx;
		int ay = dy < 0 ? -dy : dy;
		int lim = s / 14 + 6;
		if (ax < lim && ay < lim) {
			return;
		}
		// one swipe step; keep swiping from here for the next step
		int k = ax > ay ? (dx < 0 ? K_LEFT : K_RIGHT) : (dy < 0 ? K_UP : K_DOWN);
		tapKey(k, (pKey[p] & 2) != 0);
		pKey[p] |= 1;
		pSX[p] = x;
		pSY[p] = y;
	}

	private static void endMenuTouch(int p) {
		if ((pKey[p] & 1) == 0) {
			tapKey(K_FIRE, (pKey[p] & 2) != 0); // a tap is OK
		}
		pKey[p] = 0;
	}

	private static void tapKey(int k, boolean fromGame) {
		if (fromGame) {
			hold(k, true);
			unhold(k);
		} else if (menu != null) {
			menu.keyPressed(k);
		}
	}

	private static boolean menuOpen() {
		try {
			as m = as.e();
			return m != null && m.b;
		} catch (Throwable t) {
			return false;
		}
	}

	private static void setMove(int x, int y) {
		int dx = x - jcx;
		int dy = y - jcy;
		int dead = s / 22 + 4;
		int ax = dx < 0 ? -dx : dx;
		int ay = dy < 0 ? -dy : dy;
		int keys = 0;
		if (ax * ax + ay * ay > dead * dead) {
			// an axis counts when it is at least 40% of the other one
			if (ay * 5 >= ax * 2) {
				keys |= dy < 0 ? 1 : 2;
			}
			if (ax * 5 >= ay * 2) {
				keys |= dx < 0 ? 4 : 8;
			}
		}
		applyMove(keys);
	}

	private static void applyMove(int keys) {
		int[] codes = {K_FWD, K_BACK, K_STRAFE_L, K_STRAFE_R};
		for (int i = 0; i < 4; i++) {
			boolean want = (keys & (1 << i)) != 0;
			boolean have = (moveKeys & (1 << i)) != 0;
			if (want && !have) {
				hold(codes[i], false);
			} else if (!want && have) {
				unhold(codes[i]);
			}
		}
		moveKeys = keys;
	}

	private static void releaseMatchControls() {
		if (moveKeys != 0) {
			applyMove(0);
		}
		if (turnKey != 0) {
			unhold(turnKey);
			turnKey = 0;
		}
		for (int i = B_FIRE; i <= B_MENU; i++) {
			if (btnDown[i]) {
				btnDown[i] = false;
				unhold(BKEY[i]);
			}
		}
		for (int p = 0; p < MAXP; p++) {
			if (role[p] == R_MOVE || role[p] == R_LOOK || (role[p] == R_BTN && pBtn[p] != B_BACK)) {
				role[p] = R_NONE;
			}
		}
		movePtr = -1;
		lookPtr = -1;
		kx = jcx = joyDefX;
		ky = jcy = joyDefY;
	}

	private static int hit(int x, int y, int from, int to) {
		int best = -1;
		int bestD = 0;
		for (int i = from; i <= to; i++) {
			int dx = x - bx[i];
			int dy = y - by[i];
			int r = br[i] + s / 30 + 4;
			int d = dx * dx + dy * dy;
			if (d <= r * r && (best < 0 || d < bestD)) {
				best = i;
				bestD = d;
			}
		}
		return best;
	}

	// =====================================================================
	// Keys
	// =====================================================================

	private static int slot(int code) {
		for (int i = 0; i < nk; i++) {
			if (kCode[i] == code) {
				return i;
			}
		}
		if (nk == MAXK) {
			return 0;
		}
		kCode[nk] = code;
		return nk++;
	}

	private static void hold(int code, boolean menuKey) {
		if (game == null) {
			return;
		}
		int i = slot(code);
		kCount[i]++;
		if (kCount[i] == 1) {
			kPending[i] = false;
			kSince[i] = frameNo;
			kMenu[i] = menuKey;
			game.keyPressed(code);
		}
	}

	private static void unhold(int code) {
		if (game == null) {
			return;
		}
		int i = slot(code);
		if (kCount[i] <= 0) {
			return;
		}
		kCount[i]--;
		if (kCount[i] == 0) {
			if (frameNo - kSince[i] >= 2) {
				game.keyReleased(code);
			} else {
				kPending[i] = true;
			}
		}
	}

	/** Once per match frame: finish short taps. */
	private static void tick() {
		for (int i = 0; i < nk; i++) {
			if (kPending[i] && frameNo - kSince[i] >= 2) {
				kPending[i] = false;
				game.keyReleased(kCode[i]);
			}
		}
	}

	// =====================================================================
	// Layout and images
	// =====================================================================

	private static void layout(int w, int h) {
		if (w <= 0 || h <= 0 || (w == sw && h == sh)) {
			return;
		}
		sw = w;
		sh = h;
		s = w < h ? w : h;
		joyR = s * 17 / 100;
		knobR = joyR * 42 / 100;
		joyDefX = joyR + s / 10;
		joyDefY = sh - joyR - s / 10;
		kx = jcx = joyDefX;
		ky = jcy = joyDefY;
		setBtn(B_FIRE, sw - s * 16 / 100, sh - s * 20 / 100, s * 13 / 100);
		setBtn(B_SCOPE, sw - s * 38 / 100, sh - s * 12 / 100, s * 9 / 100);
		setBtn(B_WEAPON, sw - s * 12 / 100, sh - s * 45 / 100, s * 8 / 100);
		setBtn(B_AMMO, sw - s * 33 / 100, sh - s * 36 / 100, s * 75 / 1000);
		setBtn(B_BUY, sw - s * 10 / 100, s * 32 / 100, s * 7 / 100);
		setBtn(B_MENU, sw - s * 8 / 100, s * 8 / 100, s * 65 / 1000);
		setBtn(B_BACK, sw - s * 10 / 100, sh - s * 9 / 100, s * 7 / 100);
	}

	private static void setBtn(int i, int x, int y, int r) {
		bx[i] = x;
		by[i] = y;
		br[i] = r < 8 ? 8 : r;
	}

	private static void ensureImages() {
		if (imgOff != null && builtFor == s) {
			return;
		}
		font = Font.getFont(0, 1, 8); // system, bold, small
		Image[] off = new Image[NB];
		Image[] on = new Image[NB];
		for (int i = 0; i < NB; i++) {
			off[i] = disc(br[i], BCOLOR[i], 0x50, 0xB0);
			on[i] = disc(br[i], BCOLOR[i], 0xB0, 0xF0);
		}
		joyBase = disc(joyR, 0xFFFFFF, 0x2C, 0x90);
		joyKnob = disc(knobR, 0xFFFFFF, 0x90, 0xD0);
		imgOn = on;
		imgOff = off;
		builtFor = s;
	}

	private static void drawButton(Graphics g, int i) {
		g.drawImage(btnDown[i] ? imgOn[i] : imgOff[i], bx[i] - br[i], by[i] - br[i], 20);
		int ty = by[i] - font.getHeight() / 2;
		g.setColor(0x000000);
		g.drawString(BLABEL[i], bx[i] + 1, ty + 1, 17);
		g.setColor(0xFFFFFF);
		g.drawString(BLABEL[i], bx[i], ty, 17);
	}

	/** Translucent filled circle with a brighter rim. */
	private static Image disc(int r, int rgb, int fillA, int rimA) {
		int d = r * 2;
		int[] px = new int[d * d];
		int rin = (r - 2) * (r - 2);
		int rout = r * r;
		for (int y = 0; y < d; y++) {
			for (int x = 0; x < d; x++) {
				int dx = 2 * x + 1 - d;
				int dy = 2 * y + 1 - d;
				int q = (dx * dx + dy * dy) / 4;
				int a = q >= rout ? 0 : (q >= rin ? rimA : fillA);
				px[y * d + x] = (a << 24) | rgb;
			}
		}
		return Image.createRGBImage(px, d, d, true);
	}

	private static int pointer() {
		int p = 0;
		try {
			String v = System.getProperty("com.nokia.pointer.number");
			if (v != null) {
				p = Integer.parseInt(v);
			}
		} catch (Throwable t) {
			p = 0;
		}
		return p < 0 || p >= MAXP ? 0 : p;
	}

	private static int clamp(int v, int lo, int hi) {
		if (hi < lo) {
			return lo;
		}
		return v < lo ? lo : (v > hi ? hi : v);
	}

	private static int isqrt(int v) {
		int r = 0;
		int bit = 1 << 30;
		while (bit > v) {
			bit >>= 2;
		}
		while (bit != 0) {
			if (v >= r + bit) {
				v -= r + bit;
				r = (r >> 1) + bit;
			} else {
				r >>= 1;
			}
			bit >>= 2;
		}
		return r < 1 ? 1 : r;
	}
}
