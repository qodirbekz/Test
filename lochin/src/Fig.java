/** Jointed people drawn from limbs: the hero, Zulmat's gang, civilians. Also the machines. */
final class Fig {
	static final int HERO = 0, THUG = 1, GUN = 2, HEAVY = 3, ZULMAT = 4, LAYLO = 5, CIVIL = 6, TEMUR = 7;
	// main, light, trim, legs, skin
	static final int[][] C = {
			{0x3A509A, 0x5E7ED4, 0x35E8D8, 0x33467E, 0xE0A070}, {0x63407E, 0x8A5CB0, 0xD07BFF, 0x40324F, 0xB98A6A},
			{0x7E3E4E, 0xB05A6C, 0xFF6A5A, 0x4A3038, 0xB98A6A}, {0x525C72, 0x7C889E, 0xFFB03A, 0x3A4254, 0xB98A6A},
			{0x34234C, 0x5C3E84, 0xFF3A6A, 0x261A38, 0xC9B7D6}, {0xE8EEF5, 0xFFFFFF, 0x35C8E8, 0x2F5D86, 0xE8B088},
			{0xC98A3A, 0xE8B060, 0x2FA88A, 0x3A5A8A, 0xDDA070}, {0x2F7D6E, 0x43A894, 0xFFA928, 0x2B3350, 0xE0A070}};

	// pose: 0 lean, 1-2 front arm, 3-4 back arm, 5-6 front leg, 7-8 back leg, 9 hip drop
	private static final float[] tmp = new float[10];
	private static float r, hx, hy, k;
	private static int d;
	private static float ex, ey;

	static float[] run(float p, float amp) {
		float s = (float) Math.sin(p), c = (float) Math.cos(p);
		tmp[0] = 0.24f * amp;
		tmp[5] = 0.95f * s * amp;
		tmp[6] = tmp[5] - (0.18f + 1.15f * (c > 0 ? c : 0) * amp);
		tmp[7] = -0.95f * s * amp;
		tmp[8] = tmp[7] - (0.18f + 1.15f * (c < 0 ? -c : 0) * amp);
		tmp[1] = -0.85f * s * amp;
		tmp[2] = tmp[1] + 0.5f + 0.8f * amp;
		tmp[3] = 0.85f * s * amp;
		tmp[4] = tmp[3] + 0.5f + 0.8f * amp;
		tmp[9] = 0;
		return tmp;
	}

	static float[] pose(float a, float b, float c, float e, float f, float g, float h, float i, float j, float l) {
		tmp[0] = a;
		tmp[1] = b;
		tmp[2] = c;
		tmp[3] = e;
		tmp[4] = f;
		tmp[5] = g;
		tmp[6] = h;
		tmp[7] = i;
		tmp[8] = j;
		tmp[9] = l;
		return tmp;
	}

	static void blend(float[] cur, float[] to, float t) {
		for (int i = 0; i < 10; i++) cur[i] += (to[i] - cur[i]) * t;
	}

	private static void end(float x, float y, float a, float len) {
		ex = x + d * (float) Math.sin(a - r) * len;
		ey = y + (float) Math.cos(a - r) * len;
	}

	private static float px(float fwd, float up) {
		return hx + d * ((float) Math.sin(r) * up + (float) Math.cos(r) * fwd) * k;
	}

	private static float py(float fwd, float up) {
		return hy + (-(float) Math.cos(r) * up + (float) Math.sin(r) * fwd) * k;
	}

	private static void leg(float a, float b, float w, int c, int boot) {
		float L = 7.4f * k;
		end(hx, hy, a, L);
		float mx = ex, my = ey;
		Gfx.limb(hx, hy, mx, my, 2.7f * w * k, 2.1f * w * k, c);
		end(mx, my, b, L);
		Gfx.limb(mx, my, ex, ey, 2.1f * w * k, 1.6f * w * k, c);
		float fx = ex, fy = ey;
		end(fx, fy, b + 1.35f, 3.2f * k);
		Gfx.limb(fx, fy, ex, ey, 1.8f * w * k, 1.4f * w * k, boot);
	}

	private static void arm(float a, float b, float w, int c, int glove) {
		float sx = px(0.4f, 9.2f), sy = py(0.4f, 9.2f), L = 5.8f * k;
		end(sx, sy, a, L);
		float mx = ex, my = ey;
		Gfx.limb(sx, sy, mx, my, 2.1f * w * k, 1.7f * w * k, c);
		end(mx, my, b, L);
		Gfx.limb(mx, my, ex, ey, 1.7f * w * k, 1.5f * w * k, c);
		Gfx.circ(ex, ey, 2.1f * w * k, glove);
	}

	/** Position of the front hand after the last draw. */
	static float handX, handY;

