import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Draws a World: night sky, skyline of domes and towers, roofs, people, effects. */
final class Draw {
	// sky top, sky bottom, far skyline, near skyline, building, accent
	private static final int[][] PAL = {
			{0x070B1E, 0x24366E, 0x1A2650, 0x131B3C, 0x222B4E, 0x35E8D8}, {0x140A26, 0x7A3A5C, 0x40234F, 0x2A173A, 0x3A2748, 0xFFB03A},
			{0x041418, 0x1F6A6E, 0x12444C, 0x0C2E36, 0x1D3A44, 0x7FF6A0}, {0x0A1014, 0x4A6A5A, 0x26403A, 0x182A28, 0x2C3A3C, 0xFFD24A},
			{0x12040C, 0x7A1A30, 0x3E1024, 0x260A18, 0x2E1626, 0xFF4A6A}};
	// wall materials of a chapter: 0 = panels, 2 = rusty metal; light of the chapter for each (128 = unchanged)
	private static final int[][] WALL = {{0, 0x96A0C0, 0, 0xA08CB4}, {0, 0xC08C90, 2, 0xB48C78}, {0, 0x7CB4B0, 2, 0x6EA0A0}, {2, 0x90A890, 0, 0x90B4A0}, {0, 0xB47080, 2, 0xA05A64}};
	static final float TILE = 88, EDGE = 13; // two windows; height of the roof edge
	static Image sky, far, near, glowT, glowY, glowV, edge, side, under, fog;
	private static final Image[] wall = new Image[2], lit = new Image[2];
	static int built = -1, bw, bh;
	private static int tile;

	static void prepare(int ch, int lights) {
		int id = ch * 16 + lights;
		if (built == id && bw == Gfx.W && bh == Gfx.H) return;
		sky = far = near = edge = null;
		wall[0] = wall[1] = lit[0] = lit[1] = null;
		Art.free();
		Art.size();
		built = id;
		bw = Gfx.W;
		bh = Gfx.H;
		int[] p = PAL[ch];
		// sky: covers the screen, the moon stays visible
		Image m = Art.load("k" + ch + ".jpg");
		int iw = m.getWidth(), ih = m.getHeight();
		float q = Math.max((float) bw / iw, (float) bh / ih);
		float sw = bw / q, sh = bh / q;
		sky = Image.createRGBImage(Art.scale(m, (iw - sw) * 0.92f, (ih - sh) / 2, sw, sh, bw, bh), bw, bh, false);
		far = strip("f0.png", 430, Gfx.mix(p[2], p[1], 0.25f), Gfx.mix(p[1], 0xFFFFFF, 0.1f), lights, 0.35f);
		near = strip(ch == 3 ? "f2.png" : "f1.png", 470, Gfx.mix(p[3], 0, 0.45f), Gfx.mix(p[3], p[1], 0.62f), lights, 0.75f);
		tile = Gfx.S(TILE / 2) * 2;
		for (int i = 0; i < 2; i++) {
			int k = WALL[ch][i * 2], c = WALL[ch][i * 2 + 1];
			if (i == 1 && k == WALL[ch][0] && c == WALL[ch][1]) break;
			wall[i] = tint("w" + k + ".jpg", tile, tile, c);
			lit[i] = tint("w" + (k + 1) + ".jpg", tile, tile, Gfx.mix(c, 0xA0A0A0, 0.5f));
		}
		edge = tint("edge.jpg", Gfx.S(EDGE * 440 / 64), Gfx.S(EDGE), Gfx.mix(WALL[ch][1], 0x606468, 0.5f));
		side = ramp(Gfx.S(12), 64, 0, 0xB0, true);
		under = ramp(64, Gfx.S(9), 0xA0, 0, false);
		fog = ramp(64, Gfx.S(70), 0, 0xE0, false);
		if (glowT == null || glowT.getWidth() != Gfx.S(26) * 2) {
			glowT = Gfx.disc(Gfx.S(26), 0x35E8D8, 0x90, 0, true);
			glowY = Gfx.disc(Gfx.S(26), 0xFFC24A, 0xA0, 0, true);
			glowV = Gfx.disc(Gfx.S(26), 0x9A4BFF, 0xA0, 0, true);
		}
	}

	/** Black, from one transparency to another. */
	private static Image ramp(int w, int h, int a0, int a1, boolean across) {
		int[] px = new int[w * h];
		for (int i = 0; i < px.length; i++) {
			int k = across ? i % w : i / w, n = across ? w : h;
			px[i] = a0 + (a1 - a0) * k / n << 24 | 0x04060C;
		}
		return Image.createRGBImage(px, w, h, true);
	}

