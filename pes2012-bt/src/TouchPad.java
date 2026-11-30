import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * On-screen touch controls for the game canvas "b".
 *
 * build/PatchCanvas.java adds pointerPressed/Dragged/Released to b that call
 * press/drag/release here, calls frame(this, g) at the start of every
 * b.paint(g) and draw(b.i) before it returns.
 *
 * The game always draws a 240x320 picture. Two layouts:
 *  - Wide (landscape, e.g. J2ME Loader resolution 568x320 = 16:9): the game
 *    is drawn in the middle, the joystick sits in the left side panel and
 *    the buttons in the right one, so nothing covers the pitch.
 *  - Narrow (240x320 portrait): controls are drawn over the game, and only
 *    after the screen was touched once (keypad players never see them).
 *
 * Everything is turned into ordinary key presses (b.keyPressed/keyReleased),
 * so the game logic, the keypad and the Bluetooth sync stay as they were.
 *
 * Match (screen 63): joystick = 8 directions (diagonals are keys 1/3/7/9),
 * PASS = 5, SHOOT = 0, SPRINT double-taps the current direction for you,
 * SWITCH = *, KEEPER = #, II = pause (right soft key).
 * Menus: swipe = arrows, tap = OK, SELECT / BACK = soft keys.
 */
final class TouchPad {
	private static final int GW = 240;
	private static final int GH = 320;
	private static final int MATCH = 63;
	private static final int MIN_PANEL = 96;

	private static final int K_UP = -1;
	private static final int K_DOWN = -2;
	private static final int K_LEFT = -3;
	private static final int K_RIGHT = -4;
	private static final int K_FIRE = -5;
	private static final int K_LSK = -6;
	private static final int K_RSK = -7;

	// 8 directions, clockwise from east: E SE S SW W NW N NE
	private static final int[] DIR8 = {K_RIGHT, 57, K_DOWN, 55, K_LEFT, 49, K_UP, 51};

	// ---- buttons ----
	private static final int B_PASS = 0;
	private static final int B_SHOT = 1;
	private static final int B_SPRINT = 2;
	private static final int B_SWITCH = 3;
	private static final int B_KEEPER = 4;
	private static final int B_PAUSE = 5;
	private static final int B_SELECT = 6; // menus, wide layout only
	private static final int B_BACK = 7;   // menus, wide layout only
	private static final int NB = 8;
	private static final int[] BKEY = {53, 48, 0, 42, 35, K_RSK, K_LSK, K_RSK};
	private static final String[] BLABEL = {"PASS", "SHOOT", "SPRINT", "SWITCH", "KEEPER", "II", "SELECT", "BACK"};
	private static final int[] BCOLOR = {0x2E9BFF, 0xFF4B3A, 0xFFC21A, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0x3CCB5A, 0xFFFFFF};
	private static final int[] bx = new int[NB];
	private static final int[] by = new int[NB];
	private static final int[] br = new int[NB];

	// ---- layout ----
	private static int sw = GW;
	private static int sh = GH;
	private static boolean wide;
	private static int offX;
	private static int offY;
	private static int layoutW = -1;
	private static int layoutH = -1;

	// ---- joystick ----
	private static int joyR;
	private static int knobR;
	private static int joyDefX;
	private static int joyDefY;
	private static final int DEAD = 9;

	// ---- pointers ----
	private static final int MAXP = 10;
	private static final int R_NONE = 0;
	private static final int R_JOY = 1;
	private static final int R_BTN = 2;
	private static final int R_MENU = 3;
	private static final int R_SOFT = 4;
	private static final int[] role = new int[MAXP];
	private static final int[] pBtn = new int[MAXP];
	private static final int[] pSX = new int[MAXP];
	private static final int[] pSY = new int[MAXP];
	private static final int[] pKey = new int[MAXP];

	private static b cv;
	private static Graphics gfx;
	private static boolean used;
	private static int screen = -1;
	private static int frameNo;

	// key bookkeeping: a key stays down at least 2 frames so taps are seen
	private static final int MAXK = 16;
	private static final int[] kCode = new int[MAXK];
	private static final int[] kCount = new int[MAXK];
	private static final int[] kSince = new int[MAXK];
	private static final boolean[] kPending = new boolean[MAXK];
	private static int nk;

