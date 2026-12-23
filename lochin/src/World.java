import java.util.Random;
import java.util.Vector;

/** Level data and game rules. No drawing here, so it can be tested without a phone. */
final class World {
	static final float G = 0.55f;
	static final int BOSS = 620;

	// input, set by the view before step()
	boolean left, right, up, down, jumpHeld, lineHeld;
	boolean jumpHit, hitHit, lineHit;

	final int ch;
	final Random r;
	final int maxHp, dmg;
	final float range;

	// solids: kind 0 building, 1 crate, 2 beam
	int ns;
	final float[] sx = new float[160], sy = new float[160], sw = new float[160], sh = new float[160];
	final int[] sk = new int[160];
	final boolean[] lit = new boolean[160];
	final float[] glow = new float[160];
	// anchors for the light line
	int na;
	final float[] ax = new float[160], ay = new float[160], abase = new float[160], amp = new float[160];
	// shards
	int nsh;
	final float[] hx = new float[400], hy = new float[400];
	final boolean[] got = new boolean[400];
	// hearts dropped by enemies
	final float[] px = new float[8], py = new float[8];
	final int[] pt = new int[8];
	// objectives: captives or generators
	int no;
	final float[] ox = new float[8], oy = new float[8];
	final int[] ohp = new int[8], ot = new int[8];
	// radio hints
	int nt;
	final float[] trX = new float[16];
	final int[] trId = new int[16];
	// checkpoints
	int nc;
	final float[] cxs = new float[8], cys = new float[8];
	final boolean[] con = new boolean[8];

	final Vector foes = new Vector();
	// bullets: 0 bolt, 1 bomb, 2 ground wave, 3 orb
	static final int NB = 48;
	final float[] bx = new float[NB], by = new float[NB], bvx = new float[NB], bvy = new float[NB];
	final int[] bt = new int[NB], bl = new int[NB];
	// particles
	static final int NP = 120;
	final float[] qx = new float[NP], qy = new float[NP], qvx = new float[NP], qvy = new float[NP];
	final int[] ql = new int[NP], qc = new int[NP], qs = new int[NP];
	int qi;
	// floating text
	final String[] ft = new String[6];
	final float[] fx = new float[6], fy = new float[6];
	final int[] fl = new int[6];

	// player; (x, y) is between the feet
	float x, y, vx, vy;
	int dir = 1, hp, shards, combo, comboT, kills;
	boolean ground, swing, onWall, wasAir;
	int wall, coyote, jumpBuf, atkT, atkN, inv, hurtT, deadT, regrab, fade, landT, lastA = -1, anchor = -1, target = -1;
	float rope, ropeT;
	Foe yank;
	int yankT;
	float runPhase;
	float safeX, safeY, ckX, ckY;
	float[] scX = new float[7], scY = new float[7];

	// level state
	float endX, exitX, exitY, arena0, arena1;
	boolean locked, bossDone, over, won, falling;
	Foe boss;
	int time, shake, hint = -1, hintT, wonT, flash, stopT;
	float streetEnd;

	World(int ch, int maxHp, int dmg, float range) {
		this.ch = ch;
		this.maxHp = maxHp;
		this.dmg = dmg;
		this.range = range;
		r = new Random(9100 + ch * 37);
		hp = maxHp;
		build();
		x = ckX = safeX = 60;
		y = ckY = safeY = sy[0];
		for (int i = 0; i < 7; i++) {
			scX[i] = x;
			scY[i] = y - 24;
		}
	}

	// ==================================================================
	// Level generator
	// ==================================================================
	private static final int[] SECT = {12, 15, 16, 17, 17};

	private float rnd(float a, float b) {
		return a + r.nextFloat() * (b - a);
	}

	private int solid(float x, float y, float w, float h, int k) {
		sx[ns] = x;
		sy[ns] = y;
		sw[ns] = w;
		sh[ns] = h;
		sk[ns] = k;
		return ns++;
	}

	private void anchorAt(float x, float y, float am) {
		ax[na] = abase[na] = x;
		ay[na] = y;
		amp[na++] = am;
	}

	private void shard(float x, float y) {
		if (nsh < 400) {
			hx[nsh] = x;
			hy[nsh++] = y;
		}
	}

	private void hintAt(float x, int id) {
		trX[nt] = x;
		trId[nt++] = id;
	}