	/** Scaled picture in the light of the chapter. */
	private static Image tint(String n, int w, int h, int c) {
		Image m = Art.load(n);
		int[] px = Art.scale(m, 0, 0, m.getWidth(), m.getHeight(), w, h);
		int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		for (int i = 0; i < px.length; i++) {
			int q = px[i], R = (q >> 16 & 255) * r >> 7, G = (q >> 8 & 255) * g >> 7, B = (q & 255) * b >> 7;
			px[i] = (R > 255 ? 255 : R) << 16 | (G > 255 ? 255 : G) << 8 | (B > 255 ? 255 : B);
		}
		return Image.createRGBImage(px, w, h, false);
	}

	/** A skyline layer: the picture holds shades, here they get the colours of the chapter. */
	private static Image strip(String n, float w, int dark, int light, int lights, float glow) {
		Image m = Art.load(n);
		int iw = (int) (w * Gfx.z), ih = iw * m.getHeight() / m.getWidth();
		int[] px = Art.scale(m, 0, 0, m.getWidth(), m.getHeight(), iw, ih);
		int[] ramp = new int[256];
		for (int i = 0; i < 256; i++) {
			ramp[i] = Gfx.mix(dark, light, i / 255f);
			if (i > 225) ramp[i] = Gfx.mix(ramp[i], 0xFFD98A, glow * (0.25f + lights * 0.15f) * (i - 225) / 30f);
		}
		for (int i = 0; i < px.length; i++) px[i] = px[i] & 0xFF000000 | ramp[px[i] & 255];
		return Image.createRGBImage(px, iw, ih, true);
	}

	/** Every second copy is mirrored, so the ends always meet. */
	private static void layer(Image im, float par, float camX, int y) {
		int w = im.getWidth(), h = im.getHeight(), o = (int) (camX * par * Gfx.z) % (w * 2);
		if (o < 0) o += w * 2;
		boolean flip = false;
		for (int x = -o; x < Gfx.W; x += w, flip = !flip) {
			if (x + w <= 0) continue;
			if (flip) Gfx.g.drawRegion(im, 0, 0, w, h, 2, x, y, 20);
			else Gfx.g.drawImage(im, x, y, 20);
		}
	}

	static void backdrop(int ch, float camX, float camY) {
		Graphics g = Gfx.g;
		g.drawImage(sky, 0, 0, 20);
		int lift = (int) ((-camY - Gfx.vh * 0.9f) * 0.07f * Gfx.z);
		int fy = Gfx.H - far.getHeight() - Gfx.S(28) + lift;
		layer(far, 0.12f, camX, fy);
		int ny = Gfx.H - near.getHeight() + Gfx.S(6) + lift * 2;
		int fb = fy + far.getHeight();
		g.setColor(Gfx.mix(PAL[ch][2], PAL[ch][1], 0.25f));
		if (fb < Gfx.H) g.fillRect(0, fb, Gfx.W, Gfx.H - fb);
		layer(near, 0.3f, camX, ny);
		int nb = ny + near.getHeight();
		g.setColor(Gfx.mix(PAL[ch][3], 0, 0.45f));
		if (nb < Gfx.H) g.fillRect(0, nb, Gfx.W, Gfx.H - nb);
	}

	private static void glow(Image im, float x, float y) {
		int gx = Gfx.X(x), gy = Gfx.Y(y), h = im.getWidth() / 2;
		if (gx > -h && gx < Gfx.W + h) Gfx.g.drawImage(im, gx - h, gy - h, 20);
	}

	private static boolean vis(float x, float m) {
		return x > Gfx.cx - m && x < Gfx.cx + Gfx.vw + m;
	}

