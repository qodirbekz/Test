/** Enemy or boss. */
final class Foe {
	static final int THUG = 0, GUN = 1, HEAVY = 2, DRONE = 3, EAGLE = 4, ZULMAT = 5;
	int type, hp, max, st, t, hurt, stun, cd, dir = -1;
	float x, y, vx, vy, lo, hi, home, anim, tx, ty;
	boolean ground, dead, awake, summoned;
	float[] pose = new float[10];

	Foe(int type, float x, float y, float lo, float hi, int hp) {
		this.type = type;
		this.x = x;
		this.y = home = y;
		this.lo = lo;
		this.hi = hi;
		this.hp = max = hp;
	}

	float w() {
		return type == EAGLE ? 24 : type == HEAVY ? 10 : type == DRONE ? 9 : 7;
	}

	float h() {
		return type == EAGLE ? 26 : type == HEAVY ? 38 : type == DRONE ? 14 : type == ZULMAT ? 38 : 31;
	}
}