	// joystick state
	private static int joyPtr = -1;
	private static int jcx;
	private static int jcy;
	private static int kx;
	private static int ky;
	private static int joyKey;      // wanted direction key, 0 = none
	private static int joyApplied;  // direction key currently pressed in the game

	// sprint: release/press the direction twice over 4 frames
	private static boolean sprintHeld;
	private static int pulse;
	private static int nextSprint;

	private static final boolean[] btnDown = new boolean[NB];

	private static Image[] btnImg;
	private static Image[] btnImgOn;
	private static Image joyBase;
	private static Image joyKnob;
	private static Font font;

	private TouchPad() {
	}

	// =====================================================================
	// Hooks
	// =====================================================================

	static void press(b c, int x, int y) {
		cv = c;
		used = true;
		int p = pointer();
		if (role[p] != R_NONE) {
			release(c, x, y); // lost release from before
		}
		int bi = hitButton(x, y);
		if (bi >= 0) {
			role[p] = R_BTN;
			pBtn[p] = bi;
			startButton(bi);
			return;
		}
		if (screen == MATCH) {
			if (inJoyZone(x, y) && joyPtr < 0) {
				role[p] = R_JOY;
				joyPtr = p;
				if (wide) {
					jcx = clamp(x, joyR + 4, offX - joyR - 4);
					jcy = clamp(y, joyR + 4, sh - joyR - 4);
				} else {
					jcx = clamp(x, joyR, GW / 2 - 4);
					jcy = clamp(y, 120 + joyR / 2, GH - joyR / 2);
				}
				kx = x;
				ky = y;
				setJoy(x, y);
				return;
			}
			role[p] = R_NONE;
			return;
		}
		// menus
		if (!wide && y > GH - 44 && (x < 64 || x > GW - 64)) {
			role[p] = R_SOFT;
			pKey[p] = x < 64 ? K_LSK : K_RSK;
			hold(pKey[p]);
			return;
		}
		role[p] = R_MENU;
		pSX[p] = x;
		pSY[p] = y;
		pKey[p] = 0;
	}

	static void drag(b c, int x, int y) {
		cv = c;
		int p = pointer();
		switch (role[p]) {
			case R_JOY:
				kx = x;
				ky = y;
				setJoy(x, y);
				break;
			case R_BTN: {
				// sliding onto another button switches to it
				int bi = hitButton(x, y);
				if (bi != pBtn[p] && bi >= 0) {
					endButton(pBtn[p]);
					pBtn[p] = bi;
					startButton(bi);
				}
				break;
			}
			case R_MENU: {
				int dx = x - pSX[p];
				int dy = y - pSY[p];
				int ax = dx < 0 ? -dx : dx;
				int ay = dy < 0 ? -dy : dy;
				int k;
				if (ax > 18 || ay > 18) {
					if (ax > ay) {
						k = dx < 0 ? K_LEFT : K_RIGHT;
					} else {
						k = dy < 0 ? K_UP : K_DOWN;
					}
				} else if (pKey[p] == 0) {
					break;
				} else {
					k = pKey[p];
				}
				if (k != pKey[p]) {
					if (pKey[p] != 0) {
						unhold(pKey[p]);
					}
					pKey[p] = k;
					hold(k);
				}
				break;
			}
			default:
				break;
		}
	}

	static void release(b c, int x, int y) {
		cv = c;
		int p = pointer();
		switch (role[p]) {
			case R_JOY:
				joyPtr = -1;
				joyKey = 0;
				applyJoy();
				pulse = 0;
				kx = jcx = joyDefX;
				ky = jcy = joyDefY;
				break;
			case R_BTN:
				endButton(pBtn[p]);
				break;
			case R_MENU:
				if (pKey[p] != 0) {
					unhold(pKey[p]);
				} else {
					hold(K_FIRE); // tap = OK
					unhold(K_FIRE);
				}
				break;
			case R_SOFT:
				unhold(pKey[p]);
				break;
			default:
				break;
		}
		role[p] = R_NONE;
	}