	static void world(World w) {
		int[] p = PAL[w.ch];
		backdrop(w.ch, Gfx.cx, Gfx.cy);
		street(w, p);
		for (int i = 0; i < w.ns; i++) {
			if (w.sk[i] == 0 && vis(w.sx[i] + w.sw[i] / 2, w.sw[i] / 2 + 20)) building(w, i, p);
		}
		for (int i = 0; i < w.nc; i++) if (vis(w.cxs[i], 30)) lamp(w, i);
		if (w.boss == null && vis(w.exitX, 60)) exit(w);
		for (int i = 0; i < w.ns; i++) {
			if (w.sk[i] != 0 && vis(w.sx[i], 110)) crate(w, i, p);
		}
		for (int i = 0; i < w.no; i++) if (vis(w.ox[i], 60)) objective(w, i);
		for (int i = 0; i < w.na; i++) if (vis(w.ax[i], 40)) anchor(w, i, p);
		for (int i = 0; i < w.nsh; i++) {
			if (!w.got[i] && vis(w.hx[i], 10)) {
				float b = (float) Math.sin(w.time * 0.12 + i) * 1.6f;
				Art.spr(Atlas.SHARD, w.hx[i], w.hy[i] + b, 0, 1, (w.time + i * 5) % 60 < 3 ? Art.WHITE : 0);
			}
		}
		for (int i = 0; i < 8; i++) {
			if (w.pt[i] > 0 && (w.pt[i] > 60 || (w.time & 2) == 0)) heart(w.px[i], w.py[i] + (float) Math.sin(w.time * 0.15) * 2, 5);
		}
		for (int i = 0; i < w.foes.size(); i++) {
			Foe f = (Foe) w.foes.elementAt(i);
			if (vis(f.x, 40)) foe(w, f);
		}
		if (w.boss != null && !w.bossDone && vis(w.boss.x, 80)) boss(w);
		if (w.locked) {
			barrier(w, w.arena0);
			barrier(w, w.arena1);
		}
		hero(w);
		for (int i = 0; i < World.NB; i++) {
			if (w.bl[i] <= 0 || !vis(w.bx[i], 20)) continue;
			float x = w.bx[i], y = w.by[i];
			if (w.bt[i] == 2) {
				glow(glowV, x, y - 8);
				Gfx.tri(x - 9, y, x + 9, y, x + (w.bvx[i] > 0 ? 6 : -6), y - 17, 0x8A4BFF);
				Gfx.tri(x - 5, y, x + 5, y, x + (w.bvx[i] > 0 ? 3 : -3), y - 10, 0xE0C8FF);
			} else if (w.bt[i] == 1) {
				Art.spr(Atlas.BOMB, x, y, w.time * 0.3f, 1, (w.time & 4) == 0 ? Art.RED : 0);
			} else {
				glow(glowV, x, y);
				Gfx.circ(x, y, 3, 0xE0A8FF);
				Gfx.circ(x, y, 1.6f, 0xFFFFFF);
			}
		}
		for (int i = 0; i < World.NP; i++) {
			if (w.ql[i] > 0) {
				float s = w.qs[i] * (w.ql[i] > 6 ? 1 : w.ql[i] / 6f);
				Gfx.rect(w.qx[i] - s / 2, w.qy[i] - s / 2, s, s, w.qc[i]);
			}
		}
		for (int i = 0; i < 6; i++) {
			if (w.fl[i] > 0) Gfx.textS(w.ft[i], Gfx.X(w.fx[i]), Gfx.Y(w.fy[i]), Gfx.ts, 0xFFE28A, 1);
		}
	}

	static float abs(float v) {
		return v < 0 ? -v : v;
	}

	private static void street(World w, int[] p) {
		if (Gfx.cy + Gfx.vh < -8) return;
		int c = w.ch == 3 ? 0x0C2A30 : 0x0A0C14;
		Gfx.rect(Gfx.cx, -6, Gfx.vw + 2, 200, c);
		for (int i = 0; i < 9; i++) {
			float x = (float) (((i * 83 + w.time * (w.ch == 3 ? 0.4 : 3)) % 760)) - Gfx.cx * 1 % 760;
			while (x < 0) x += 760;
			if (x > Gfx.vw) continue;
			if (w.ch == 3) Gfx.rect(Gfx.cx + x, -2 + i % 3 * 4, 18, 1, 0x2F6A70);
			else {
				Gfx.rect(Gfx.cx + x, 2 + i % 2 * 7, 9, 2, (i & 1) == 0 ? 0xC8543A : 0xC8B070);
			}
		}
		Gfx.rect(Gfx.cx, -7, Gfx.vw + 2, 1.4f, Gfx.mix(c, p[5], 0.35f));
	}