	private void build() {
		float cur = -140, top = -150;
		solid(cur, top, 470, -top, 0);
		cur += 470;
		hintAt(70, 0);
		int n = SECT[ch], objs = ch == 1 ? 4 : ch == 3 ? 3 : 0, placed = 0;
		int cps = 3, cpn = 0;
		if (ch == 0) hintAt(250, 1);
		int hintN = 2;
		for (int i = 0; i < n; i++) {
			boolean wide = ch == 0 ? i == 2 || i == 4 || i > 5 && i % 2 == 0 : r.nextInt(100) < 56 || i == 1;
			boolean climb = !wide && (ch == 0 ? i == 5 || i == 9 : r.nextInt(100) < 38);
			float gap, nt2;
			float w = rnd(190, 360);
			boolean obj = placed < objs && (i + 1) * objs >= (placed + 1) * (n - 1);
			if (obj) w = 330;
			if (wide) {
				gap = rnd(230, ch == 0 ? 330 : 420 + ch * 25);
				nt2 = clamp(top + rnd(-45, 55), -275, -95);
				float base = Math.min(top, nt2) - 100;
				int k = (int) ((gap + 60) / 150);
				if (k < 1) k = 1;
				float step = gap / (k + 0.15f);
				for (int a = 0; a < k; a++) {
					float hx0 = cur + step * (a + 0.55f);
					float hy0 = base - rnd(0, 26);
					anchorAt(hx0, hy0, ch == 3 && a > 0 && r.nextInt(2) == 0 ? 26 : 0);
					for (int s = -2; s <= 2; s++) {
						shard(hx0 + s * 22, hy0 + 92 - s * s * 7);
					}
				}
				if (ch == 0 && i == 2) hintAt(cur - 90, hintN++);
			} else if (climb) {
				gap = rnd(46, 74);
				nt2 = clamp(top - rnd(95, 140), -330, -95);
				for (int s = 0; s < 4; s++) shard(cur + gap - 13, top - 20 - s * 24);
				if (ch == 0 && i == 5) hintAt(cur - 110, hintN++);
			} else {
				gap = rnd(48, 84);
				nt2 = clamp(top + rnd(-34, 60), -290, -95);
				for (int s = 0; s < 3; s++) shard(cur + gap * (s + 1) / 4, Math.min(top, nt2) - 44 - (s == 1 ? 10 : 0));
			}
			cur += gap;
			top = nt2;
			int b = solid(cur, top, w, -top, 0);
			// things on the roof
			float c0 = cur + 60;
			if (w > 230 && !obj && r.nextInt(100) < 60) {
				float cw = rnd(24, 40), chh = rnd(20, 34);
				c0 = cur + rnd(70, w - 110);
				solid(c0, top - chh, cw, chh, 1);
				shard(c0 + cw / 2, top - chh - 16);
			} else {
				for (int s = 0; s < 4; s++) shard(cur + w / 2 - 33 + s * 22, top - 16);
			}
			if (w > 300 && r.nextInt(100) < 45 && !obj) {
				float bw = rnd(70, 100), bxx = cur + rnd(90, w - 150);
				solid(bxx, top - 78, bw, 7, 2);
				for (int s = 0; s < 3; s++) shard(bxx + bw * (s + 1) / 4, top - 94);
			}
			if (obj) {
				ox[no] = cur + w * 0.62f;
				oy[no] = top;
				ohp[no] = ch == 1 ? 2 : 6;
				no++;
				placed++;
				if (placed == 1) hintAt(cur - 40, hintN++);
			}
			// enemies
			int cnt = i == 0 ? 0 : w < 215 ? 1 : 1 + r.nextInt(ch == 0 ? 1 : ch < 3 ? 2 : 3);
			if (ch == 0 && i == 1) {
				cnt = 1;
				hintAt(cur - 30, 6);
			}
			for (int e = 0; e < cnt; e++) {
				int q = r.nextInt(100), ty = Foe.THUG;
				if (ch >= 1 && q > 62) ty = Foe.GUN;
				if (ch >= 2 && q > 80) ty = Foe.HEAVY;
				if (ch == 0 && i > 6 && q > 75) ty = Foe.GUN;
				add(ty, cur + w * (0.45f + 0.4f * e / (cnt > 1 ? cnt - 1 : 1)), top, cur + 12, cur + w - 12);
			}
			if (ch >= 2 && r.nextInt(100) < 45 || ch == 1 && i % 5 == 4) {
				add(Foe.DRONE, cur + w / 2, top - 95, cur - 60, cur + w + 60);
			}
			if (cpn < cps - 1 && (i + 1) * cps >= (cpn + 1) * n) {
				cxs[nc] = cur + 34;
				cys[nc++] = top;
				cpn++;
			}
			cur += w;
		}
		// final roof
		boolean bossLevel = ch == 2 || ch == 4;
		cur += 60;
		top = bossLevel ? -170 : clamp(top, -230, -120);
		float w = bossLevel ? BOSS + 170 : 400;
		solid(cur, top, w, -top, 0);
		if (bossLevel) {
			cxs[nc] = cur + 34;
			cys[nc++] = top;
			arena0 = cur + 90;
			arena1 = arena0 + BOSS;
			for (int a = 0; a < 3; a++) anchorAt(arena0 + BOSS * (a * 2 + 1) / 6f, top - 135, 0);
			boss = new Foe(ch == 2 ? Foe.EAGLE : Foe.ZULMAT, arena1 - 120, top - (ch == 2 ? 130 : 0),
					arena0 + 26, arena1 - 26, ch == 2 ? 28 : 52);
			boss.home = top;
			exitX = arena0 + BOSS / 2f;
		} else {
			exitX = cur + 290;
		}
		exitY = top;
		endX = cur + w;
		streetEnd = endX + 600;
		if (ch != 0) hintAt(x + 420, 1);
	}

	private void add(int t, float x, float y, float lo, float hi) {
		int h = t == Foe.THUG ? 3 : t == Foe.GUN ? 2 : t == Foe.HEAVY ? 7 : 2;
		foes.addElement(new Foe(t, x, y, lo, hi, h + (ch > 2 ? 1 : 0)));
	}

	static float clamp(float v, float a, float b) {
		return v < a ? a : v > b ? b : v;
	}

	static float abs(float v) {
		return v < 0 ? -v : v;
	}

	int left() {
		int n = 0;
		for (int i = 0; i < no; i++) if (ohp[i] > 0) n++;
		return n;
	}

	// ==================================================================
	// One tick, 30 per second
	// ==================================================================
	void step() {
		time++;
		if (shake > 0) shake--;
		if (flash > 0) flash--;
		if (hintT > 0) hintT--;
		if (stopT > 0) { // short hit stop
			stopT--;
			if (jumpHit) jumpBuf = 6;
			jumpHit = hitHit = false;
			return;
		}
		for (int i = 0; i < na; i++) {
			if (amp[i] > 0) ax[i] = abase[i] + amp[i] * (float) Math.sin(time * 0.045 + i);
		}
		if (won) {
			wonT++;
			left = right = up = down = jumpHeld = lineHeld = jumpHit = hitHit = lineHit = false;
		}
		if (deadT > 0) {
			deadT--;
			if (deadT == 0) {
				if (hp <= 0) {
					over = true;
				} else {
					respawn(safeX, safeY);
				}
			}
			vy += G;
			if (!falling) {
				moveX(vx *= 0.9f);
				moveY(vy);
			} else {
				y += vy;
			}
		} else if (!over) {
			player();
		}
		for (int i = foes.size() - 1; i >= 0; i--) {
			Foe f = (Foe) foes.elementAt(i);
			if (abs(f.x - x) < 520) foe(f);
			if (f.dead) foes.removeElementAt(i);
		}
		if (boss != null) bossStep();
		bullets();
		effects();
		items();
		scarf();
		jumpHit = hitHit = lineHit = false;
	}

