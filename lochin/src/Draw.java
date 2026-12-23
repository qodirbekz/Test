import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Draws a World: night sky, skyline of domes and towers, roofs, people, effects. */
final class Draw {
	// sky top, sky bottom, far skyline, near skyline, building, accent
	private static final int[][] PAL = {
			{0x070B1E, 0x24366E, 0x1A2650, 0x131B3C, 0x222B4E, 0x35E8D8}, {0x140A26, 0x7A3A5C, 0x40234F, 0x2A173A, 0x3A2748, 0xFFB03A},
			{0x041418, 0x1F6A6E, 0x12444C, 0x0C2E36, 0x1D3A44, 0x7FF6A0}, {0x0A1014, 0x4A6A5A, 0x26403A, 0x182A28, 0x2C3A3C, 0xFFD24A},
			{0x12040C, 0x7A1A30, 0x3E1024, 0x260A18, 0x2E1626, 0xFF4A6A}};
	static Image sky, far, near, glowT, glowY, glowV;
	static int built = -1, bw, bh;
	static float farW, nearW;

	static void prepare(int ch, int lights) {
		int id = ch * 16 + lights;
		if (built == id && bw == Gfx.W && bh == Gfx.H) return;
		sky = far = near = null;
		built = id;
		bw = Gfx.W;
		bh = Gfx.H;
		int[] p = PAL[ch];
		Graphics old = Gfx.g;
		float ocx = Gfx.cx, ocy = Gfx.cy;
		int oW = Gfx.W, oH = Gfx.H;
		// sky
		sky = Image.createImage(Gfx.W, Gfx.H);
		Graphics g = sky.getGraphics();
		Gfx.g = g;
		for (int y = 0; y < Gfx.H; y++) {
			g.setColor(Gfx.mix(p[0], p[1], (float) y / Gfx.H * 1.15f));
			g.drawLine(0, y, Gfx.W, y);
		}
		java.util.Random r = new java.util.Random(7 + ch);
		for (int i = 0; i < 90; i++) {
			int s = Gfx.S(r.nextInt(5) == 0 ? 1 : 0.4f);
			g.setColor(Gfx.mix(0xFFFFFF, p[1], 0.2f + r.nextFloat() * 0.6f));
			g.fillRect(r.nextInt(Gfx.W), r.nextInt(Gfx.H * 6 / 10), s, s);
		}
		int m = Gfx.S(17), mx = Gfx.W * 7 / 10, my = Gfx.H / 5;
		int moon = ch == 4 ? 0xFF8A7A : ch == 1 ? 0xFFD9A0 : 0xE8F0FF;
		for (int i = 5; i > 0; i--) {
			g.setColor(Gfx.mix(Gfx.mix(p[0], p[1], 0.3f), moon, 0.05f * (6 - i)));
			g.fillArc(mx - m - i * m / 4, my - m - i * m / 4, 2 * m + i * m / 2, 2 * m + i * m / 2, 0, 360);
		}
		g.setColor(moon);
		g.fillArc(mx - m, my - m, 2 * m, 2 * m, 0, 360);
		g.setColor(Gfx.mix(moon, p[1], 0.25f));
		g.fillArc(mx - m / 2, my - m / 2, m / 2, m / 2, 0, 360);
		g.fillArc(mx + m / 5, my + m / 6, m / 3, m / 3, 0, 360);
		for (int i = 0; i < 7; i++) { // clouds
			int cxx = r.nextInt(Gfx.W), cy = Gfx.H / 6 + r.nextInt(Gfx.H / 2);
			g.setColor(Gfx.mix(Gfx.mix(p[0], p[1], (float) cy / Gfx.H * 1.15f), 0xFFFFFF, 0.05f));
			for (int j = 0; j < 4; j++) {
				int cw = Gfx.S(30 + r.nextInt(30));
				g.fillArc(cxx + j * cw / 3, cy + r.nextInt(6) - 3, cw, Gfx.S(5), 0, 360);
			}
		}
		farW = Gfx.vw > 480 ? Gfx.vw + 60 : 480;
		nearW = Gfx.vw > 560 ? Gfx.vw + 80 : 560;
		far = strip(ch, farW, 120, p[2], 11 + ch, lights, p[5], true);
		near = strip(ch, nearW, 130, p[3], 31 + ch, lights, p[5], false);
		if (glowT == null || glowT.getWidth() != Gfx.S(26) * 2) {
			glowT = Gfx.disc(Gfx.S(26), 0x35E8D8, 0x90, 0, true);
			glowY = Gfx.disc(Gfx.S(26), 0xFFC24A, 0xA0, 0, true);
			glowV = Gfx.disc(Gfx.S(26), 0x9A4BFF, 0xA0, 0, true);
		}
		Gfx.g = old;
		Gfx.cx = ocx;
		Gfx.cy = ocy;
		Gfx.W = oW;
		Gfx.H = oH;
	}