	private static void building(World w, int i, int[] p) {
		float x = w.sx[i], y = w.sy[i], bw2 = w.sw[i];
		int seed = i * 7919 + w.ch * 31, k = wall[1] != null && (i * 5 + w.ch) % 3 == 0 ? 1 : 0;
		float gl = w.glow[i];
		Graphics g = Gfx.g;
		// roof furniture behind the action
		int f = seed & 3;
		float fx2 = x + bw2 * (0.24f + (seed >> 3 & 3) * 0.16f);
		if (f == 1) Art.spr(Atlas.TANK, fx2, y + 1, 0, 1, Art.FAR);
		else if (f == 2) Art.spr(Atlas.DOME, fx2, y + 1, 0, 1, Art.FAR);
		else {
			int dark = Gfx.mix(p[4], 0, 0.45f), n = f == 0 ? 1 : 2;
			for (int q = 0; q < n; q++) {
				float ax = fx2 + q * 14, top = y - 46 + q * 15;
				Gfx.rect(ax, top, 1.6f, y - top, dark);
				Gfx.rect(ax - 6, top + 8, 13, 1.2f, dark);
				Gfx.rect(ax - 4, top + 13, 9, 1.2f, dark);
				Gfx.circ(ax + 0.8f, top - 1, 1.8f, (w.time + seed + q * 9 & 31) < 16 ? 0xFF4A4A : 0x5A1A1A);
			}
		}
		int x0 = Gfx.X(x), x1 = Gfx.X(x + bw2), y0 = Gfx.Y(y + EDGE - 1), y1 = Gfx.Y(-6);
		int l = Math.max(x0, 0), r = Math.min(x1, Gfx.W), t = Math.max(y0, 0), b = Math.min(y1, Gfx.H);
		if (r > l && b > t) {
			g.setClip(l, t, r - l, b - t);
			Image a = wall[k], on = lit[k];
			int half = tile / 2, c0 = (l - x0) / half, r0 = (t - y0) / half;
			for (int yy = y0 + r0 / 2 * tile; yy < b; yy += tile) {
				for (int xx = x0 + c0 / 2 * tile; xx < r; xx += tile) g.drawImage(a, xx, yy, 20);
			}
			for (int c = c0; x0 + c * half < r; c++) {
				for (int q = r0; y0 + q * half < b; q++) {
					int h = (seed + c * 57 + q * 131) * 40503 >> 5 & 127;
					if (h < 8 || h < 88 * gl) g.drawRegion(on, (c & 1) * half, (q & 1) * half, half, half, 0, x0 + c * half, y0 + q * half, 20);
				}
			}
			for (int xx = l; xx < r; xx += 64) g.drawImage(under, xx, y0, 20);
			for (int yy = t; yy < b; yy += 64) g.drawImage(side, x1 - side.getWidth(), yy, 20);
			for (int xx = l; xx < r; xx += 64) g.drawImage(fog, xx, y1 - fog.getHeight(), 20);
		}
		// roof edge with its tiles
		x0 = Gfx.X(x - 3);
		x1 = Gfx.X(x + bw2 + 3);
		y0 = Gfx.Y(y);
		l = Math.max(x0, 0);
		r = Math.min(x1, Gfx.W);
		if (r > l) {
			int ew = edge.getWidth();
			g.setClip(l, 0, r - l, Gfx.H);
			for (int xx = x0 - (seed & 63) * ew / 64; xx < r; xx += ew) if (xx + ew > l) g.drawImage(edge, xx, y0, 20);
			g.setClip(0, 0, Gfx.W, Gfx.H);
			int e = edge.getHeight();
			g.setColor(0x05070C);
			g.fillRect(l, y0 + e - 1, r - l, 1);
			if (x0 >= 0) g.fillRect(x0, y0, 1, e);
			if (x1 <= Gfx.W) g.fillRect(x1 - 1, y0, 1, e);
			Gfx.rect(x - 3, y - 0.4f, bw2 + 6, 1.3f, Gfx.mix(0xC8D0DC, p[5], gl));
		}
		g.setClip(0, 0, Gfx.W, Gfx.H);
	}

	private static void crate(World w, int i, int[] p) {
		float x = w.sx[i], y = w.sy[i], a = w.sw[i], h = w.sh[i];
		if (w.sk[i] == 2) { // walkway on cables
			Gfx.limb(x + 4, y, x + a / 2, y - 60, 0.5f, 0.5f, 0x3A4252);
			Gfx.limb(x + a - 4, y, x + a / 2, y - 60, 0.5f, 0.5f, 0x3A4252);
			Gfx.g.drawImage(Art.box(Atlas.BEAM, Gfx.S(a + 4), Gfx.S(14)), Gfx.X(x - 2), Gfx.Y(y - 1), 20);
			return;
		}
		Gfx.g.drawImage(Art.box(Atlas.AC, Gfx.S(a + 2), Gfx.S(h + 1)), Gfx.X(x - 1), Gfx.Y(y - 0.5f), 20);
	}