	private void respawn(float nx, float ny) {
		x = nx;
		y = ny;
		vx = vy = 0;
		inv = 60;
		falling = swing = onWall = false;
		fade = 12;
		for (int i = 0; i < 7; i++) {
			scX[i] = x;
			scY[i] = y - 24;
		}
	}

	/** After "game over": back to the last checkpoint with full health. */
	void retry() {
		hp = maxHp;
		over = false;
		shards = shards * 3 / 4;
		respawn(ckX, ckY);
		safeX = ckX;
		safeY = ckY;
		for (int i = 0; i < NB; i++) bl[i] = 0;
		if (locked && boss != null) {
			locked = false;
			boss.hp = boss.max;
			boss.st = boss.t = 0;
			boss.awake = boss.summoned = false;
			boss.x = arena1 - 120;
			boss.y = boss.home - (boss.type == Foe.EAGLE ? 130 : 0);
			boss.vx = boss.vy = 0;
			for (int i = foes.size() - 1; i >= 0; i--) {
				if (((Foe) foes.elementAt(i)).x > arena0) foes.removeElementAt(i);
			}
		}
	}

	private void player() {
		if (inv > 0) inv--;
		if (fade > 0) fade--;
		if (regrab > 0) regrab--;
		if (landT > 0) landT--;
		if (comboT > 0 && --comboT == 0) combo = 0;
		if (hurtT > 0) hurtT--;
		int mv = hurtT > 0 ? 0 : (right ? 1 : 0) - (left ? 1 : 0);
		if (mv != 0 && (atkT == 0 || !ground)) dir = mv;
		if (jumpHit) jumpBuf = 6;
		else if (jumpBuf > 0) jumpBuf--;
		findTarget();
		if (lineHit && hurtT == 0) useLine();
		if (yankT > 0 && --yankT == 0) yank = null;

		if (swing) {
			swingStep(mv);
		} else {
			float max = 4.2f;
			if (mv != 0) {
				float a = ground ? 0.7f : 0.36f;
				if (vx * mv < max) vx += mv * a;
				if (ground && abs(vx) > max) vx *= 0.9f;
				if (vx * mv < 0 && ground) vx *= 0.75f;
			} else {
				vx *= ground ? 0.66f : 0.985f;
			}
			vy += G;
			if (!jumpHeld && vy < -3.5f && !lineHeld) vy += 0.4f;
			onWall = false;
			if (!ground && wall != 0 && mv == wall && vy > -4) {
				onWall = true;
				dir = wall;
				vy = down ? 2.2f : -2.5f; // hold towards the wall to climb
				runPhase += 0.3f;
			}
			if (vy > 11) vy = 11;
			if (jumpBuf > 0) {
				if (ground || coyote > 0) {
					vy = -8.4f;
					jumpBuf = coyote = 0;
					ground = false;
					Snd.play(Snd.JUMP);
					dust(x, y, 4);
				} else if (wall != 0) {
					vx = -wall * 5.2f;
					vy = -7.8f;
					dir = -wall;
					jumpBuf = 0;
					wall = 0;
					onWall = false;
					Snd.play(Snd.JUMP);
				}
			}
			int pw = onWall ? wall : 0;
			moveX(vx);
			boolean was = ground;
			float fall = vy;
			moveY(vy);
			if (pw != 0 && wall == 0 && vy < 0) { // over the edge of the roof
				vy = -4.6f;
				vx = pw * 2.6f;
			}
			if (ground) {
				coyote = 5;
				if (!was && fall > 5) {
					landT = 6;
					dust(x, y, 6);
					Snd.play(Snd.LAND);
				}
				runPhase += abs(vx) * 0.105f;
			} else if (coyote > 0) {
				coyote--;
			}
		}
		attack(mv);
		if (locked) x = clamp(x, arena0 + 8, arena1 - 8);
		if (x < -120) x = -120;
		if (x > endX - 8) x = endX - 8;
		if (y > -4) {
			falling = true;
			deadT = 24;
			inv = 0;
			swing = false;
			hurt(1, 0);
			inv = 60;
			hurtT = 0;
		}
	}

	private void findTarget() {
		target = -1;
		if (swing) return;
		float best = 1e9f;
		for (int i = 0; i < na; i++) {
			float dx = ax[i] - x, dy = ay[i] - (y - 24);
			if (dy > -14 || i == lastA && regrab > 0) continue;
			float d = dx * dx + dy * dy;
			if (d > range * range) continue;
			d = (float) Math.sqrt(d);
			if (dx * dir < -6) d += 170;
			if (d < best) {
				best = d;
				target = i;
			}
		}
	}

	private Foe foeInFront(float reach) {
		Foe b = null;
		for (int i = 0; i < foes.size(); i++) {
			Foe f = (Foe) foes.elementAt(i);
			float d = (f.x - x) * dir;
			if (d > 8 && d < reach && abs(f.y - f.h() / 2 - (y - 16)) < 46 && f.stun == 0) {
				reach = d;
				b = f;
			}
		}
		return b;
	}

	private void useLine() {
		Foe f = foeInFront(150);
		if (f != null && (ground || target < 0)) {
			yank = f;
			yankT = 12;
			Snd.play(Snd.LINE);
			f.stun = f.type == Foe.HEAVY ? 34 : 48;
			f.st = f.t = 0;
			f.vx = -dir * (f.type == Foe.HEAVY ? 2.5f : clamp((abs(f.x - x) - 20) / 11f, 1, 9));
			f.vy = -3.4f;
			spark(f.x, f.y - 16, 5, 0x7FF6FF);
			return;
		}
		if (target < 0) {
			yankT = 0;
			return;
		}
		anchor = target;
		swing = true;
		onWall = false;
		float dx = ax[anchor] - x, dy = ay[anchor] - (y - 24);
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		rope = d;
		ropeT = clamp(d * 0.82f, 45, 92);
		if (ground) vy = -4;
		ground = false;
		if (abs(vx) < 3) vx = dir * 3;
		Snd.play(Snd.LINE);
		spark(ax[anchor], ay[anchor], 6, 0xFFE28A);
	}