	/** x, y: point between the feet (stand=true) or 15 units under the hip (in the air). */
	static void draw(int st, float x, float y, int dir, float[] p, float scale, boolean stand, int tint) {
		k = scale;
		d = dir;
		r = p[0];
		int[] c = C[st];
		int main = c[0], light = c[1], trim = c[2], legs = c[3], skin = c[4];
		if (tint != 0) {
			main = Gfx.mix(main, tint, 0.65f);
			light = Gfx.mix(light, tint, 0.65f);
			legs = Gfx.mix(legs, tint, 0.65f);
			skin = Gfx.mix(skin, tint, 0.65f);
		}
		float w = st == HEAVY ? 1.45f : st == ZULMAT ? 1.15f : st == LAYLO ? 0.85f : 1;
		float reach = 14.8f;
		if (stand) {
			float a = (float) (Math.cos(p[5] - r) + Math.cos(p[6] - r)), b = (float) (Math.cos(p[7] - r) + Math.cos(p[8] - r));
			reach = 7.4f * (a > b ? a : b);
		}
		hx = x;
		hy = y - (reach + 1.6f - p[9]) * k;
		int far = Gfx.mix(legs, 0, 0.3f), farM = Gfx.mix(main, 0, 0.35f);
		if (st == ZULMAT) { // cape
			float s = (float) Math.sin(x * 0.05f + y) * 2;
			Gfx.quad(px(-1, 10.5f), py(-1, 10.5f), px(2, 10), py(2, 10), px(-4, -13), py(-4, -13), px(-13 + s, -12), py(-13 + s, -12),
					tint != 0 ? tint : 0x7A1A44);
		}
		arm(p[3], p[4], w, farM, Gfx.mix(trim, 0, 0.45f));
		leg(p[7], p[8], w, far, Gfx.mix(st == HERO ? trim : legs, 0, 0.5f));
		leg(p[5], p[6], w, legs, st == HERO ? Gfx.mix(trim, 0, 0.25f) : Gfx.mix(legs, 0xFFFFFF, 0.12f));
		// torso
		Gfx.limb(hx, hy, px(0, 8.6f), py(0, 8.6f), 3.3f * w * k, 4.3f * w * k, main);
		Gfx.limb(px(1, 3), py(1, 3), px(1.4f, 8), py(1.4f, 8), 1.6f * w * k, 2.6f * w * k, light);
		if (st == LAYLO) { // lab coat
			Gfx.quad(px(-3.2f, 5), py(-3.2f, 5), px(3.4f, 5), py(3.4f, 5), px(4, -7), py(4, -7), px(-4.4f, -7), py(-4.4f, -7), main);
			Gfx.limb(px(2.2f, 8), py(2.2f, 8), px(2.6f, -5), py(2.6f, -5), 0.5f * k, 0.5f * k, trim);
		} else if (st == HERO) { // falcon chevron and belt
			Gfx.tri(px(-1.2f, 9), py(-1.2f, 9), px(4.6f, 8.6f), py(4.6f, 8.6f), px(2.2f, 4.6f), py(2.2f, 4.6f), trim);
			Gfx.tri(px(0, 9.4f), py(0, 9.4f), px(4, 9.2f), py(4, 9.2f), px(2.2f, 6.6f), py(2.2f, 6.6f), main);
			Gfx.limb(px(-2.6f, 0.4f), py(-2.6f, 0.4f), px(2.8f, 0.4f), py(2.8f, 0.4f), 0.8f * k, 0.8f * k, 0xFFA928);
		} else {
			Gfx.limb(px(-2.8f * w, 0.6f), py(-2.8f * w, 0.6f), px(3 * w, 0.6f), py(3 * w, 0.6f), 0.9f * k, 0.9f * k, trim);
		}
		head(st, main, light, trim, skin, tint);
		arm(p[1], p[2], w, st == HERO ? light : main, st == HERO ? trim : skin);
		handX = ex;
		handY = ey;
		if (st == GUN) {
			float gx = ex, gy = ey;
			end(gx, gy, 1.5708f + r, 8 * k);
			Gfx.limb(gx, gy, ex, ey, 1.3f * k, 0.9f * k, 0x14161C);
			Gfx.circ(ex, ey, 1 * k, trim);
		} else if (st == THUG) {
			float gx = ex, gy = ey;
			end(gx, gy, p[2] + 0.9f, 8.5f * k);
			Gfx.limb(gx, gy, ex, ey, 1 * k, 1.3f * k, 0x9AA3B5);
		} else if (st == HEAVY) { // round shield
			Gfx.circ(ex + d * 2 * k, ey - 2 * k, 8.4f * k, 0x20242E);
			Gfx.circ(ex + d * 2 * k, ey - 2 * k, 7 * k, tint != 0 ? tint : 0x4A5468);
			Gfx.circ(ex + d * 2 * k, ey - 2 * k, 2.4f * k, trim);
		} else if (st == ZULMAT) {
			Gfx.circ(ex, ey, 3.2f * k, 0x8A4BFF);
			Gfx.circ(ex, ey, 1.6f * k, 0xE8D8FF);
		}
	}