	/** Start of b.paint(g), before the game reads the keys or draws. */
	static void frame(b c, Graphics g) {
		cv = c;
		gfx = g;
		frameNo++;
		try {
			layout(c.getWidth(), c.getHeight());
			// the game draws its 240x320 picture at (offX, offY)
			g.translate(offX - g.getTranslateX(), offY - g.getTranslateY());
		} catch (Throwable t) {
			// keep the game running
		}
		for (int i = 0; i < nk; i++) {
			if (kPending[i] && frameNo - kSince[i] >= 2) {
				kPending[i] = false;
				c.keyReleased(kCode[i]);
			} else if (kCount[i] > 0) {
				c.keyPressed(kCode[i]); // the game clears keys on some screens
			}
		}
		if (screen != MATCH && (joyKey != 0 || sprintHeld)) {
			joyKey = 0;
			sprintHeld = false;
		}
		// sprint pulse: off, on, off, on -> the game sees a double tap
		if (pulse == 0 && sprintHeld && joyKey != 0 && frameNo >= nextSprint) {
			pulse = 1;
		}
		if (pulse > 0) {
			if (joyKey == 0) {
				pulse = 0;
			} else {
				boolean off = pulse == 1 || pulse == 3;
				pressJoy(off ? 0 : joyKey);
				pulse++;
				if (pulse > 4) {
					pulse = 0;
					nextSprint = frameNo + 16;
				}
				return;
			}
		}
		pressJoy(joyKey);
		if (joyApplied != 0) {
			c.keyPressed(joyApplied);
		}
	}

	/** End of b.paint(); state is the game's current screen (b.i). */
	static void draw(int state) {
		if (state != screen) {
			if (screen == MATCH || state == MATCH) {
				releaseAll();
			}
			screen = state;
		}
		Graphics g = gfx;
		if (g == null) {
			return;
		}
		try {
			g.translate(-g.getTranslateX(), -g.getTranslateY());
			g.setClip(0, 0, sw, sh);
			if (wide) {
				drawPanels(g);
			}
			boolean match = state == MATCH;
			if (!wide && (!used || !match)) {
				return;
			}
			if (btnImg == null) {
				build();
			}
			g.setFont(font);
			if (match) {
				drawJoy(g);
				for (int i = 0; i <= B_PAUSE; i++) {
					drawButton(g, i);
				}
			} else if (wide) {
				drawButton(g, B_SELECT);
				drawButton(g, B_BACK);
			}
		} catch (Throwable t) {
			used = false; // never break the game because of the overlay
		}
	}

	// =====================================================================
	// Layout and drawing
	// =====================================================================

	private static void layout(int w, int h) {
		if (w == layoutW && h == layoutH) {
			return;
		}
		layoutW = w;
		layoutH = h;
		sw = w > 0 ? w : GW;
		sh = h > 0 ? h : GH;
		wide = sw - GW >= 2 * MIN_PANEL;
		if (wide) {
			offX = (sw - GW) / 2;
			offY = sh > GH ? (sh - GH) / 2 : 0;
			int pw = offX;
			int s = pw < sh / 2 ? pw : sh / 2; // panel scale
			joyR = s * 32 / 100;
			knobR = joyR * 42 / 100;
			joyDefX = pw / 2;
			joyDefY = sh - joyR - s * 18 / 100;
			int rx = offX + GW; // right panel left edge
			int cx = rx + pw / 2;
			setBtn(B_PASS, cx + s * 22 / 100, sh - s * 40 / 100, s * 21 / 100);
			setBtn(B_SHOT, cx - s * 30 / 100, sh - s * 20 / 100, s * 17 / 100);
			setBtn(B_SPRINT, cx - s * 26 / 100, sh - s * 77 / 100, s * 17 / 100);
			setBtn(B_SWITCH, cx + s * 30 / 100, sh - s * 100 / 100, s * 15 / 100);
			setBtn(B_KEEPER, cx - s * 18 / 100, sh - s * 128 / 100, s * 12 / 100);
			setBtn(B_PAUSE, sw - s * 16 / 100, s * 16 / 100, s * 11 / 100);
			setBtn(B_SELECT, pw / 2, sh - s * 22 / 100, s * 18 / 100);
			setBtn(B_BACK, rx + pw / 2, sh - s * 22 / 100, s * 18 / 100);
		} else {
			offX = 0;
			offY = 0;
			joyR = 36;
			knobR = 15;
			joyDefX = 54;
			joyDefY = 262;
			setBtn(B_PASS, 204, 282, 27);
			setBtn(B_SHOT, 150, 297, 21);
			setBtn(B_SPRINT, 210, 222, 21);
			setBtn(B_SWITCH, 158, 247, 17);
			setBtn(B_KEEPER, 222, 176, 14);
			setBtn(B_PAUSE, 222, 18, 14);
			setBtn(B_SELECT, 0, 0, 0);
			setBtn(B_BACK, 0, 0, 0);
		}
		kx = jcx = joyDefX;
		ky = jcy = joyDefY;
		btnImg = null; // rebuild images for the new sizes
	}