	private void release(boolean jump) {
		swing = false;
		lastA = anchor;
		anchor = -1;
		regrab = 10;
		if (vy < 1) vy -= jump ? 4.4f : 2.6f;
		else if (jump) vy = -3;
		vx *= 1.1f;
		vx = clamp(vx, -9.5f, 9.5f);
		vy = clamp(vy, -9.5f, 11);
		if (jump) Snd.play(Snd.JUMP);
		jumpBuf = 0;
	}

	private void swingStep(int mv) {
		if (rope > ropeT) {
			rope -= 3.4f;
			if (rope < ropeT) rope = ropeT;
		}
		vy += G;
		int push = mv != 0 ? mv : vx > 0 ? 1 : -1;
		float hang = (y - 24 - ay[anchor]) / rope; // 1 at the bottom
		if (hang > 0.3f && abs(vx) < 8) vx += push * (mv != 0 ? 0.24f : 0.05f);
		float nx = x + vx, ny = y + vy;
		float dx = nx - ax[anchor], dy = ny - 24 - ay[anchor];
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		if (d > rope) {
			nx = ax[anchor] + dx / d * rope;
			ny = ay[anchor] + dy / d * rope + 24;
		}
		vx = clamp(nx - x, -10, 10);
		vy = clamp(ny - y, -10, 10);
		if (vx > 1) dir = 1;
		if (vx < -1) dir = -1;
		moveX(vx);
		moveY(vy);
		if (ground) {
			swing = false;
			lastA = -1;
			anchor = -1;
		} else if (jumpBuf > 0) {
			release(true);
		} else if (!lineHeld || y - 24 < ay[anchor] + 8) {
			release(false);
		}
		if ((time & 1) == 0 && abs(vx) > 5) part(x, y - 16, 0, 0, 10, 0x2F8FA8, 1);
	}

	private void moveX(float d) {
		wall = 0;
		x += d;
		for (int i = 0; i < ns; i++) {
			if (x + 6 > sx[i] && x - 6 < sx[i] + sw[i] && y > sy[i] && y - 29 < sy[i] + sh[i]) {
				if (y - sy[i] <= 7) { // step up
					y = sy[i];
					continue;
				}
				if (x < sx[i] + sw[i] / 2) {
					x = sx[i] - 6;
					wall = 1;
				} else {
					x = sx[i] + sw[i] + 6;
					wall = -1;
				}
				if (vx * wall > 0) vx = 0;
			}
		}
		if (wall == 0 && !ground) { // still touching?
			for (int i = 0; i < ns; i++) {
				if (y > sy[i] + 2 && y - 26 < sy[i] + sh[i]) {
					if (abs(x + 6 - sx[i]) < 1.5f) wall = 1;
					else if (abs(x - 6 - sx[i] - sw[i]) < 1.5f) wall = -1;
				}
			}
		}
	}

	private void moveY(float d) {
		ground = false;
		float old = y;
		y += d;
		for (int i = 0; i < ns; i++) {
			if (x + 5 > sx[i] && x - 5 < sx[i] + sw[i] && y >= sy[i] && y - 29 < sy[i] + sh[i]) {
				if (d >= 0 && old <= sy[i] + 7) {
					y = sy[i];
					vy = 0;
					ground = true;
					if (sk[i] == 0) {
						if (!lit[i]) {
							lit[i] = true;
							if (i > 0) Snd.play(Snd.SELECT);
						}
						safeX = clamp(x, sx[i] + 26, sx[i] + sw[i] - 26);
						safeY = sy[i];
					}
				} else if (d < 0 && sk[i] != 2 && old - 29 >= sy[i] + sh[i] - 1) {
					y = sy[i] + sh[i] + 29;
					vy = 0;
				}
			}
		}
	}

	private void attack(int mv) {
		if (hitHit && hurtT == 0 && atkT < 5) {
			atkN = combo % 3 == 2 || !ground ? 2 : atkN == 0 ? 1 : 0;
			atkT = atkN == 2 ? 12 : 10;
			if (ground) vx = dir * (atkN == 2 ? 4.5f : 3);
			else if (!swing) {
				vx += dir * 1.2f;
				if (vy > 1) vy = 1;
			}
			Snd.play(Snd.SWISH);
		}
		if (atkT == 0) return;
		atkT--;
		if (atkT != 6 && !(swing && atkT == 3)) return;
		float hx0 = x + dir * 17, hy0 = y - 17;
		int d = dmg + (atkN == 2 ? 1 : 0);
		boolean hit = false;
		for (int i = 0; i < foes.size(); i++) {
			Foe f = (Foe) foes.elementAt(i);
			if (abs(f.x - hx0) < 17 + f.w() && abs(f.y - f.h() / 2 - hy0) < 15 + f.h() / 2) {
				hit = true;
				damage(f, d);
			}
		}
		if (boss != null && locked && boss.hp > 0
				&& abs(boss.x - hx0) < 17 + boss.w() && abs(boss.y - boss.h() / 2 - hy0) < 15 + boss.h() / 2) {
			hit = true;
			damage(boss, d);
		}
		for (int i = 0; i < no; i++) {
			if (ohp[i] > 0 && abs(ox[i] - hx0) < 30 && abs(oy[i] - 18 - hy0) < 34) {
				hit = true;
				ohp[i] -= d;
				ot[i] = 6;
				spark(ox[i], oy[i] - 18, 8, 0xFFE28A);
				Snd.play(ohp[i] > 0 ? Snd.HIT : Snd.POWER);
				if (ohp[i] <= 0) {
					ohp[i] = 0;
					gain(10, ox[i], oy[i] - 40);
					if (ch == 3) {
						boom(ox[i], oy[i] - 18, 22);
						shake = 10;
					}
					if (left() == 0) {
						hint = 7;
						hintT = 150;
					}
				}
			}
		}
		if (hit) {
			stopT = 2;
			combo++;
			comboT = 70;
			if (combo % 5 == 0) {
				say("COMBO x" + combo, x, y - 48);
				gain(combo / 5 * 2, x, y - 60);
			}
		}
	}