	/** One repeating skyline layer with a transparent sky. */
	private static Image strip(int ch, float w, float h, int c, int seed, int lights, int acc, boolean dist) {
		int iw = (int) (w * Gfx.z), ih = (int) (h * Gfx.z);
		Image m = Image.createImage(iw, ih);
		Graphics g = m.getGraphics();
		Gfx.g = g;
		Gfx.cx = Gfx.cy = 0;
		int sW = Gfx.W, sH = Gfx.H;
		Gfx.W = iw;
		Gfx.H = ih;
		int key = 0xFF00FF;
		g.setColor(key);
		g.fillRect(0, 0, iw, ih);
		java.util.Random r = new java.util.Random(seed);
		float x = 0;
		int lt = Gfx.mix(c, 0xFFFFFF, 0.09f);
		while (x < w) {
			int k = r.nextInt(10);
			float bw2 = 22 + r.nextInt(30), top = 30 + r.nextInt(55);
			if (x + bw2 > w) bw2 = w - x;
			if (k < 2 && x + 46 < w) { // dome on a drum
				bw2 = 46;
				top = 56;
				int dc = Gfx.mix(c, 0x2FB8C8, dist ? 0.28f : 0.2f);
				Gfx.rect(x, top + 20, bw2, h, c);
				Gfx.rect(x + 7, top + 4, 32, 20, lt);
				Gfx.dome(x + 23, top + 6, 19, 26, dc);
				Gfx.dome(x + 19, top + 4, 8, 20, Gfx.mix(dc, 0xFFFFFF, 0.12f));
				Gfx.rect(x + 22.4f, top - 27, 1.2f, 8, dc);
				Gfx.dome(x + 23, top + 52, 9, 22, Gfx.mix(c, 0, 0.35f));
				Gfx.rect(x + 14, top + 52, 18, 40, Gfx.mix(c, 0, 0.35f));
			} else if (k == 2) { // minaret
				bw2 = 13;
				top = 14;
				Gfx.quad(x + 3.5f, top + 8, x + 9.5f, top + 8, x + 12, h, x + 1, h, c);
				Gfx.rect(x + 1.5f, top + 6, 10, 4, lt);
				Gfx.dome(x + 6.5f, top + 7, 4, 8, Gfx.mix(c, 0x2FB8C8, 0.3f));
				for (int i = 0; i < 3; i++) Gfx.rect(x + 3, top + 26 + i * 22, 7.5f, 2, Gfx.mix(c, 0x2FB8C8, 0.22f));
			} else {
				Gfx.rect(x, top, bw2, h, c);
				Gfx.rect(x, top, 1.4f, h, lt);
				if (k == 3) Gfx.rect(x + bw2 / 2, top - 16, 1, 16, c);
				if (k == 4) Gfx.tri(x, top, x + bw2, top, x + bw2 / 2, top - 14, c);
				for (float wy = top + 6; wy < h - 6; wy += 8) {
					for (float wx = x + 4; wx < x + bw2 - 4; wx += 7) {
						int q = r.nextInt(100);
						if (q < 5 + lights * 13) Gfx.rect(wx, wy, 2.6f, 3.4f, Gfx.mix(c, q % 7 == 0 ? acc : 0xFFD98A, dist ? 0.45f : 0.6f));
					}
				}
			}
			x += bw2 + (r.nextInt(3) == 0 ? 3 : 0);
		}
		Gfx.W = sW;
		Gfx.H = sH;
		return Gfx.keyed(m, key);
	}

	private static void layer(Image im, float par, float camX, int y) {
		int w = im.getWidth();
		int o = (int) (camX * par * Gfx.z) % w;
		if (o < 0) o += w;
		for (int x = -o; x < Gfx.W; x += w) Gfx.g.drawImage(im, x, y, 20);
	}