	private static void head(int st, int main, int light, int trim, int skin, int tint) {
		float u = 14.6f, R = 4.3f * k;
		float x = px(0.8f, u), y = py(0.8f, u);
		Gfx.limb(px(0, 9.5f), py(0, 9.5f), px(0.5f, 12), py(0.5f, 12), 1.8f * k, 1.6f * k, Gfx.mix(skin, 0, 0.25f));
		if (st == HERO) { // smooth helmet with a beak brim, crest and one glowing visor
			Gfx.tri(px(-2, u + 3.6f), py(-2, u + 3.6f), px(-9.5f, u + 5.2f), py(-9.5f, u + 5.2f), px(-3.4f, u - 0.6f), py(-3.4f, u - 0.6f), light);
			Gfx.circ(x, y, R * 1.06f, main);
			Gfx.tri(px(1, u + 3.4f), py(1, u + 3.4f), px(8.2f, u - 0.6f), py(8.2f, u - 0.6f), px(2.6f, u - 1.6f), py(2.6f, u - 1.6f), 0xFFA928);
			Gfx.limb(px(1.2f, u + 0.2f), py(1.2f, u + 0.2f), px(4.6f, u - 0.4f), py(4.6f, u - 0.4f), 1.4f * k, 0.9f * k, trim);
			Gfx.limb(px(2.6f, u + 0.2f), py(2.6f, u + 0.2f), px(4.2f, u - 0.2f), py(4.2f, u - 0.2f), 0.6f * k, 0.4f * k, 0xE8FFFF);
		} else if (st == ZULMAT) {
			Gfx.circ(x, y, R * 1.1f, main);
			for (int i = -1; i < 2; i++) { // horned crown
				Gfx.tri(px(i * 3 - 1.4f, u + 3), py(i * 3 - 1.4f, u + 3), px(i * 3 + 1.4f, u + 3), py(i * 3 + 1.4f, u + 3),
						px(i * 4.4f, u + 9.5f), py(i * 4.4f, u + 9.5f), light);
			}
			Gfx.limb(px(1, u + 0.6f), py(1, u + 0.6f), px(4.4f, u - 0.6f), py(4.4f, u - 0.6f), 1 * k, 0.8f * k, trim);
		} else if (st == LAYLO || st == TEMUR || st == CIVIL) {
			int hair = st == LAYLO ? 0x2A1A22 : 0x1A1414;
			if (st == LAYLO) Gfx.limb(px(-2.4f, u + 1), py(-2.4f, u + 1), px(-4.4f, u - 9), py(-4.4f, u - 9), 3 * k, 1.8f * k, hair);
			Gfx.circ(x, y, R, skin);
			Gfx.circ(px(-0.6f, u + 2), py(-0.6f, u + 2), R * 0.92f, hair);
			Gfx.circ(px(2, u - 0.6f), py(2, u - 0.6f), R * 0.66f, skin);
			Gfx.circ(px(3.2f, u + 0.2f), py(3.2f, u + 0.2f), 0.6f * k, 0x101018);
			if (st == LAYLO) Gfx.ring(px(3, u + 0.2f), py(3, u + 0.2f), 1.5f * k, trim);
			if (st == CIVIL) { // do'ppi cap
				Gfx.quad(px(-4, u + 2.4f), py(-4, u + 2.4f), px(3.6f, u + 2.8f), py(3.6f, u + 2.8f), px(2.8f, u + 6), py(2.8f, u + 6), px(-3, u + 6), py(-3, u + 6), 0x14202E);
				Gfx.circ(px(-1.6f, u + 4.2f), py(-1.6f, u + 4.2f), 0.8f * k, 0xFFFFFF);
				Gfx.circ(px(1.4f, u + 4.3f), py(1.4f, u + 4.3f), 0.8f * k, 0xFFFFFF);
			}
		} else { // hooded gang
			Gfx.circ(x, y, R * 1.12f, main);
			Gfx.tri(px(-3, u + 3), py(-3, u + 3), px(2, u + 4), py(2, u + 4), px(-3.6f, u + 7), py(-3.6f, u + 7), main);
			Gfx.circ(px(1.7f, u - 0.4f), py(1.7f, u - 0.4f), R * 0.7f, 0x0E0C14);
			Gfx.limb(px(1.6f, u), py(1.6f, u), px(3.8f, u - 0.3f), py(3.8f, u - 0.3f), 0.7f * k, 0.6f * k, trim);
		}
	}