	private void damage(Foe f, int d) {
		int side = f.x > x ? 1 : -1;
		if (f.type == Foe.HEAVY && f.stun == 0 && f.dir == -side && atkN != 2) {
			f.hurt = 3;
			Snd.play(Snd.BLOCK);
			spark(f.x - side * 12, f.y - 20, 5, 0xFFFFFF);
			vx = -side * 3;
			return;
		}
		boolean b = f == boss;
		if (b && f.type == Foe.ZULMAT && f.st == 3) return; // teleporting
		if (b && (f.type == Foe.EAGLE && f.st == 3 || f.type == Foe.ZULMAT && f.st == 5)) d *= 2;
		f.hp -= d;
		if (b && f.type == Foe.ZULMAT && f.st == 5) f.t += 6; // he recovers faster under attack
		f.hurt = b ? 5 : 11;
		Snd.play(Snd.HIT);
		spark(f.x - side * 4, f.y - f.h() / 2, 7, b ? 0xFF6A5A : 0xFFE28A);
		if (!b) {
			f.vx = side * (atkN == 2 ? 5.5f : 2.4f);
			f.vy = atkN == 2 ? -4 : -1.5f;
			f.st = f.t = 0;
			if (f.hp <= 0) kill(f);
		} else if (f.hp <= 0) {
			f.hp = 0;
			f.st = 9;
			f.t = 0;
			for (int i = 0; i < NB; i++) bl[i] = 0;
			for (int i = foes.size() - 1; i >= 0; i--) kill((Foe) foes.elementAt(i));
		}
	}

	private void kill(Foe f) {
		if (f.dead) return;
		f.dead = true;
		kills++;
		gain(f.type == Foe.HEAVY ? 8 : 4, f.x, f.y - 40);
		if (f.type == Foe.DRONE) {
			boom(f.x, f.y - 7, 14);
			Snd.play(Snd.BOOM);
		} else {
			for (int i = 0; i < 14; i++) {
				part(f.x + r.nextInt(12) - 6, f.y - r.nextInt(30), (r.nextFloat() - 0.5f) * 3, -r.nextFloat() * 2.5f, 18, 0x6A4BC0, 2);
			}
		}
		if (hp < maxHp && r.nextInt(100) < 26) {
			for (int i = 0; i < 8; i++) {
				if (pt[i] == 0) {
					px[i] = f.x;
					py[i] = f.y - 10;
					pt[i] = 300;
					break;
				}
			}
		}
	}

	private void gain(int n, float tx, float ty) {
		shards += n;
		say("+" + n, tx, ty);
	}

	void say(String s, float tx, float ty) {
		int o = 0;
		for (int i = 0; i < 6; i++) if (fl[i] < fl[o]) o = i;
		ft[o] = s;
		fx[o] = tx;
		fy[o] = ty;
		fl[o] = 36;
	}

	void hurt(int d, float from) {
		if (inv > 0 || hp <= 0 || won) return;
		hp -= d;
		inv = 46;
		hurtT = 9;
		combo = 0;
		shake = 7;
		flash = 4;
		if (swing) {
			swing = false;
			anchor = -1;
		}
		if (from != 0) {
			vx = from * 4;
			vy = -4;
		}
		Snd.play(Snd.HURT);
		if (hp <= 0) {
			hp = 0;
			if (deadT == 0) deadT = 45;
		}
	}

	private boolean touch(float bx0, float by0, float rad) {
		return abs(bx0 - x) < rad + 6 && abs(by0 - (y - 15)) < rad + 14;
	}

	// ==================================================================
	// Enemies
	// ==================================================================
	private void foe(Foe f) {
		if (f.hurt > 0) f.hurt--;
		if (f.cd > 0) f.cd--;
		if (f.type == Foe.DRONE) {
			drone(f);
			return;
		}
		f.vy += G;
		f.x += f.vx;
		f.y += f.vy;
		f.ground = false;
		float w = f.w();
		boolean blocked = false;
		for (int i = 0; i < ns; i++) {
			if (f.x + w > sx[i] && f.x - w < sx[i] + sw[i] && f.y >= sy[i] && f.y - 28 < sy[i] + sh[i]) {
				if (f.vy >= 0 && f.y - f.vy <= sy[i] + 8) {
					f.y = sy[i];
					f.vy = 0;
					f.ground = true;
				} else if (sk[i] != 2) {
					f.x = f.x < sx[i] + sw[i] / 2 ? sx[i] - w : sx[i] + sw[i] + w;
					f.vx = 0;
					blocked = true;
				}
			}
		}
		if (f.y > -4) {
			kill(f);
			return;
		}
		if (f.stun > 0) {
			f.stun--;
			if (f.ground) f.vx *= 0.7f;
			if (abs(f.x - x) < 16 && f.vx * dir < 0) f.vx = 0;
			return;
		}
		if (f.hurt > 0) {
			if (f.ground) f.vx *= 0.85f;
			return;
		}
		if (!f.ground) return;
		float dx = x - f.x, adx = abs(dx), dy = abs(y - f.y);
		boolean see = deadT == 0 && adx < (f.type == Foe.GUN ? 250 : 170) && dy < 60;
		float want = 0;
		if (f.st == 0) {
			if (see) {
				f.dir = dx > 0 ? 1 : -1;
				if (f.type == Foe.GUN) {
					if (adx < 70) want = -f.dir * 1.5f;
					if (f.cd == 0) {
						f.st = 1;
						f.t = 0;
					}
				} else {
					float reach = f.type == Foe.HEAVY ? 32 : 24;
					if (adx > reach - 4) want = f.dir * (f.type == Foe.HEAVY ? 1.1f : 2 + ch * 0.12f);
					else if (f.cd == 0) {
						f.st = 1;
						f.t = 0;
					}
				}
			} else {
				want = f.dir * 0.8f;
			}
			if (f.x + want * 6 < f.lo && want < 0 || f.x + want * 6 > f.hi && want > 0 || blocked) {
				if (!see) f.dir = -f.dir;
				want = 0;
			}
			f.vx = want;
			f.anim += abs(want) * 0.12f;
		} else {
			f.vx = 0;
			f.t++;
			if (f.type == Foe.GUN) {
				if (f.t == 24) {
					float d = (float) Math.sqrt(dx * dx + (y - f.y) * (y - f.y)) + 1;
					float vyb = clamp((y - f.y) / d * 3.8f, -2, 2);
					shoot(0, f.x + f.dir * 14, f.y - 21, f.dir * 3.8f, vyb, 90);
					Snd.play(Snd.SHOT);
				}
				if (f.t > 34) {
					f.st = 0;
					f.cd = 48 - ch * 4;
				}
			} else {
				boolean hv = f.type == Foe.HEAVY;
				if (f.t == (hv ? 20 : 13)) {
					Snd.play(Snd.SWISH);
					if (dx * f.dir > -6 && adx < (hv ? 40 : 30) && dy < 28) hurt(1, f.dir);
					if (hv) {
						shake = 5;
						dust(f.x + f.dir * 22, f.y, 6);
					}
				}
				if (f.t > (hv ? 32 : 22)) {
					f.st = 0;
					f.cd = hv ? 30 : 22;
				}
			}
		}
	}