	static void backdrop(int ch, float camX, float camY) {
		Graphics g = Gfx.g;
		g.drawImage(sky, 0, 0, 20);
		int lift = (int) ((-camY - Gfx.vh * 0.5f) * 0.12f * Gfx.z);
		int fy = Gfx.H - far.getHeight() - Gfx.S(38) + lift;
		layer(far, 0.12f, camX, fy);
		int ny = Gfx.H - near.getHeight() + Gfx.S(2) + lift * 2;
		int fb = fy + far.getHeight();
		g.setColor(PAL[ch][2]);
		if (fb < Gfx.H) g.fillRect(0, fb, Gfx.W, Gfx.H - fb);
		layer(near, 0.3f, camX, ny);
		int nb = ny + near.getHeight();
		g.setColor(PAL[ch][3]);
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
				float b = (float) Math.sin(w.time * 0.12 + i) * 1.6f, s = 1.6f + abs((float) Math.sin(w.time * 0.09 + i * 0.7)) * 2;
				float x = w.hx[i], y = w.hy[i] + b;
				Gfx.quad(x, y - 5, x + s, y, x, y + 5, x - s, y, 0x2FC8E8);
				Gfx.tri(x, y - 5, x - s, y, x, y, 0xC8FBFF);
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
				Gfx.circ(x, y, 4.4f, 0x20242E);
				Gfx.circ(x, y, 2, (w.time & 2) == 0 ? 0xFF4A2A : 0xFFD24A);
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
		int seed = i * 7919 + w.ch * 31;
		int base = Gfx.mix(p[4], (seed & 4) == 0 ? p[1] : 0x101828, (seed % 5) * 0.06f);
		int dark = Gfx.mix(base, 0, 0.3f), light = Gfx.mix(base, 0xFFFFFF, 0.12f);
		Gfx.rect(x, y, bw2, 0 - y, base);
		Gfx.rect(x + bw2 - 9, y, 9, 0 - y, dark);
		Gfx.rect(x, y, 2, 0 - y, light);
		float gl = w.glow[i];
		// frieze of tiles under the roof edge
		int tile = Gfx.mix(Gfx.mix(base, 0x2FA8C0, 0.35f), p[5], 0.25f * gl);
		Gfx.rect(x, y + 8, bw2, 9, Gfx.mix(base, 0, 0.2f));
		int n0 = (int) ((Gfx.cx - x) / 12) - 1, n1 = (int) ((Gfx.cx + Gfx.vw - x) / 12) + 1;
		if (n0 < 0) n0 = 0;
		for (int k = n0; k <= n1 && k * 12 + 12 < bw2; k++) {
			float tx = x + 6 + k * 12;
			Gfx.quad(tx, y + 9, tx + 4, y + 12.5f, tx, y + 16, tx - 4, y + 12.5f, tile);
		}
		// windows with pointed arches
		int rows = (int) ((-y - 40) / 25) + 1, cols = (int) ((bw2 - 22) / 21);
		int c0 = (int) ((Gfx.cx - x - 30) / 21);
		if (c0 < 0) c0 = 0;
		int off = Gfx.mix(base, 0x04060C, 0.5f);
		for (int c = c0; c < cols; c++) {
			float wx = x + 13 + c * 21;
			if (wx > Gfx.cx + Gfx.vw) break;
			for (int r = 0; r < rows; r++) {
				float wy = y + 28 + r * 25;
				if (wy > Gfx.cy + Gfx.vh || wy > -14) break;
				int h = (seed + c * 57 + r * 131) * 40503 >> 5 & 127;
				int col = off;
				if (h < 9) col = Gfx.mix(off, 0xFFD98A, 0.35f);
				if (gl > 0 && h < 84 * gl) col = h % 9 == 0 ? Gfx.mix(p[5], 0xFFFFFF, 0.3f) : h % 3 == 0 ? 0xFFE9B0 : 0xF0B85A;
				Gfx.rect(wx, wy, 9, 11, col);
				Gfx.tri(wx, wy, wx + 9, wy, wx + 4.5f, wy - 5, col);
				Gfx.rect(wx + 4, wy - 2, 0.7f, 13, base);
				Gfx.rect(wx - 1, wy + 11, 11, 1.4f, light);
			}
		}
		// roof furniture behind the action
		int f = seed & 3;
		float fx2 = x + bw2 * (0.2f + (seed >> 3 & 3) * 0.16f);
		if (f == 0) {
			Gfx.rect(fx2, y - 34, 1.4f, 34, dark);
			Gfx.rect(fx2 - 6, y - 26, 13, 1, dark);
			Gfx.circ(fx2 + 0.7f, y - 35, 1.8f, (w.time + seed & 31) < 16 ? 0xFF4A4A : 0x5A1A1A);
		} else if (f == 1) {
			Gfx.rect(fx2, y - 6, 2, 6, dark);
			Gfx.rect(fx2 + 18, y - 6, 2, 6, dark);
			Gfx.rect(fx2 - 2, y - 24, 24, 18, dark);
			Gfx.tri(fx2 - 3, y - 24, fx2 + 23, y - 24, fx2 + 10, y - 31, base);
		} else if (f == 2) {
			Gfx.dome(fx2 + 10, y, 15, 19, Gfx.mix(base, 0x2FA8C0, 0.3f));
			Gfx.dome(fx2 + 7, y, 5, 14, Gfx.mix(base, 0x7FD8E8, 0.35f));
			Gfx.rect(fx2 + 9.5f, y - 25, 1.2f, 7, light);
		} else {
			Gfx.rect(fx2, y - 11, 18, 11, dark);
			Gfx.rect(fx2 + 3, y - 9, 12, 1.4f, light);
			Gfx.rect(fx2 + 3, y - 6, 12, 1.4f, light);
		}
		Gfx.rect(x - 3, y, bw2 + 6, 5, light);
		Gfx.rect(x - 3, y, bw2 + 6, 1.4f, Gfx.mix(light, gl > 0.1f ? p[5] : 0xFFFFFF, 0.25f + gl * 0.5f));
		Gfx.rect(x - 3, y + 5, bw2 + 6, 1.6f, dark);
	}