	private static void anchor(World w, int i, int[] p) {
		float x = w.ax[i], y = w.ay[i], b = (float) Math.sin(w.time * 0.06 + i) * 1.5f;
		boolean on = w.target == i || w.anchor == i;
		if (w.amp[i] > 0) Gfx.rect(w.abase[i] - w.amp[i] - 8, y - 15, w.amp[i] * 2 + 16, 2, 0x5A6478);
		glow(on ? glowT : glowY, x, y + b);
		Art.spr(Atlas.LANTERN, x, y + b, 0, 1, 0);
		if (on) Gfx.quad(x, y - 5 + b, x + 3.6f, y + b, x, y + 5 + b, x - 3.6f, y + b, 0xB8FFF8);
		if (w.target == i) {
			float s = 11 + (float) Math.sin(w.time * 0.3) * 1.5f;
			for (int k = 0; k < 4; k++) {
				float dx = (k & 1) == 0 ? s : -s, dy = k < 2 ? s : -s;
				Gfx.limb(x + dx, y + dy, x + dx * 0.55f, y + dy, 0.7f, 0.7f, 0x7FF6FF);
				Gfx.limb(x + dx, y + dy, x + dx, y + dy * 0.55f, 0.7f, 0.7f, 0x7FF6FF);
			}
		}
	}

	private static void lamp(World w, int i) {
		float x = w.cxs[i], y = w.cys[i];
		if (w.con[i]) glow(glowT, x, y - 38);
		Art.spr(Atlas.LAMP, x, y + 0.5f, 0, 1, w.con[i] ? 0 : Art.FAR);
	}

	private static void exit(World w) {
		float x = w.exitX, y = w.exitY;
		boolean open = w.left() == 0;
		int c = open ? 0x35E8D8 : 0x5A3A4A;
		for (int i = 0; i < 7; i++) {
			float t = (w.time * 2.4f + i * 26) % 180;
			float s = 13 + (float) Math.sin(i * 2 + w.time * 0.1) * 5;
			Gfx.rect(x - s, y - t - 6, s * 2, 1.6f, Gfx.mix(c, PAL[w.ch][1], t / 200));
		}
		if (open) glow(glowT, x, y - 14);
		Gfx.ell(x, y, 20, 3.4f, c);
		Gfx.ell(x, y, 13, 2, open ? 0xE8FFFF : 0x2A1A22);
	}

	private static void objective(World w, int i) {
		float x = w.ox[i], y = w.oy[i];
		float sh = w.ot[i] > 0 ? (w.ot[i] & 1) * 3 - 1.5f : 0;
		if (w.ch == 1) { // captive in a light cage
			boolean free = w.ohp[i] <= 0;
			float hop = free ? abs((float) Math.sin(w.time * 0.2)) * 5 : 0;
			Art.spr(free ? Atlas.HAPPY : Atlas.SCARED, x, y - hop, 0, w.x > x ? 1 : -1, 0);
			if (!free) {
				glow(glowV, x, y - 22);
				Art.spr(Atlas.CAGE, x + sh, y + 1, 0, 1, w.ot[i] > 4 ? Art.WHITE : 0);
			}
			return;
		}
		boolean dead = w.ohp[i] <= 0;
		Art.spr(dead ? Atlas.BROKEN : Atlas.GENER, x + sh, y + 1, 0, 1, w.ot[i] > 4 ? Art.WHITE : 0);
		if (dead) {
			if (w.time % 9 == i) w.spark(x, y - 30, 1, 0xFF8A3A);
			return;
		}
		glow(glowV, x, y - 17);
		Gfx.rect(x - 13, y - 39, 26, 4, 0x1A0A14);
		Gfx.rect(x - 12, y - 38, 24 * w.ohp[i] / 6f, 2, 0xFF5A6A);
	}

	private static void barrier(World w, float x) {
		float y = w.boss.home;
		for (int i = 0; i < 12; i++) {
			float o = (float) Math.sin(w.time * 0.4 + i * 1.3) * 3;
			Gfx.limb(x + o, y - i * 18, x - o, y - i * 18 - 18, 0.9f, 0.9f, (i + w.time / 3 & 1) == 0 ? 0xFF4A6A : 0x9A4BFF);
		}
	}

	static void heart(float x, float y, float s) {
		int w = Gfx.S(s * 2.5f);
		Image m = Art.box(Atlas.HEART, w, w * 8 / 9);
		Gfx.g.drawImage(m, Gfx.X(x) - w / 2, Gfx.Y(y) - m.getHeight() / 2, 20);
	}