	private void drone(Foe f) {
		f.anim += 0.5f;
		if (f.stun > 0) {
			f.stun--;
			f.x += f.vx;
			f.vx *= 0.9f;
			f.y += (y - 14 - f.y) * 0.08f;
			return;
		}
		if (f.hurt > 0) {
			f.x += f.vx;
			f.vx *= 0.9f;
			return;
		}
		float ty = f.home + 8 * (float) Math.sin(time * 0.07 + f.lo);
		boolean see = deadT == 0 && abs(x - f.x) < 210 && abs(y - f.y) < 170;
		if (see) {
			f.dir = x > f.x ? 1 : -1;
			float gx = x - f.dir * 62;
			f.vx += clamp((gx - f.x) * 0.01f, -0.16f, 0.16f);
			ty = clamp(y - 82, f.home - 70, f.home + 40) + 6 * (float) Math.sin(time * 0.09);
			if (f.cd == 0) {
				f.t++;
				if (f.t > 26) {
					float dx = x - f.x, dy = y - 16 - f.y;
					float d = (float) Math.sqrt(dx * dx + dy * dy) + 1;
					shoot(0, f.x, f.y - 2, dx / d * 3.4f, dy / d * 3.4f, 80);
					Snd.play(Snd.SHOT);
					f.t = 0;
					f.cd = 74;
				}
			}
		} else {
			f.t = 0;
			f.vx += f.dir * 0.04f;
			if (f.x < f.lo) f.dir = 1;
			if (f.x > f.hi) f.dir = -1;
		}
		f.vx = clamp(f.vx, -2.4f, 2.4f) * 0.97f;
		f.x += f.vx;
		f.y += (ty - f.y) * 0.05f;
	}

	private void shoot(int t, float x0, float y0, float vx0, float vy0, int life) {
		for (int i = 0; i < NB; i++) {
			if (bl[i] <= 0) {
				bt[i] = t;
				bx[i] = x0;
				by[i] = y0;
				bvx[i] = vx0;
				bvy[i] = vy0;
				bl[i] = life;
				return;
			}
		}
	}

	private void bullets() {
		for (int i = 0; i < NB; i++) {
			if (bl[i] <= 0) continue;
			bl[i]--;
			bx[i] += bvx[i];
			by[i] += bvy[i];
			if (bt[i] == 1) bvy[i] += 0.22f;
			if ((time & 1) == 0) {
				part(bx[i], by[i] - (bt[i] == 2 ? 8 : 0), 0, bt[i] == 2 ? -0.8f : 0, 8, bt[i] == 2 ? 0x8A4BFF : bt[i] == 1 ? 0xFF8A3A : 0xC04BFF, 2);
			}
			boolean gone = false;
			if (bt[i] == 2) {
				if (bx[i] < arena0 || bx[i] > arena1) gone = true;
				if (abs(bx[i] - x) < 11 && y > by[i] - 15 && y - 29 < by[i]) {
					hurt(1, bvx[i] > 0 ? 1 : -1);
				}
			} else {
				for (int k = 0; k < ns && !gone; k++) {
					if (bx[i] > sx[k] && bx[i] < sx[k] + sw[k] && by[i] > sy[k] && by[i] < sy[k] + sh[k]) gone = true;
				}
				if (touch(bx[i], by[i], 3) && deadT == 0) {
					if (atkT > 2 && bt[i] == 0 && inv == 0) { // punch a bolt away
						Snd.play(Snd.BLOCK);
						spark(bx[i], by[i], 6, 0x7FF6FF);
					} else {
						hurt(1, bvx[i] > 0 ? 1 : -1);
					}
					gone = true;
				}
				if (gone && bt[i] == 1) {
					boom(bx[i], by[i], 16);
					Snd.play(Snd.BOOM);
					shake = 5;
					if (abs(bx[i] - x) < 26 && abs(by[i] - y) < 30) hurt(1, x > bx[i] ? 1 : -1);
				} else if (gone) {
					spark(bx[i], by[i], 4, 0xC04BFF);
				}
			}
			if (gone) bl[i] = 0;
		}
	}

