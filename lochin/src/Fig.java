/** Jointed people put together from picture parts: the hero, Zulmat's gang. Also the eagle. */
final class Fig {
	static final int HERO = 0, THUG = 1, GUN = 2, HEAVY = 3, ZULMAT = 4;

	// pose: 0 lean, 1-2 front arm, 3-4 back arm, 5-6 front leg, 7-8 back leg, 9 hip drop
	private static final float[] tmp = new float[10];
	private static float r, hx, hy;
	private static int d, id, v;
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

	private static float px(float fwd, float up) {
		return hx + d * ((float) Math.sin(r) * up + (float) Math.cos(r) * fwd);
	}

	private static float py(float fwd, float up) {
		return hy - (float) Math.cos(r) * up + (float) Math.sin(r) * fwd;
	}

	/** End point of a part that starts at (x, y) and points to angle a (without the lean). */
	private static void end(int part, float x, float y, float a) {
		float l = Art.len(id + part);
		ex = x + d * (float) Math.sin(a - r) * l;
		ey = y + (float) Math.cos(a - r) * l;
	}

	private static void part(int part, float x, float y, float a, int var) {
		Art.spr(id + part, x, y, a - r - Art.own(id + part), d, var);
	}

	/** Upper and lower half of an arm or leg; the lower one goes first, so the joint is hidden. */
	private static void limb(float x, float y, int up, int low, float a, float b, int var) {
		end(up, x, y, a);
		float mx = ex, my = ey;
		part(low, mx, my, b, var);
		part(up, x, y, a, var);
		end(low, mx, my, b);
	}

	/** Position of the front hand after the last draw. */
	static float handX, handY;

	/** x, y: point between the feet (stand=true) or the hanging feet (in the air). open = the hero's open hand. */
	static void draw(int st, float x, float y, int dir, float[] p, boolean stand, int var, boolean open, int time) {
		d = dir;
		r = p[0];
		id = st * 7;
		v = var;
		float[] g = Atlas.RIG[st];
		float t = Art.len(id + Atlas.THIGH), s = Art.len(id + Atlas.SHIN), reach = t + s;
		if (stand) {
			float a = (float) (Math.cos(p[5] - r) * t + Math.cos(p[6] - r) * s), b = (float) (Math.cos(p[7] - r) * t + Math.cos(p[8] - r) * s);
			reach = a > b ? a : b;
		}
		hx = x - d * 1.2f;
		hy = y - reach - g[10] + p[9];
		int far = var == Art.NORMAL ? Art.FAR : var;
		if (st == ZULMAT) { // the cape hangs from the neck and trails behind
			float w = 0.12f * (float) Math.sin(time * 0.13);
			Art.spr(id + Atlas.X, px(-1.5f, 13), py(-1.5f, 13), -0.18f - r * 0.4f + w, d, var);
		}
		limb(px(g[4], g[5]), py(g[4], g[5]), Atlas.UARM, Atlas.FARM, p[3], p[4], far);
		limb(px(g[8], g[9]), py(g[8], g[9]), Atlas.THIGH, Atlas.SHIN, p[7], p[8], far);
		Art.spr(id + Atlas.TORSO, hx, hy, -r, d, var);
		limb(px(g[6], g[7]), py(g[6], g[7]), Atlas.THIGH, Atlas.SHIN, p[5], p[6], var);
		Art.spr(id + Atlas.HEAD, px(g[0], g[1]), py(g[0], g[1]), -r * 0.45f, d, var);
		float sx = px(g[2], g[3]), sy = py(g[2], g[3]);
		end(Atlas.UARM, sx, sy, p[1]);
		float mx = ex, my = ey;
		int low = st == HERO && open ? Atlas.X : Atlas.FARM;
		end(low, mx, my, p[2]);
		handX = ex;
		handY = ey;
		if (st == THUG) part(Atlas.X, ex, ey, p[2] + 1.1f, var);
		if (st == GUN) Art.spr(id + Atlas.X, ex, ey, (p[2] - r - 1.55f) * 0.6f, d, var);
		part(low, mx, my, p[2], var);
		part(Atlas.UARM, sx, sy, p[1], var);
		if (st == HEAVY) Art.spr(id + Atlas.X, handX + d * 1.5f, handY - 1, 0, d, var);
	}

	/** f.x, f.y - 15 is the middle of the body. */
	static void eagle(Foe f, int time) {
		int q = f.dir, var = f.hurt > 0 ? Art.WHITE : 0, far = var == 0 ? Art.FAR : var;
		boolean stuck = f.st == 3, dive = f.st == 2;
		float x = f.x, y = f.y - 15, flap = stuck ? -0.45f : dive ? 0.75f : 0.18f + 0.55f * (float) Math.sin(time * 0.35);
		float tilt = stuck ? -0.45f : dive ? -0.5f : 0.05f * (float) Math.sin(time * 0.35), c = (float) Math.cos(tilt), s = (float) Math.sin(tilt);
		// sockets on the body, turned with it: far wing, tail, far leg, near leg, neck, near wing
		float[] j = {5.5f, -8, -7, 9, 2, 12, -3, 13, 8, -5, -6, -4};
		for (int i = 0; i < 12; i += 2) {
			float u = j[i], w = j[i + 1];
			j[i] = x + q * (u * c + w * s);
			j[i + 1] = y + w * c - u * s;
		}
		Art.spr(Atlas.EWINGR, j[0], j[1], tilt + flap, q, far);
		Art.spr(Atlas.ETAIL, j[2], j[3], tilt - 0.75f, q, var);
		Art.spr(Atlas.ELEG, j[4], j[5], tilt + (dive ? 0.5f : 0), q, far);
		Art.spr(Atlas.EBODY, x, y, tilt, q, var);
		Art.spr(Atlas.ELEG, j[6], j[7], tilt + (dive ? 0.6f : 0.1f), q, var);
		Art.spr(Atlas.EHEAD, j[8], j[9], stuck ? -0.7f : tilt * 0.5f, q, var);
		Art.spr(Atlas.EWINGL, j[10], j[11], tilt - flap, q, var);
	}
}