	private static void foe(World w, Foe f) {
		int var = f.hurt > 0 && (w.time & 2) == 0 ? Art.WHITE : 0;
		if (f.type == Foe.DRONE) {
			Art.spr(Atlas.DRONE, f.x, f.y, -0.12f * World.clamp(abs(f.vx), 0, 1.5f), f.dir, var);
			if (f.t > 12) Gfx.circ(f.x + f.dir * 9, f.y + 0.5f, 2 + (w.time & 1), 0xFF4A4A);
			return;
		}
		int st = f.type == Foe.THUG ? Fig.THUG : f.type == Foe.GUN ? Fig.GUN : Fig.HEAVY;
		float[] p;
		float sp = 0.4f;
		if (f.stun > 0) {
			p = Fig.pose(-0.35f, 1.9f, 2.6f, -1.6f, -1, 0.5f, 0.1f, -0.2f, -0.6f, 1);
		} else if (f.hurt > 0) {
			p = Fig.pose(-0.5f, 1.2f, 1.8f, -1, -0.4f, 0.4f, 0.2f, -0.3f, -0.6f, 1);
		} else if (f.st == 1) {
			if (st == Fig.GUN) {
				p = Fig.pose(0.05f, 1.5f, 1.55f, 1.2f, 1.7f, 0.35f, 0.1f, -0.35f, -0.5f, 0.5f);
			} else {
				int hit = st == Fig.HEAVY ? 19 : 12;
				p = f.t < hit ? Fig.pose(-0.25f, -2.4f, -2.7f, 0.6f, 1.4f, 0.3f, 0, -0.4f, -0.7f, 1)
						: Fig.pose(0.45f, 1.5f, 1.3f, -0.6f, 0.1f, 0.7f, 0.2f, -0.6f, -0.8f, 1.5f);
				sp = f.t < hit ? 0.35f : 0.8f;
			}
		} else if (abs(f.vx) > 0.3f) {
			p = Fig.run(f.anim * 1.5f, abs(f.vx) > 1.4f ? 0.8f : 0.5f);
			if (st != Fig.THUG) {
				p[1] = 0.7f;
				p[2] = 1.5f;
			}
		} else {
			float b = (float) Math.sin(w.time * 0.1 + f.lo) * 0.08f;
			p = Fig.pose(0.05f, 0.5f + b, 1.5f + b, -0.2f, 0.6f, 0.18f, 0.05f, -0.2f, -0.3f, 0);
		}
		Fig.blend(f.pose, p, sp);
		Fig.draw(st, f.x, f.y, f.dir, f.pose, f.ground, var, false, w.time);
		if (f.type == Foe.GUN && f.st == 1 && f.t < 24 && (w.time & 1) == 0) {
			Gfx.line(Fig.handX + f.dir * 8, Fig.handY, Fig.handX + f.dir * 230, Fig.handY + (w.y - f.y) * 0.8f, 0xFF4A4A);
		}
		if (f.st == 1 && f.t < 12) Gfx.textS("!", Gfx.X(f.x), Gfx.Y(f.y - 48), Gfx.ts, 0xFF5A5A, 1);
		if (f.stun > 0) {
			for (int k = 0; k < 3; k++) {
				float a = w.time * 0.25f + k * 2.1f;
				Gfx.circ(f.x + (float) Math.cos(a) * 9, f.y - f.h() - 5 + (float) Math.sin(a) * 2.4f, 1.3f, 0xFFE28A);
			}
		}
	}