	// ==================================================================
	// Bosses
	// ==================================================================
	private void bossStep() {
		Foe f = boss;
		if (!locked && !bossDone && deadT == 0 && x > arena0 + 70) {
			locked = true;
			f.awake = true;
			f.t = 0;
			ckX = safeX = arena0 - 40;
			ckY = safeY = f.home;
			hint = 8;
			hintT = 110;
			Snd.play(Snd.POWER);
		}
		if (!f.awake) return;
		if (locked) {
			safeX = clamp(x, arena0 + 30, arena1 - 30);
			safeY = f.home;
		}
		if (f.hurt > 0) f.hurt--;
		f.t++;
		f.anim += 0.2f;
		if (f.st == 9) { // defeated
			f.vx = 0;
			if (f.type == Foe.EAGLE && f.y < f.home) f.y += 2.5f;
			if (f.type == Foe.ZULMAT && f.y < f.home) f.y = Math.min(f.home, f.y + 4);
			if (f.t % 7 == 0 && f.t < 80) {
				boom(f.x + r.nextInt(50) - 25, f.y - r.nextInt(36), 16);
				Snd.play(Snd.BOOM);
				shake = 8;
			}
			if (f.t == 95) {
				bossDone = true;
				locked = false;
				f.awake = false;
				gain(60, f.x, f.y - 50);
				win();
			}
			return;
		}
		boolean mad = f.hp * 2 < f.max;
		if (f.type == Foe.EAGLE) eagle(f, mad);
		else zulmat(f, mad);
	}

	private void eagle(Foe f, boolean mad) {
		if (f.st == 0) { // patrol and bomb
			float mid = (arena0 + arena1) / 2;
			float gx = mid + (arena1 - arena0) * 0.36f * (float) Math.sin(f.t * 0.035);
			f.dir = gx > f.x ? 1 : -1;
			f.x += clamp(gx - f.x, -6, 6);
			f.y += (f.home - 112 + 12 * (float) Math.sin(f.t * 0.09) - f.y) * 0.08f;
			if (f.t > 20 && f.t % (mad ? 26 : 36) == 0) {
				shoot(1, f.x, f.y - 6, f.dir * 0.6f, 0.5f, 90);
				Snd.play(Snd.SWISH);
			}
			if (mad && f.t % 70 == 40) fan(f.x, f.y - 12, 3);
			if (f.t > (mad ? 110 : 150)) next(f, 1);
		} else if (f.st == 1) { // aim
			f.dir = x > f.x ? 1 : -1;
			f.y -= 0.7f;
			f.tx = clamp(x, f.lo, f.hi);
			if (f.t > (mad ? 20 : 28)) {
				float dx = f.tx - f.x, dy = f.home - f.y;
				float d = (float) Math.sqrt(dx * dx + dy * dy) + 1;
				float sp = mad ? 10.5f : 9;
				f.vx = dx / d * sp;
				f.vy = dy / d * sp;
				next(f, 2);
				Snd.play(Snd.LINE);
			}
		} else if (f.st == 2) { // dive
			f.x += f.vx;
			f.y += f.vy;
			if (abs(f.x - x) < 26 && abs(f.y - 12 - (y - 15)) < 26) hurt(1, f.vx > 0 ? 1 : -1);
			if (f.y >= f.home) {
				f.y = f.home;
				shake = 12;
				Snd.play(Snd.BOOM);
				dust(f.x - 14, f.y, 8);
				dust(f.x + 14, f.y, 8);
				if (mad) {
					shoot(2, f.x + 20, f.home, 4, 0, 120);
					shoot(2, f.x - 20, f.home, -4, 0, 120);
				}
				next(f, 3);
			}
		} else if (f.st == 3) { // stuck in the roof: the chance to hit
			if (f.t % 6 == 0) spark(f.x, f.y - 14, 2, 0xFFE28A);
			if (f.t > (mad ? 62 : 80)) next(f, 0);
		}
		f.x = clamp(f.x, f.lo, f.hi);
	}

	private void next(Foe f, int s) {
		f.st = s;
		f.t = 0;
	}

	private void fan(float x0, float y0, int n) {
		float dx = x - x0, dy = y - 16 - y0;
		float d = (float) Math.sqrt(dx * dx + dy * dy) + 1;
		dx /= d;
		dy /= d;
		for (int i = 0; i < n; i++) {
			float a = (i - (n - 1) / 2f) * 0.3f;
			float c = (float) Math.cos(a), s = (float) Math.sin(a);
			shoot(3, x0, y0, (dx * c - dy * s) * 3.5f, (dx * s + dy * c) * 3.5f, 100);
		}
		Snd.play(Snd.SHOT);
	}

	private void zulmat(Foe f, boolean mad) {
		float dx = x - f.x;
		if (f.st == 0) { // stalk
			f.dir = dx > 0 ? 1 : -1;
			f.x += f.dir * (abs(dx) > 40 ? mad ? 2.3f : 1.7f : 0);
			f.y = f.home;
			if (f.t > (mad ? 22 : 38)) {
				int q = r.nextInt(100);
				if (mad && !f.summoned) {
					f.summoned = true;
					add(Foe.DRONE, arena0 + 90, f.home - 95, arena0, arena1);
					add(Foe.DRONE, arena1 - 90, f.home - 95, arena0, arena1);
					hint = 9;
					hintT = 110;
				}
				next(f, q < 34 ? 1 : q < 64 ? 2 : 3);
			}
		} else if (f.st == 1) { // dash
			int warn = mad ? 13 : 18;
			if (f.t < warn) f.dir = dx > 0 ? 1 : -1;
			else {
				if (f.t == warn) Snd.play(Snd.SWISH);
				f.x += f.dir * 9;
				part(f.x, f.y - 18, 0, 0, 10, 0x7A2BD0, 4);
				if (abs(f.x - x) < 17 && y > f.y - 34) hurt(1, f.dir);
			}
			if (f.t > warn + 20 || f.x <= f.lo && f.dir < 0 || f.x >= f.hi && f.dir > 0) next(f, r.nextInt(100) < 55 ? 5 : 0);
		} else if (f.st == 2) { // ground waves
			if (f.t == 20 || mad && f.t == 38) {
				shoot(2, f.x + 14, f.home, 4.6f, 0, 160);
				shoot(2, f.x - 14, f.home, -4.6f, 0, 160);
				shake = 7;
				Snd.play(Snd.BOOM);
			}
			if (f.t > (mad ? 48 : 34)) next(f, 5);
		} else if (f.st == 3) { // teleport
			if (f.t == 12) {
				f.x = clamp(x + (r.nextInt(2) == 0 ? -110 : 110), f.lo + 10, f.hi - 10);
				f.y = f.home - 84;
				spark(f.x, f.y - 18, 12, 0x8A4BFF);
			}
			if (f.t > 20) next(f, 4);
		} else if (f.st == 4) { // orbs from the air
			f.dir = dx > 0 ? 1 : -1;
			if (f.t == 10 || f.t == 26 || mad && f.t == 40) fan(f.x + f.dir * 12, f.y - 24, mad ? 5 : 3);
			if (f.t > (mad ? 48 : 36)) {
				f.y += 7;
				if (f.y >= f.home) {
					f.y = f.home;
					next(f, 5);
				}
			}
		} else if (f.st == 5) { // out of breath: the chance to hit
			f.y = f.home;
			if (f.t > (mad ? 40 : 54)) next(f, 0);
		}
		f.x = clamp(f.x, f.lo, f.hi);
	}