	private static void crate(World w, int i, int[] p) {
		float x = w.sx[i], y = w.sy[i], a = w.sw[i], h = w.sh[i];
		int c = Gfx.mix(p[4], 0xFFFFFF, 0.16f);
		if (w.sk[i] == 2) { // walkway on cables
			Gfx.line(x + 4, y, x + a / 2, y - 60, 0x5A6478);
			Gfx.line(x + a - 4, y, x + a / 2, y - 60, 0x5A6478);
			Gfx.rect(x, y, a, h, Gfx.mix(c, 0, 0.25f));
			for (float s = x + 2; s < x + a - 6; s += 12) Gfx.quad(s, y + h, s + 4, y + h, s + 9, y + 1, s + 5, y + 1, 0xE0A830);
			Gfx.rect(x, y, a, 1.6f, 0xC8D0E0);
			return;
		}
		Gfx.rect(x, y, a, h, c);
		Gfx.rect(x + a - 4, y, 4, h, Gfx.mix(c, 0, 0.35f));
		Gfx.rect(x - 1, y, a + 2, 3, Gfx.mix(c, 0xFFFFFF, 0.22f));
		float r = Math.min(a, h) * 0.32f;
		Gfx.circ(x + a / 2 - 1, y + h / 2 + 1, r, Gfx.mix(c, 0, 0.55f));
		float an = w.time * 0.2f;
		for (int k = 0; k < 3; k++) {
			float q = an + k * 2.094f;
			Gfx.limb(x + a / 2 - 1, y + h / 2 + 1, x + a / 2 - 1 + (float) Math.cos(q) * r * 0.8f, y + h / 2 + 1 + (float) Math.sin(q) * r * 0.8f, 0.8f, 1.5f, Gfx.mix(c, 0xFFFFFF, 0.1f));
		}
	}