	private static void boss(World w) {
		Foe f = w.boss;
		if (f.type == Foe.EAGLE) {
			if (f.st == 9 && f.t > 78) return;
			Fig.eagle(f, f.awake || w.locked ? w.time : 0);
			if (f.st == 1) glow(glowV, f.tx, f.home - 4);
			if (f.st == 1) Gfx.ell(f.tx, f.home, 22, 3, 0xFF4A4A);
			return;
		}
		if (f.st == 3) { // teleport: a shrinking and growing slit
			float s = abs(f.t - 11) * 1.3f;
			glow(glowV, f.x, f.y - 18);
			Gfx.ell(f.x, f.y - 18, s, 22, 0x2A1450);
			Gfx.ell(f.x, f.y - 18, s * 0.4f, 18, 0xB87AFF);
			return;
		}
		float[] p;
		if (f.st == 9) p = Fig.pose(0.9f, 0.4f, 0.8f, 0.3f, 0.6f, 1.4f, -0.3f, 0.2f, -1.5f, 6);
		else if (f.st == 1) p = f.t < 14 ? Fig.pose(-0.2f, -1.6f, -1, 1, 1.8f, 0.6f, -0.2f, -0.5f, -0.9f, 3)
				: Fig.pose(0.9f, 1.8f, 1.7f, -1.2f, -1.1f, 1.1f, 0.6f, -0.9f, -1.1f, 3);
		else if (f.st == 2) p = f.t % 18 < 10 ? Fig.pose(-0.1f, 2.7f, 3, 2.6f, 3.1f, 0.3f, 0.1f, -0.3f, -0.4f, 0)
				: Fig.pose(0.5f, 0.9f, 0.5f, 0.6f, 0.2f, 0.8f, -0.1f, -0.6f, -1, 4);
		else if (f.st == 4) p = Fig.pose(0.1f, 1.6f, 1.6f, -1.3f, -1.5f, 0.3f, -0.4f, -0.2f, -0.7f, 0);
		else if (f.st == 5) p = Fig.pose(0.75f, 0.5f, 0.1f, 0.4f, 0, 0.9f, -0.2f, -0.3f, -1.1f, 4 + (float) Math.sin(w.time * 0.4) * 0.8f);
		else p = Fig.run(f.anim * 1.1f, 0.6f);
		Fig.blend(f.pose, p, 0.4f);
		glow(glowV, f.x, f.y - 20);
		Fig.draw(Fig.ZULMAT, f.x, f.y, f.dir, f.pose, f.st != 4, f.hurt > 0 ? Art.WHITE : 0, false, w.time);
		if (f.st == 2 || f.st == 4) {
			Gfx.circ(Fig.handX, Fig.handY, 3.4f, 0x8A4BFF);
			Gfx.circ(Fig.handX, Fig.handY, 1.7f, 0xE8D8FF);
		}
		if (f.st == 5) Gfx.textS("HIT!", Gfx.X(f.x), Gfx.Y(f.y - 66), Gfx.ts, 0x7FF6A0, 1);
	}

	private static final float[] hp = new float[10];