	static void drone(float x, float y, float anim, int dir, int tint, boolean aim) {
		int b = tint != 0 ? tint : 0x39415A;
		float s = (float) Math.sin(anim * 3) * 7;
		Gfx.line(x - 9, y - 6, x - 9, y - 10, 0x8C93A8);
		Gfx.line(x + 9, y - 6, x + 9, y - 10, 0x8C93A8);
		Gfx.limb(x - 9 - s, y - 10, x - 9 + s, y - 10, 0.6f, 0.6f, 0xAAB4CC);
		Gfx.limb(x + 9 - s, y - 10, x + 9 + s, y - 10, 0.6f, 0.6f, 0xAAB4CC);
		Gfx.limb(x - 9, y - 5, x + 9, y - 5, 1.6f, 1.6f, Gfx.mix(b, 0, 0.3f));
		Gfx.ell(x, y - 4, 8, 6, b);
		Gfx.ell(x, y - 6, 5.5f, 2.6f, Gfx.mix(b, 0xFFFFFF, 0.18f));
		Gfx.circ(x + dir * 3.4f, y - 2.6f, 2.8f, 0x0E0C14);
		Gfx.circ(x + dir * 3.8f, y - 2.6f, aim ? 2.2f : 1.4f, aim ? 0xFF4A4A : 0xC76BFF);
	}

	static void eagle(Foe f, int time) {
		int hit = f.hurt > 0 ? 1 : 0;
		int b = Gfx.mix(0x4A5268, 0xFFFFFF, hit * 0.5f), lt = Gfx.mix(0x7A86A3, 0xFFFFFF, hit * 0.6f), dk = Gfx.mix(0x262C3C, 0xFFFFFF, hit * 0.3f);
		int d2 = f.dir;
		float x = f.x, y = f.y - 15;
		boolean stuck = f.st == 3, dive = f.st == 2;
		float flap = stuck ? 0.5f : dive ? 0.95f : (float) Math.sin(time * 0.35);
		for (int s = -1; s < 2; s += 2) { // wings of steel blades
			float wx = x + s * 30, wy = y - 6 - flap * 20 + (dive ? -8 : 0);
			if (dive) wx = x + s * 14;
			Gfx.limb(x + s * 6, y - 4, wx, wy, 4, 2.6f, s == d2 ? b : dk);
			float tx = wx + s * (dive ? 6 : 24), ty = wy + (dive ? -26 : 6 + flap * 14);
			Gfx.limb(wx, wy, tx, ty, 2.6f, 1.2f, s == d2 ? lt : b);
			for (int i = 0; i < 6; i++) {
				float t = i / 5f;
				float ax = x + s * 10 + (tx - x - s * 10) * t, ay = i < 3 ? y - 4 + (wy - y + 4) * t * 2 : wy + (ty - wy) * (t * 2 - 1);
				Gfx.tri(ax - 4, ay, ax + 4, ay, ax - s * 3 - d2 * 2, ay + 17 - i, (i & 1) == 0 ? dk : b);
			}
		}
		Gfx.tri(x - d2 * 8, y - 4, x - d2 * 8, y + 6, x - d2 * 27, y + 8, dk);
		Gfx.ell(x, y, 14, 9.5f, b);
		Gfx.ell(x + d2 * 2, y + 2, 9, 6, lt);
		float gl = 0.5f + 0.5f * (float) Math.sin(time * 0.3);
		Gfx.circ(x + d2 * 3, y + 1, 4, 0x1A1020);
		Gfx.circ(x + d2 * 3, y + 1, 3, Gfx.mix(0x8A1A3A, 0xFF5A7A, stuck ? 1 : gl));
		float hx0 = x + d2 * 14, hy0 = y - 9 + (stuck ? 9 : 0);
		Gfx.limb(x + d2 * 8, y - 3, hx0, hy0, 5, 4.4f, b);
		Gfx.circ(hx0, hy0, 6, lt);
		Gfx.tri(hx0 + d2 * 2, hy0 - 4.5f, hx0 + d2 * 14, hy0 + 4, hx0 + d2 * 2, hy0 + 4.5f, 0xFFB03A);
		Gfx.tri(hx0 + d2 * 2, hy0 + 1, hx0 + d2 * 11, hy0 + 5.5f, hx0 + d2 * 2, hy0 + 5.5f, 0xB06A1A);
		Gfx.circ(hx0 + d2 * 1.6f, hy0 - 1.6f, 2, stuck ? 0x20202A : f.st == 1 ? 0xFF2A2A : 0xFF6AA0);
		for (int s = -1; s < 2; s += 2) {
			Gfx.limb(x + s * 5, y + 8, x + s * 6, y + 14, 1.5f, 1.2f, 0xB06A1A);
			Gfx.limb(x + s * 6, y + 14, x + s * 6 + d2 * 5, y + 15, 1.3f, 0.7f, 0xFFB03A);
		}
	}
}
