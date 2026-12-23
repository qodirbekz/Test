/** Plays a level with the same buttons a player has; used to prove every chapter can be finished. */
final class Bot {
	final World w;
	int wait, press, side = 1;
	java.util.Random r;

	Bot(World w, long seed) {
		this.w = w;
		r = new java.util.Random(seed);
	}

	private float floorAt(float x, float y) { // top of the first solid under a point, or 0
		float b = 0;
		for (int i = 0; i < w.ns; i++) if (x > w.sx[i] && x < w.sx[i] + w.sw[i] && w.sy[i] >= y - 4 && w.sy[i] < b) b = w.sy[i];
		return b;
	}

	void think() {
		World k = w;
		k.left = k.right = k.up = k.down = k.jumpHeld = false;
		k.jumpHit = k.hitHit = k.lineHit = false;
		if (wait > 0) wait--;
		boolean hold = k.lineHeld;
		k.lineHeld = false;
		if (k.won || k.over || k.deadT > 0) return;
		if (k.locked) {
			boss();
			return;
		}
		float gx = k.goalX();
		int g = Math.abs(gx - k.x) < 6 ? 0 : gx > k.x ? 1 : -1;
		if (k.swing) {
			float dx = (k.x - k.ax[k.anchor]) * k.dir;
			boolean rel = dx > k.rope * 0.6f && k.vy < 0 || k.locked;
			k.lineHeld = !rel;
			if (g > 0) k.right = true; else k.left = true;
			return;
		}
		// objectives in reach
		for (int i = 0; i < k.no; i++) if (k.ohp[i] > 0 && Math.abs(k.ox[i] - k.x) < 26 && Math.abs(k.oy[i] - k.y) < 30) {
			if (k.ground) { if (wait == 0) { k.hitHit = true; wait = 11; } return; }
		}
		Foe near = null;
		float nd = 1e9f;
		for (int i = 0; i < k.foes.size(); i++) {
			Foe f = (Foe) k.foes.elementAt(i);
			float d = Math.abs(f.x - k.x);
			if (d < nd && Math.abs(f.y - k.y) < 40) { nd = d; near = f; }
		}
		if (near != null && nd < 34 && k.ground) {
			if (near.x > k.x != k.dir > 0) { if (near.x > k.x) k.right = true; else k.left = true; }
			if (wait == 0) { k.hitHit = true; wait = 11; }
			return;
		}
		for (int i = 0; i < World.NB; i++) if (k.bl[i] > 0 && k.bt[i] == 0 && Math.abs(k.bx[i] - k.x) < 30 && k.ground && r.nextInt(3) == 0) k.hitHit = true;
		if (g > 0) k.right = true; else if (g < 0) k.left = true;
		k.jumpHeld = true;
		if (k.ground) {
			float ahead = floorAt(k.x + g * 20, k.y - 10);
			boolean gap = ahead > k.y + 60;
			boolean wall = false;
			for (int i = 0; i < k.ns; i++) if (k.y > k.sy[i] + 8 && k.y - 26 < k.sy[i] + k.sh[i] && k.sk[i] != 2) {
				float e = g > 0 ? k.sx[i] - k.x : k.x - k.sx[i] - k.sw[i];
				if (e > 0 && e < 16) wall = true;
			}
			if (gap || wall) k.jumpHit = true;
		} else if (k.target >= 0 && !k.onWall && k.vy > -3.5f && (k.ax[k.target] - k.x) * g > 4) {
			boolean over = floorAt(k.x + g * 30, k.y - 6) > k.y + 70 || floorAt(k.x, k.y - 6) > k.y + 70;
			if (over && !hold) { k.lineHit = true; k.lineHeld = true; }
		}
	}

	private void boss() {
		World k = w;
		Foe b = k.boss;
		float dx = b.x - k.x;
		boolean open = b.type == Foe.EAGLE ? b.st == 3 : b.st == 5 || b.st == 0;
		k.jumpHeld = true;
		for (int i = 0; i < World.NB; i++) if (k.bl[i] > 0) {
			float d = k.bx[i] - k.x;
			if (k.bt[i] == 2 && Math.abs(d) < 34 && d * k.bvx[i] < 0 && k.ground) k.jumpHit = true;
			if (k.bt[i] == 1 && Math.abs(d) < 26) { if (d > 0) k.left = true; else k.right = true; return; }
			if (k.bt[i] == 3 && Math.abs(d) < 40 && Math.abs(k.by[i] - k.y + 16) < 40 && k.ground && r.nextInt(2) == 0) k.jumpHit = true;
		}
		if (b.type == Foe.EAGLE && (b.st == 1 || b.st == 2)) { if (k.x < (k.arena0 + k.arena1) / 2 && dx < 0 || dx > 0 && k.x > k.arena0 + 40) k.left = true; else k.right = true; return; }
		if (b.type == Foe.ZULMAT && b.st == 1 && k.ground && Math.abs(dx) < 90 && b.t > 12) { k.jumpHit = true; }
		if (!open) return;
		if (k.swing) return;
		if (Math.abs(dx) > 24) { if (dx > 0) k.right = true; else k.left = true; }
		else {
			if (dx > 0 != k.dir > 0) { if (dx > 0) k.right = true; else k.left = true; }
			else if (wait == 0) { k.hitHit = true; wait = 11; }
		}
	}
}