	private void win() {
		if (won) return;
		won = true;
		wonT = 0;
		inv = 9999;
		Snd.play(Snd.POWER);
	}

	// ==================================================================
	// Items and effects
	// ==================================================================
	private void items() {
		for (int i = 0; i < nsh; i++) {
			if (!got[i] && abs(hx[i] - x) < 17 && abs(hy[i] - (y - 15)) < 24) {
				got[i] = true;
				shards++;
				Snd.play(Snd.SHARD);
				spark(hx[i], hy[i], 3, 0x7FF6FF);
			}
		}
		for (int i = 0; i < 8; i++) {
			if (pt[i] > 0) {
				pt[i]--;
				if (touch(px[i], py[i], 6)) {
					pt[i] = 0;
					if (hp < maxHp) hp++;
					Snd.play(Snd.POWER);
					say("+1", px[i], py[i] - 20);
				}
			}
		}
		for (int i = 0; i < no; i++) if (ot[i] > 0) ot[i]--;
		for (int i = 0; i < nc; i++) {
			if (!con[i] && abs(x - cxs[i]) < 24 && abs(y - cys[i]) < 40) {
				con[i] = true;
				ckX = cxs[i];
				ckY = cys[i];
				if (hp < maxHp) hp++;
				say("CHECKPOINT", cxs[i], cys[i] - 56);
				Snd.play(Snd.POWER);
			}
		}
		for (int i = 0; i < nt; i++) {
			if (trId[i] >= 0 && x > trX[i]) {
				hint = trId[i];
				hintT = 170;
				trId[i] = -1;
			}
		}
		for (int i = 0; i < ns; i++) {
			if (lit[i] && glow[i] < 1) glow[i] += 0.025f;
		}
		if (boss == null && !won && abs(x - exitX) < 22 && abs(y - exitY) < 50 && deadT == 0) {
			if (left() == 0) win();
			else if (hintT < 20) {
				hint = 5;
				hintT = 110;
			}
		}
	}

	/** Position the arrow at the screen edge points to. */
	float goalX() {
		float g = exitX, best = 1e9f;
		for (int i = 0; i < no; i++) {
			if (ohp[i] > 0 && ox[i] < best) best = g = ox[i];
		}
		return g;
	}

	private void part(float x0, float y0, float vx0, float vy0, int life, int c, int s) {
		qi = (qi + 1) % NP;
		qx[qi] = x0;
		qy[qi] = y0;
		qvx[qi] = vx0;
		qvy[qi] = vy0;
		ql[qi] = life;
		qc[qi] = c;
		qs[qi] = s;
	}

	void spark(float x0, float y0, int n, int c) {
		for (int i = 0; i < n; i++) {
			part(x0, y0, (r.nextFloat() - 0.5f) * 6, (r.nextFloat() - 0.6f) * 5, 9 + r.nextInt(8), c, 1 + r.nextInt(2));
		}
	}

	private void dust(float x0, float y0, int n) {
		for (int i = 0; i < n; i++) {
			part(x0 + r.nextInt(10) - 5, y0 - 1, (r.nextFloat() - 0.5f) * 2.4f, -r.nextFloat() * 1.2f, 10 + r.nextInt(6), 0x8C93A8, 2);
		}
	}

	private void boom(float x0, float y0, int n) {
		for (int i = 0; i < n; i++) {
			part(x0, y0, (r.nextFloat() - 0.5f) * 7, (r.nextFloat() - 0.6f) * 6, 12 + r.nextInt(12),
					(i & 1) == 0 ? 0xFFB03A : 0xFF5A2A, 2 + r.nextInt(3));
		}
	}

	private void effects() {
		for (int i = 0; i < NP; i++) {
			if (ql[i] > 0) {
				ql[i]--;
				qx[i] += qvx[i];
				qy[i] += qvy[i];
				qvy[i] += 0.12f;
			}
		}
		for (int i = 0; i < 6; i++) {
			if (fl[i] > 0) {
				fl[i]--;
				fy[i] -= 0.8f;
			}
		}
	}

	/** The scarf is a small chain that follows the neck. */
	private void scarf() {
		scX[0] = x - dir * 2;
		scY[0] = y - 25;
		for (int i = 1; i < 7; i++) {
			scX[i] += -dir * 0.5f - vx * 0.05f;
			scY[i] += 0.55f + 0.7f * (float) Math.sin(time * 0.35 + i * 0.9);
			float dx = scX[i] - scX[i - 1], dy = scY[i] - scY[i - 1];
			float d = (float) Math.sqrt(dx * dx + dy * dy);
			if (d > 4) {
				scX[i] = scX[i - 1] + dx / d * 4;
				scY[i] = scY[i - 1] + dy / d * 4;
			}
		}
	}
}
