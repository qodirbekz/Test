import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * On-screen touch controls for the game canvas "b" (240x320).
 *
 * build/PatchCanvas.java adds pointerPressed/Dragged/Released to b that call
 * press/drag/release here, calls frame(g) at the start of every b.paint(g)
 * and draw(b.i) before each return from it.
 *
 * Everything is turned into ordinary key presses (b.keyPressed/keyReleased),
 * so the game logic, the keypad and the Bluetooth sync stay as they were.
 *
 * Match (screen 63):
 *   left half   floating 8-way joystick (diagonals are keys 1/3/7/9)
 *   PAS         key 5: pass, hold to shoot, double tap = through ball / tackle
 *   ZARBA       key 0: shoot / tackle
 *   SPRINT      double-taps the current direction for you (hold to repeat)
 *   *           switch player / through ball
 *   #           call keeper out
 *   II          pause (right soft key)
 * Menus: swipe = arrows, tap = OK, bottom corners = soft keys.
 *
 * The overlay is drawn only after the screen has been touched once, so
 * keypad players never see it.
 */
final class TouchPad {
	private static final int W = 240;
	private static final int H = 320;
	private static final int MATCH = 63;

	private static final int K_UP = -1;
	private static final int K_DOWN = -2;
	private static final int K_LEFT = -3;
	private static final int K_RIGHT = -4;
	private static final int K_FIRE = -5;
	private static final int K_LSK = -6;
	private static final int K_RSK = -7;

	// 8 directions, clockwise from east: E SE S SW W NW N NE
	private static final int[] DIR8 = {K_RIGHT, 57, K_DOWN, 55, K_LEFT, 49, K_UP, 51};

	// ---- buttons (match) ----
	private static final int B_PASS = 0;
	private static final int B_SHOT = 1;
	private static final int B_SPRINT = 2;
	private static final int B_STAR = 3;
	private static final int B_HASH = 4;
	private static final int B_PAUSE = 5;
	private static final int NB = 6;
	private static final int[] BX = {204, 150, 210, 158, 222, 222};
	private static final int[] BY = {282, 297, 222, 247, 176, 18};
	private static final int[] BR = {27, 21, 21, 17, 14, 14};
	private static final int[] BKEY = {53, 48, 0, 42, 35, K_RSK};
	private static final String[] BLABEL = {"PAS", "ZARBA", "SPRINT", "*", "#", "II"};
	private static final int[] BCOLOR = {0x2E9BFF, 0xFF4B3A, 0xFFC21A, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF};