	private static void setBtn(int i, int x, int y, int r) {
		bx[i] = x;
		by[i] = y;
		br[i] = r;
	}

	private static void drawPanels(Graphics g) {
		g.setColor(0x0B1A10);
		g.fillRect(0, 0, offX, sh);
		g.fillRect(offX + GW, 0, sw - offX - GW, sh);
		if (offY > 0) {
			g.fillRect(offX, 0, GW, offY);
			g.fillRect(offX, offY + GH, GW, sh - offY - GH);
		}
		g.setColor(0x2E5A3A);
		g.drawLine(offX - 1, 0, offX - 1, sh);
		g.drawLine(offX + GW, 0, offX + GW, sh);
	}

	private static void drawJoy(Graphics g) {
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
	}

	private static void drawButton(Graphics g, int i) {
		if (br[i] <= 0) {
			return;
		}
		boolean on = btnDown[i] || (i == B_SPRINT && pulse > 0);
		g.drawImage(on ? btnImgOn[i] : btnImg[i], bx[i] - br[i], by[i] - br[i], 20);
		String s = BLABEL[i];
		int ty = by[i] - font.getHeight() / 2;
		g.setColor(0x000000);
		g.drawString(s, bx[i] + 1, ty + 1, 17);
		g.setColor(0xFFFFFF);
		g.drawString(s, bx[i], ty, 17);
	}

	private static void build() {
		font = Font.getFont(0, 1, 8); // system, bold, small
		Image[] off = new Image[NB];
		Image[] on = new Image[NB];
		for (int i = 0; i < NB; i++) {
			if (br[i] > 0) {
				off[i] = disc(br[i], BCOLOR[i], 0x58, 0xB0);
				on[i] = disc(br[i], BCOLOR[i], 0xB0, 0xF0);
			}
		}
		joyBase = disc(joyR, 0xFFFFFF, 0x30, 0x90);
		joyKnob = disc(knobR, 0xFFFFFF, 0x90, 0xD0);
		btnImgOn = on;
		btnImg = off;
	}