	static void hero(World w) {
		if (w.falling && w.deadT < 12) return;
		if (w.inv > 0 && w.inv < 900 && w.deadT == 0 && (w.time & 2) == 0 && w.hurtT == 0) return;
		float[] p;
		float sp = 0.45f;
		boolean stand = w.ground;
		if (w.hp <= 0 && w.deadT > 0) {
			p = Fig.pose(-1.3f, -0.6f, -0.4f, 0.8f, 0.6f, 0.5f, 0.2f, 0.1f, -0.3f, 9);
		} else if (w.won && w.wonT > 8 && w.ground) {
			p = Fig.pose(-0.08f, 2.9f, 3, -0.7f, 0.9f, 0.25f, 0.05f, -0.25f, -0.3f, 0);
		} else if (w.hurtT > 0) {
			p = Fig.pose(-0.6f, 1.4f, 2, -1.2f, -0.6f, 0.7f, 0.1f, -0.2f, -0.8f, 0);
			sp = 0.7f;
		} else if (w.swing) {
			float dx = w.ax[w.anchor] - w.x, dy = w.y - 24 - w.ay[w.anchor];
			float a = dx * w.dir / (abs(dy) + abs(dx) + 1) * 1.35f;
			float t = World.clamp(w.vx * w.dir * 0.09f, -0.3f, 0.9f);
			p = Fig.pose(a, 3.14f, 3.14f, w.atkT > 0 ? 1.6f : 2.4f, 2.9f, 0.6f + t * 0.4f, -0.3f + t * 0.5f, -0.1f - t * 0.3f, -0.9f, 0);
			if (w.atkT > 0) p[5] = p[6] = 1.6f;
			sp = 0.5f;
		} else if (w.atkT > 0) {
			boolean out = w.atkT < 8;
			if (w.atkN == 0) p = out ? Fig.pose(0.4f, 1.55f, 1.55f, -0.7f, 0.4f, 0.8f, 0.1f, -0.6f, -0.9f, 1) : Fig.pose(-0.1f, -0.9f, 0.8f, 0.8f, 1.8f, 0.3f, 0, -0.3f, -0.6f, 1);
			else if (w.atkN == 1) p = out ? Fig.pose(0.55f, -0.5f, 0.7f, 1.6f, 1.6f, 0.5f, 0, -0.8f, -1, 1) : Fig.pose(0, 0.9f, 1.9f, -0.9f, 0.5f, 0.3f, 0, -0.3f, -0.6f, 1);
			else p = out ? Fig.pose(-0.55f, -0.7f, 0.2f, 1.1f, 1.9f, 1.5f, 1.5f, -0.35f, -0.4f, 0) : Fig.pose(0.1f, 0.8f, 1.7f, 0.5f, 1.4f, 1, -0.8f, -0.2f, -0.4f, 0);
			sp = 0.7f;
		} else if (w.yankT > 0 && w.yank != null) {
			p = Fig.pose(0.15f, 1.5f, 1.5f, -0.9f, 0.3f, 0.6f, 0.1f, -0.6f, -0.9f, 1);
		} else if (w.onWall) {
			float c = (float) Math.sin(w.runPhase * 1.6f);
			p = Fig.pose(0.12f, 2.3f + c * 0.6f, 2.7f + c * 0.4f, 2.3f - c * 0.6f, 2.7f - c * 0.4f, 0.9f - c * 0.5f, -0.3f - c * 0.3f, 0.9f + c * 0.5f, -0.3f + c * 0.3f, 0);
		} else if (!w.ground) {
			if (w.vy < 0) p = Fig.pose(0.25f, 2.2f, 2.6f, -0.7f, 0.2f, 1, -0.5f, -0.3f, -1, 0);
			else p = Fig.pose(0.1f, 1.9f, 2.2f, -1.7f, -2, 0.7f, -0.2f, -0.2f, -0.7f, 0);
			sp = 0.3f;
		} else if (w.landT > 0) {
			p = Fig.pose(0.5f, 0.2f, 0.5f, -0.8f, -0.4f, 1.2f, -0.5f, 0.1f, -1.3f, 0);
		} else if (abs(w.vx) > 0.6f) {
			p = Fig.run(w.runPhase, abs(w.vx) > 3 ? 1 : 0.65f);
			sp = 0.7f;
		} else {
			float b = (float) Math.sin(w.time * 0.09) * 0.07f;
			p = Fig.pose(0.08f, 0.25f + b, 0.9f + b, -0.35f - b, 0.35f, 0.28f, 0.02f, -0.22f, -0.38f, 0.4f);
		}
		Fig.blend(hp, p, sp);
		// scarf behind the body
		for (int i = 1; i < 7; i++) Gfx.limb(w.scX[i - 1], w.scY[i - 1], w.scX[i], w.scY[i], 3.3f - i * 0.22f, 3.1f - i * 0.22f, 0x3A1A08);
		for (int i = 1; i < 7; i++) {
			Gfx.limb(w.scX[i - 1], w.scY[i - 1], w.scX[i], w.scY[i], 2.7f - i * 0.22f, 2.5f - i * 0.22f, i % 3 == 2 ? 0xFFD07A : 0xF08A1E);
		}
		Fig.draw(Fig.HERO, w.x, w.y, w.dir, hp, stand, w.hurtT > 5 ? Art.RED : 0, w.swing || w.onWall || w.yankT > 0, w.time);
		if (w.swing) rope(Fig.handX, Fig.handY, w.ax[w.anchor], w.ay[w.anchor], w.time);
		else if (w.yankT > 0 && w.yank != null) rope(Fig.handX, Fig.handY, w.yank.x, w.yank.y - 16, w.time);
		if (w.atkT > 2 && w.atkT < 8) {
			float x = w.x + w.dir * 20, y = w.y - (w.atkN == 2 ? 15 : 22);
			for (int i = 0; i < 4; i++) {
				Gfx.limb(x - w.dir * 12, y - 9 + i * 6, x + w.dir * (6 - abs(i - 1.5f) * 4), y - 6 + i * 4, 0.3f, 1.1f, i == 1 || i == 2 ? 0xE8FFFF : 0x35E8D8);
			}
		}
	}

	/** The light line: a bright core with a shimmer running along it. */
	private static void rope(float x0, float y0, float x1, float y1, int t) {
		Gfx.limb(x0, y0, x1, y1, 1.2f, 1.2f, 0x1A8A9A);
		Gfx.limb(x0, y0, x1, y1, 0.5f, 0.5f, 0xC8FFFF);
		for (int i = 0; i < 3; i++) {
			float k = (t * 0.07f + i / 3f) % 1;
			Gfx.circ(x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, 1.9f, 0xFFFFFF);
		}
	}
}