	// ---- joystick ----
	private static final int JOY_R = 36;
	private static final int KNOB_R = 15;
	private static final int JOY_DEF_X = 54;
	private static final int JOY_DEF_Y = 262;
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
	private static int jcx = JOY_DEF_X;
	private static int jcy = JOY_DEF_Y;
	private static int kx = JOY_DEF_X;
	private static int ky = JOY_DEF_Y;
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
		if (screen == MATCH) {
			int bi = hitButton(x, y);
			if (bi >= 0) {
				role[p] = R_BTN;
				pBtn[p] = bi;
				btnDown[bi] = true;
				if (bi == B_SPRINT) {
					sprintHeld = true;
					nextSprint = 0;
				} else {
					hold(BKEY[bi]);
				}
				return;
			}
			if (x < W / 2 + 10 && y > 120 && joyPtr < 0) {
				role[p] = R_JOY;
				joyPtr = p;
				jcx = clamp(x, JOY_R, W / 2 - 4);
				jcy = clamp(y, 120 + JOY_R / 2, H - JOY_R / 2);
				kx = x;
				ky = y;
				setJoy(x, y);
				return;
			}
			role[p] = R_NONE;
			return;
		}
		// menus
		if (y > H - 44 && (x < 64 || x > W - 64)) {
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
				// sliding a finger off a button releases it; onto another presses that
				int bi = hitButton(x, y);
				if (bi != pBtn[p] && bi >= 0) {
					endButton(pBtn[p]);
					pBtn[p] = bi;
					btnDown[bi] = true;
					if (bi == B_SPRINT) {
						sprintHeld = true;
						nextSprint = 0;
					} else {
						hold(BKEY[bi]);
					}
				}
				break;
			}
			case R_MENU: {
				int dx = x - pSX[p];
				int dy = y - pSY[p];
				int ax = dx < 0 ? -dx : dx;
				int ay = dy < 0 ? -dy : dy;
				int k = 0;
				if (ax > 18 || ay > 18) {
					if (ax > ay) {
						k = dx < 0 ? K_LEFT : K_RIGHT;
					} else {
						k = dy < 0 ? K_UP : K_DOWN;
					}
				} else if (pKey[p] == 0) {
					break;
				} else {
					k = pKey[p]; // keep until moved far enough the other way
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
				kx = jcx = JOY_DEF_X;
				ky = jcy = JOY_DEF_Y;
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

	/** Start of b.paint(g), before the game reads the keys. */
	static void frame(Graphics g) {
		gfx = g;
		frameNo++;
		if (cv == null) {
			return;
		}
		for (int i = 0; i < nk; i++) {
			if (kPending[i] && frameNo - kSince[i] >= 2) {
				kPending[i] = false;
				cv.keyReleased(kCode[i]);
			} else if (kCount[i] > 0) {
				cv.keyPressed(kCode[i]); // the game clears keys on some screens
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
			cv.keyPressed(joyApplied);
		}
	}

	/** End of b.paint(); state is the game's current screen (b.i). */
	static void draw(int state) {
		Graphics g = gfx;
		if (state != screen) {
			if (screen == MATCH || state == MATCH) {
				releaseAll();
			}
			screen = state;
		}
		if (!used || state != MATCH || g == null) {
			return;
		}
		try {
			if (btnImg == null) {
				build();
			}
			g.setClip(0, 0, W, H);
			g.drawImage(joyBase, jcx - JOY_R, jcy - JOY_R, 20);
			int dx = kx - jcx;
			int dy = ky - jcy;
			int d2 = dx * dx + dy * dy;
			if (d2 > JOY_R * JOY_R) {
				int d = isqrt(d2);
				dx = dx * JOY_R / d;
				dy = dy * JOY_R / d;
			}
			g.drawImage(joyKnob, jcx + dx - KNOB_R, jcy + dy - KNOB_R, 20);
			g.setFont(font);
			int fh = font.getHeight();
			for (int i = 0; i < NB; i++) {
				boolean on = btnDown[i] || (i == B_SPRINT && pulse > 0);
				g.drawImage(on ? btnImgOn[i] : btnImg[i], BX[i] - BR[i], BY[i] - BR[i], 20);
				String s = BLABEL[i];
				int ty = BY[i] - fh / 2;
				g.setColor(0x000000);
				g.drawString(s, BX[i] + 1, ty + 1, 17);
				g.setColor(0xFFFFFF);
				g.drawString(s, BX[i], ty, 17);
			}
		} catch (Throwable t) {
			used = false; // never break the game because of the overlay
		}
	}

	// =====================================================================
	// Internals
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

	private static int hitButton(int x, int y) {
		int best = -1;
		int bestD = 0;
		for (int i = 0; i < NB; i++) {
			int dx = x - BX[i];
			int dy = y - BY[i];
			int r = BR[i] + 9;
			int d = dx * dx + dy * dy;
			if (d <= r * r && (best < 0 || d < bestD)) {
				best = i;
				bestD = d;
			}
		}
		return best;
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
		kx = jcx = JOY_DEF_X;
		ky = jcy = JOY_DEF_Y;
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

	private static void build() {
		font = Font.getFont(0, 1, 8); // system, bold, small
		btnImg = new Image[NB];
		btnImgOn = new Image[NB];
		for (int i = 0; i < NB; i++) {
			btnImg[i] = disc(BR[i], BCOLOR[i], 0x58, 0xB0);
			btnImgOn[i] = disc(BR[i], BCOLOR[i], 0xB0, 0xF0);
		}
		joyBase = disc(JOY_R, 0xFFFFFF, 0x30, 0x90);
		joyKnob = disc(KNOB_R, 0xFFFFFF, 0x90, 0xD0);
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

	private static int clamp(int v, int lo, int hi) {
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