	/** Translucent filled circle with a brighter rim. */
	private static Image disc(int r, int rgb, int fillA, int rimA) {
		int s = r * 2;
		int[] px = new int[s * s];
		int rin = (r - 2) * (r - 2);
		int rout = r * r;
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				int dx = 2 * x + 1 - s;
				int dy = 2 * y + 1 - s;
				int d = (dx * dx + dy * dy) / 4;
				int a;
				if (d >= rout) {
					a = 0;
				} else if (d >= rin) {
					a = rimA;
				} else {
					a = fillA;
				}
				px[y * s + x] = (a << 24) | rgb;
			}
		}
		return Image.createRGBImage(px, s, s, true);
	}

	// =====================================================================
	// Input internals
	// =====================================================================

	private static int pointer() {
		int p = 0;
		try {
			String s = System.getProperty("com.nokia.pointer.number");
			if (s != null) {
				p = Integer.parseInt(s);
			}
		} catch (Throwable t) {
			p = 0;
		}
		if (p < 0 || p >= MAXP) {
			p = 0;
		}
		return p;
	}

	private static boolean inJoyZone(int x, int y) {
		if (wide) {
			return x < offX + 30;
		}
		return x < GW / 2 + 10 && y > 120;
	}

	/** Buttons that are active on the current screen. */
	private static int hitButton(int x, int y) {
		int from;
		int to;
		if (screen == MATCH) {
			from = 0;
			to = B_PAUSE;
		} else if (wide) {
			from = B_SELECT;
			to = B_BACK;
		} else {
			return -1;
		}
		int best = -1;
		int bestD = 0;
		for (int i = from; i <= to; i++) {
			if (br[i] <= 0) {
				continue;
			}
			int dx = x - bx[i];
			int dy = y - by[i];
			int r = br[i] + 9;
			int d = dx * dx + dy * dy;
			if (d <= r * r && (best < 0 || d < bestD)) {
				best = i;
				bestD = d;
			}
		}
		return best;
	}

	private static void startButton(int bi) {
		btnDown[bi] = true;
		if (bi == B_SPRINT) {
			sprintHeld = true;
			nextSprint = 0;
		} else {
			hold(BKEY[bi]);
		}
	}

	private static void endButton(int bi) {
		btnDown[bi] = false;
		if (bi == B_SPRINT) {
			sprintHeld = false;
		} else {
			unhold(BKEY[bi]);
		}
	}

	private static void setJoy(int x, int y) {
		int dx = x - jcx;
		int dy = y - jcy;
		int k = 0;
		if (dx * dx + dy * dy > DEAD * DEAD) {
			k = DIR8[sector(dx, dy)];
		}
		if (k != joyKey) {
			joyKey = k;
			pulse = 0;
			applyJoy();
		}
	}

	/** Pick one of 8 sectors (0 = east, clockwise; screen y grows down). */
	private static int sector(int dx, int dy) {
		int ax = dx < 0 ? -dx : dx;
		int ay = dy < 0 ? -dy : dy;
		// tan(22.5 deg) ~ 106/256
		if (ay * 256 <= ax * 106) {
			return dx > 0 ? 0 : 4;
		}
		if (ax * 256 <= ay * 106) {
			return dy > 0 ? 2 : 6;
		}
		if (dx > 0) {
			return dy > 0 ? 1 : 7;
		}
		return dy > 0 ? 3 : 5;
	}

	private static void applyJoy() {
		if (pulse == 1 || pulse == 3) {
			return; // keep the direction off during the sprint pulse
		}
		pressJoy(joyKey);
	}

	private static void pressJoy(int k) {
		if (cv == null || k == joyApplied) {
			return;
		}
		if (joyApplied != 0) {
			cv.keyReleased(joyApplied);
		}
		joyApplied = k;
		if (k != 0) {
			cv.keyPressed(k);
		}
	}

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

	private static void hold(int code) {
		if (cv == null || code == 0) {
			return;
		}
		int i = slot(code);
		kCount[i]++;
		if (kCount[i] == 1) {
			kPending[i] = false;
			kSince[i] = frameNo;
			cv.keyPressed(code);
		}
	}

	private static void unhold(int code) {
		if (cv == null || code == 0) {
			return;
		}
		int i = slot(code);
		if (kCount[i] <= 0) {
			return;
		}
		kCount[i]--;
		if (kCount[i] == 0) {
			if (frameNo - kSince[i] >= 2) {
				cv.keyReleased(code);
			} else {
				kPending[i] = true;
			}
		}
	}

	private static void releaseAll() {
		for (int p = 0; p < MAXP; p++) {
			role[p] = R_NONE;
		}
		for (int i = 0; i < NB; i++) {
			btnDown[i] = false;
		}
		sprintHeld = false;
		pulse = 0;
		joyPtr = -1;
		joyKey = 0;
		kx = jcx = joyDefX;
		ky = jcy = joyDefY;
		if (cv == null) {
			return;
		}
		pressJoy(0);
		for (int i = 0; i < nk; i++) {
			if (kCount[i] > 0 || kPending[i]) {
				kCount[i] = 0;
				kPending[i] = false;
				cv.keyReleased(kCode[i]);
			}
		}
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