	private static void anchor(World w, int i, int[] p) {
		float x = w.ax[i], y = w.ay[i], b = (float) Math.sin(w.time * 0.06 + i) * 1.5f;
		boolean on = w.target == i || w.anchor == i;
		if (w.amp[i] > 0) Gfx.rect(w.abase[i] - w.amp[i] - 8, y - 15, w.amp[i] * 2 + 16, 2, 0x5A6478);
		glow(on ? glowT : glowY, x, y + b);
		// a lantern held by a small balloon
		Gfx.ell(x, y - 17 + b, 9, 7.5f, Gfx.mix(p[4], 0xFFFFFF, 0.14f));
		Gfx.ell(x - 2.5f, y - 19.5f + b, 4, 3, Gfx.mix(p[4], 0xFFFFFF, 0.32f));
		Gfx.line(x - 4, y - 11 + b, x - 2, y - 5 + b, 0x8C93A8);
		Gfx.line(x + 4, y - 11 + b, x + 2, y - 5 + b, 0x8C93A8);
		Gfx.quad(x, y - 6 + b, x + 5, y + b, x, y + 6 + b, x - 5, y + b, on ? 0x35E8D8 : 0xFFC24A);
		Gfx.quad(x, y - 3 + b, x + 2.4f, y + b, x, y + 3 + b, x - 2.4f, y + b, 0xFFFFFF);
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
		if (w.con[i]) glow(glowT, x, y - 42);
		Gfx.rect(x - 1.2f, y - 38, 2.4f, 38, 0x5A6478);
		Gfx.rect(x - 4, y - 3, 8, 3, 0x5A6478);
		Gfx.quad(x, y - 49, x + 5, y - 42, x, y - 35, x - 5, y - 42, w.con[i] ? 0x35E8D8 : 0x3A4458);
		if (w.con[i]) Gfx.quad(x, y - 45, x + 2, y - 42, x, y - 39, x - 2, y - 42, 0xFFFFFF);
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
			float[] ps = free ? Fig.pose(0, 2.8f, 2.9f + 0.2f * (float) Math.sin(w.time * 0.3), 2.7f, 3, 0.15f, 0.1f, -0.15f, -0.2f, 0)
					: Fig.pose(0.2f, 0.4f, 1.6f, 0.3f, 1.5f, 0.3f, 0, -0.2f, -0.4f, 0);
			Fig.draw(Fig.CIVIL, x, y - (free ? abs((float) Math.sin(w.time * 0.2)) * 5 : 0), w.x > x ? 1 : -1, ps, 0.95f, true, 0);
			if (!free) {
				glow(glowV, x, y - 18);
				for (int k = -3; k <= 3; k++) Gfx.rect(x + k * 6 - 0.6f + sh, y - 42, 1.4f, 42, 0x9A6BFF);
				Gfx.rect(x - 20 + sh, y - 44, 41, 3, 0x5A3A9A);
				Gfx.rect(x - 20 + sh, y - 2, 41, 2, 0x5A3A9A);
			}
			return;
		}
		boolean dead = w.ohp[i] <= 0;
		Gfx.rect(x - 17 + sh, y - 26, 34, 26, dead ? 0x20242A : 0x3A4450);
		Gfx.rect(x - 19 + sh, y - 29, 38, 4, dead ? 0x2A3036 : 0x5A6676);
		Gfx.rect(x - 4 + sh, y - 44, 8, 15, dead ? 0x20242A : 0x4A5462);
		if (dead) {
			if (w.time % 9 == i) w.spark(x, y - 30, 1, 0xFF8A3A);
			return;
		}
		float g = 0.5f + 0.5f * (float) Math.sin(w.time * 0.25);
		glow(glowV, x, y - 48);
		Gfx.circ(x + sh, y - 48, 7, 0x2A1450);
		Gfx.circ(x + sh, y - 48, 4 + g * 2, 0xB87AFF);
		Gfx.rect(x - 12, y - 18, 24 * w.ohp[i] / 6f, 3, 0xFF5A6A);
	}

	private static void barrier(World w, float x) {
		float y = w.boss.home;
		for (int i = 0; i < 12; i++) {
			float o = (float) Math.sin(w.time * 0.4 + i * 1.3) * 3;
			Gfx.limb(x + o, y - i * 18, x - o, y - i * 18 - 18, 0.9f, 0.9f, (i + w.time / 3 & 1) == 0 ? 0xFF4A6A : 0x9A4BFF);
		}
	}

	static void heart(float x, float y, float s) {
		Gfx.circ(x - s * 0.5f, y - s * 0.3f, s * 0.58f, 0xFF4A6A);
		Gfx.circ(x + s * 0.5f, y - s * 0.3f, s * 0.58f, 0xFF4A6A);
		Gfx.tri(x - s, y, x + s, y, x, y + s * 1.1f, 0xFF4A6A);
		Gfx.circ(x - s * 0.5f, y - s * 0.45f, s * 0.2f, 0xFFC8D0);
	}

	private static void foe(World w, Foe f) {
		int tint = f.hurt > 0 && (w.time & 2) == 0 ? 0xFFFFFF : 0;
		if (f.type == Foe.DRONE) {
			Fig.drone(f.x, f.y, f.anim, f.dir, tint, f.t > 12);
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
		Fig.draw(st, f.x, f.y, f.dir, f.pose, f.type == Foe.HEAVY ? 1.15f : 1, f.ground, tint);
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
		Fig.draw(Fig.ZULMAT, f.x, f.y, f.dir, f.pose, 1.18f, f.st != 4, f.hurt > 0 ? 0xFFFFFF : 0);
		if (f.st == 5) Gfx.textS("HIT!", Gfx.X(f.x), Gfx.Y(f.y - 66), Gfx.ts, 0x7FF6A0, 1);
	}

	private static final float[] hp = new float[10];
	private static boolean lastSwing;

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
		for (int i = 1; i < 7; i++) {
			Gfx.limb(w.scX[i - 1], w.scY[i - 1], w.scX[i], w.scY[i], 2.7f - i * 0.22f, 2.5f - i * 0.22f, i % 3 == 2 ? 0xFFD07A : 0xF08A1E);
		}
		Fig.draw(Fig.HERO, w.x, w.y, w.dir, hp, 1, stand, w.hurtT > 5 ? 0xFF6A6A : 0);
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
