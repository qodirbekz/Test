/** All texts of the story and the pictures that go with them. Format: scene|speaker|text. */
final class Story {
	static final String[] NAME = {"BIRINCHI PARVOZ", "QORONG'I BOZOR", "TEMIR BURGUT", "UXLAMAS PORT", "QORA MINORA"};
	static final String[] GOAL = {"Nur ustunigacha yetib bor", "4 ta asirni ozod qil", "Temir Burgutni yeng", "3 ta generatorni yo'q qil",
			"General Zulmatni to'xtat"};

	static final String[][] BEFORE = {
			{"0||Nurobod. Qorong'ilik nimaligini unutgan shahar. Uni Nur O'zagi yoritadi.",
					"1||Bir kecha General Zulmat O'zakni o'g'irladi. Million chiroq birdan o'chdi.",
					"2|LAYLO|Temur! Sen tunda ham yo'l topadigan yagona kuryersan. Shaharga hozir sen keraksan.",
					"2|TEMUR|Doktor Laylo, men faqat pochta tashiyman. Qahramon emasman.",
					"3|LAYLO|Bu Lochin qo'lqopi. Ichida nur-arqon bor. Fonarlarga ilashadi. Yiqilsang, u seni ushlaydi.",
					"4|TEMUR|Mayli. Bu tun kimdir uchishi kerak-ku..."},
			{"4|LAYLO|Zo'r uchding! Qadaming tekkan tomlarda chiroqlar qayta yonyapti. Qo'lqop ularga nur qaytaradi.",
					"1|TEMUR|Bozor tomondan ovoz eshityapman. Odamlar yordam so'rayapti.",
					"5|ZULMAT|Kuryer bola nur o'ynayaptimi? Bozordagilarni qafasga soling. Men uni ko'rmoqchiman."},
			{"2|LAYLO|Qutqarganlaring aytishicha, O'zakni osmonda bir temir qush olib o'tgan.",
					"6|TEMUR|Ko'ryapman uni. Qanoti ikki ko'cha keladi...",
					"6|LAYLO|Temir Burgut! U sho'ng'iganda chekin. Tumshug'i tomga sanchilib qolsa, ur!"},
			{"7|LAYLO|Burgut xotirasida xarita bor ekan. O'zakdan nur so'rayotgan uchta generator portda turibdi.",
					"7|TEMUR|G'alati. Generatorlar shaharga emas, bolalar shifoxonasiga ulangan.",
					"5|ZULMAT|Topibsan-da. Endi Laylodan so'ra: O'zak nima yeydi?"},
			{"8|TEMUR|Doktor, rostini ayting. O'zak nima yeydi?",
					"8|LAYLO|...Tushlarni. Har kecha har bir odamdan bittadan tush. Buni bilganman. Kechir meni.",
					"5|ZULMAT|Qizim yetti yildan beri tush ko'rmaydi. Endi butun shahar uyg'onsin!",
					"9|TEMUR|Ikkalangiz ham shahar uchun qaror qilgansiz. Uning o'zidan esa hech kim so'ramagan."}};

	static final String[][] AFTER = {
			{"4|TEMUR|Men... uchdim. Rostdan ham uchdim!"},
			{"4|BOZORCHI|Rahmat, Tungi Lochin! Nomingni shunday qo'ydik, xafa bo'lmaysan-a?",
					"4|TEMUR|Tungi Lochin... Yoqdi."},
			{"6|TEMUR|Qush quladi. Lekin O'zak uning ichida yo'q edi. Faqat bir xarita."},
			{"7|LAYLO|Generatorlar o'chdi. Temur, senga aytishim kerak bo'lgan bir gap bor. Minoraga borguncha eshit."},
			{"5|ZULMAT|Yengding... Mana O'zak. Endi tanlov seniki, kuryer. Shahar nurmi yoki tushlar?"}};

	static final String[] END_A = {"9|TEMUR|O'zakni qaytaraman. Odamlarga bugun nur kerak.",
			"0||Nurobod yana porladi. Lekin har tong Temur bir savol bilan uyg'onadi: kecha men qanday tush ko'rgan edim?",
			"2|LAYLO|Tushlarni qaytarish yo'lini topamiz. Va'da beraman. Bu safar hammaga aytib.",
			"4||Tomlar ustida esa lochin uchadi. Qorong'ilik hali tugamagan.  YAKUN: NUR"};
	static final String[] END_B = {"9|TEMUR|Sindiraman. O'g'irlangan tushga nur sotib olinmaydi.",
			"10||O'zak ming parchaga bo'lindi. Shahar qorong'i qoldi. Keyin bir derazada fonar yondi. Keyin yana bittasida...",
			"10|ZULMAT|Qizim bugun menga tushini aytib berdi. U uchayotgan ekan. Bir lochin bilan.",
			"4||Nurobod endi o'z chirog'ini o'zi yoqadi.  YAKUN: TUSH"};

	static String hint(int ch, int id, int left) {
		if (id == 0) return ch == 0 ? "LAYLO: Eshityapsanmi? O'ngga yugur. Ko'cha xavfli, faqat tomlardan yur!"
				: "LAYLO: " + GOAL[ch] + ". Men aloqadaman.";
		if (id == 1) return ch == 0 ? "LAYLO: Nur parchalarini yig'. Ular bilan qo'lqopni kuchaytiramiz."
				: ch == 1 ? "LAYLO: Bozorda otuvchilar bor. O'qni HIT bilan qaytarsa bo'ladi."
				: ch == 2 ? "LAYLO: Dronlarni LINE bilan pastga tort, keyin ur."
				: ch == 3 ? "LAYLO: Qalqonlilarni orqadan ur yoki LINE bilan gangit."
				: "LAYLO: Zulmatning eng zo'r odamlari shu yerda. Ehtiyot bo'l.";
		if (id == 2) return ch == 0 ? "LAYLO: Sakra va havoda LINE ni bosib tur. Fonardan osilib uchasan! Qo'yib yuborsang, otilasan."
				: ch == 1 ? "TEMUR: Qafasda odam bor! HIT bilan sindiraman."
				: "TEMUR: Mana generator. HIT bilan sindirsa bo'ladi.";
		if (id == 3) return "LAYLO: Baland devor! Sakra va devor tomonga bosib tur, qo'lqop tirmashadi.";
		if (id == 5) return "Hali ish bor: " + left + " ta qoldi. Strelka yo'l ko'rsatadi.";
		if (id == 6) return "LAYLO: Zulmatning odami! HIT bilan ur. Uzoqdagini LINE bilan o'zingga tort.";
		if (id == 7) return "TEMUR: Hammasi bajarildi! Endi nur ustuniga.";
		if (id == 8) return ch == 2 ? "LAYLO: Sho'ng'iganda qoch, sanchilib qolganda ur!" : "ZULMAT: Kel, kuryer. O'zakni olib ko'r!";
		if (id == 9) return "ZULMAT: Dronlar! Uni to'xtating!";
		return "";
	}

	/** Pictures: 160 units high, x = 0 is the middle of the screen. */
	static float heroX = -4; // the title screen moves the hero aside

	static void scene(int s, int t) {
		float w = Gfx.vw, l = -w / 2;
		Gfx.g.setClip(0, 0, Gfx.W, Gfx.H);
		int top = 0x070B1E, bot = 0x24366E;
		if (s == 1 || s == 5) {
			top = 0x0A0610;
			bot = 0x3A1428;
		} else if (s == 6) {
			top = 0x04141A;
			bot = 0x1F5A62;
		} else if (s == 7) {
			top = 0x0A1014;
			bot = 0x3E5A4C;
		} else if (s == 8 || s == 9) {
			top = 0x0E0820;
			bot = 0x3A2468;
		} else if (s == 10) {
			top = 0x0A0820;
			bot = 0x4A2E4E;
		}
		int step = Gfx.S(3);
		for (int y = 0; y < Gfx.H; y += step) {
			Gfx.g.setColor(Gfx.mix(top, bot, (float) y / Gfx.H * 1.3f));
			Gfx.g.fillRect(0, y, Gfx.W, step);
		}
		java.util.Random r = new java.util.Random(5 + s);
		for (int i = 0; i < 50; i++) Gfx.rect(l + r.nextFloat() * w, r.nextFloat() * 70, 0.6f, 0.6f, 0xB8C4E8);
		if (s == 0 || s == 1 || s == 4 || s == 10) {
			Gfx.circ(w * 0.28f, 26, 13, s == 1 ? 0x7A4A50 : 0xE8F0FF);
			Gfx.circ(w * 0.28f - 4, 23, 3, s == 1 ? 0x6A3E46 : 0xC4D0EA);
			city(l, w, s == 0 ? 80 : s == 4 ? 12 : s == 10 ? 22 : 0, s == 4 ? 128 : 112);
		}
		if (s == 0) core(0, 34, 7, t);
		if (s == 1) { // airship stealing the core
			float x = -10 + (float) Math.sin(t * 0.03) * 4;
			Gfx.tri(x - 5, 30, x + 5, 30, x + 22, 108, 0x5A2038);
			Gfx.tri(x - 5, 30, x + 22, 108, x - 22, 108, 0x5A2038);
			core(x, 58 - (t < 60 ? 0 : (t - 60) * 0.2f) % 20, 5, t);
			Gfx.ell(x, 22, 36, 11, 0x1A1224);
			Gfx.ell(x, 19, 28, 6, 0x33244A);
			Gfx.tri(x - 30, 18, x - 46, 8, x - 38, 28, 0x1A1224);
			Gfx.rect(x - 14, 30, 28, 6, 0x0E0A16);
			for (int i = 0; i < 4; i++) Gfx.circ(x - 10 + i * 7, 33, 1.4f, (t / 8 + i & 3) == 0 ? 0xFF4A6A : 0x7A2A3E);
		}
		if (s == 2) { // the lab
			Gfx.rect(l, 0, w, 160, 0x111A2C);
			for (int i = 0; i < 9; i++) Gfx.rect(l + i * 40, 0, 1, 110, 0x1C2A44);
			for (int k = -1; k < 2; k += 2) {
				Gfx.rect(k * 62 - 24, 22, 48, 34, 0x0A1220);
				Gfx.rect(k * 62 - 22, 24, 44, 30, 0x123248);
				for (int i = 0; i < 7; i++) {
					float h = 4 + 9 * (1 + (float) Math.sin(t * 0.09 + i * 1.1 + k));
					Gfx.rect(k * 62 - 18 + i * 5.4f, 52 - h, 3.4f, h, i % 3 == 0 ? 0xFFB03A : 0x35C8E8);
				}
			}
			Gfx.rect(l, 108, w, 60, 0x0C1422);
			core(0, 52, 8 + (float) Math.sin(t * 0.1), t);
			Gfx.rect(-16, 84, 32, 24, 0x24344E);
			Gfx.ell(0, 84, 18, 4, 0x35C8E8);
			float b = (float) Math.sin(t * 0.1) * 0.1f;
			Fig.draw(Fig.LAYLO, -40, 108, 1, Fig.pose(0.05f, 0.9f + b, 1.9f + b, -0.1f, 0.4f, 0.12f, 0, -0.12f, -0.2f, 0), 1.75f, true, 0);
			Fig.draw(Fig.TEMUR, 42, 108, -1, Fig.pose(0.02f, 0.2f, 0.6f - b, -0.2f, 0.2f, 0.16f, 0.02f, -0.16f, -0.25f, 0), 1.75f, true, 0);
		}
		if (s == 3) { // the glove
			Gfx.rect(l, 0, w, 160, 0x0C1426);
			for (int i = 0; i < 14; i++) {
				float a = i * 0.449f + t * 0.01f;
				float c = (float) Math.cos(a), n = (float) Math.sin(a);
				Gfx.tri(c * 24, 56 + n * 24, c * 130 - n * 9, 56 + n * 130 + c * 9, c * 130 + n * 9, 56 + n * 130 - c * 9, 0x14304A);
			}
			Gfx.limb(-46, 98, -8, 66, 14, 12, 0x26345F);
			Gfx.limb(-34, 88, -14, 71, 15, 14, 0x3C5290);
			Gfx.limb(-26, 92, -16, 60, 2, 2, 0xFFA928);
			Gfx.limb(-8, 66, 10, 52, 13, 12, 0x26345F);
			for (int i = 0; i < 4; i++) {
				float a = -0.9f + i * 0.36f;
				float x1 = 12 + (float) Math.cos(a) * 17, y1 = 50 + (float) Math.sin(a) * 17;
				Gfx.limb(10 + i, 46 + i * 4, x1, y1, 4.4f, 3.6f, 0x3C5290);
				Gfx.tri(x1 - 2, y1 - 3, x1 + 2, y1 + 3, x1 + (float) Math.cos(a) * 10, y1 + (float) Math.sin(a) * 10, 0xFFA928);
			}
			Gfx.limb(2, 66, 16, 72, 4.6f, 3.4f, 0x3C5290);
			core(4, 55, 7, t);
			Gfx.limb(8, 50, w / 2, 8, 0.8f, 0.8f, 0x7FF6FF);
		}
		if (s == 4) { // on the roof edge
			Gfx.rect(l, 104, w, 70, 0x18223C);
			Gfx.rect(l, 104, w, 3, 0x35507A);
			for (int i = 0; i < 40; i++) Gfx.quad(l + i * 14, 110, l + i * 14 + 4, 114, l + i * 14, 118, l + i * 14 - 4, 114, 0x2A6A80);
			for (int i = 1; i < 9; i++) {
				float x0 = heroX - 8 - (i - 1) * 7, x1 = heroX - 8 - i * 7;
				float y0 = 58 + (float) Math.sin(t * 0.14 + i * 0.8 - 0.8) * i * 0.9f, y1 = 58 + (float) Math.sin(t * 0.14 + i * 0.8) * (i + 1) * 0.9f;
				Gfx.limb(x0, y0, x1, y1, 5 - i * 0.35f, 4.7f - i * 0.35f, i % 3 == 0 ? 0xFFD07A : 0xF08A1E);
			}
			Fig.draw(Fig.HERO, heroX, 104, 1, Fig.pose(0.35f, 0.7f, 0.5f, -0.6f, -0.2f, 1.35f, -0.25f, 0.2f, -1.25f, 0), 2.1f, true, 0);
		}
		if (s == 5) { // Zulmat
			for (int i = 0; i < 8; i++) Gfx.quad(-70 + i * 20, 0, -60 + i * 20, 0, -40 + i * 12, 112, -46 + i * 12, 112, i % 2 == 0 ? 0x240E1E : 0x1C0A18);
			Gfx.rect(l, 110, w, 60, 0x0C060E);
			Gfx.ell(0, 111, 50, 6, 0x4A1A34);
			core(34, 46 + (float) Math.sin(t * 0.07) * 3, 8, t);
			Fig.draw(Fig.ZULMAT, -6, 110, 1, Fig.pose(-0.05f, 1.9f + (float) Math.sin(t * 0.07) * 0.06f, 2.2f, -0.4f, -0.1f, 0.18f, 0.02f, -0.2f, -0.28f, 0), 2.35f, true, 0);
		}
		if (s == 6) {
			city(l, w, 14, 118);
			Foe f = new Foe(Foe.EAGLE, 0, 74 + (float) Math.sin(t * 0.08) * 5, 0, 0, 9);
			f.dir = -1;
			float z = Gfx.z, cx = Gfx.cx, cy = Gfx.cy;
			Gfx.z = z * 1.35f; // bigger, around the same point
			Gfx.cx = cx / 1.35f;
			Gfx.cy = 14;
			Fig.eagle(f, t);
			Gfx.z = z;
			Gfx.cx = cx;
			Gfx.cy = cy;
		}
		if (s == 7) { // port
			Gfx.rect(l, 98, w, 70, 0x0C2A30);
			for (int i = 0; i < 12; i++) Gfx.rect(l + (i * 53 + t * 0.3f) % w, 102 + i % 4 * 7, 22, 1, 0x2F6A70);
			for (int k = -1; k < 2; k++) {
				float x = k * 66;
				Gfx.limb(x - 12, 98, x - 6, 30, 1.6f, 1.6f, 0x1A2A2C);
				Gfx.limb(x + 12, 98, x + 6, 30, 1.6f, 1.6f, 0x1A2A2C);
				Gfx.limb(x - 20, 32, x + 42, 22, 2, 1.2f, 0x22383A);
				Gfx.line(x + 32, 24, x + 32, 58 + (float) Math.sin(t * 0.05 + k) * 5, 0x5A6A6A);
				Gfx.rect(x + 25, 58 + (float) Math.sin(t * 0.05 + k) * 5, 14, 9, k == 0 ? 0xB8542A : 0x2A7A7A);
				Gfx.rect(x - 24, 84, 44, 14, k == 0 ? 0x24406A : 0x5A3A2A);
				Gfx.circ(x - 2, 74, 6, 0x2A1450);
				Gfx.circ(x - 2, 74, 3.5f + (float) Math.sin(t * 0.2 + k), 0xB87AFF);
			}
		}
		if (s == 8 || s == 9) { // the core and the stolen dreams
			for (int i = 0; i < 16; i++) {
				float q = (t * 0.006f + i / 16f) % 1, a = i * 2.4f + q * 2;
				float d = (1 - q) * 95;
				float x = (float) Math.cos(a) * d, y = 52 + (float) Math.sin(a) * d * 0.55f;
				Gfx.circ(x, y, 1 + (1 - q) * 3, Gfx.mix(0xE8C8FF, 0x7A5AD0, q));
				Gfx.circ(x + 1, y - 1, 0.8f, 0xFFFFFF);
			}
			core(0, 52, 15, t);
			if (s == 9) Fig.draw(Fig.HERO, 0, 112, 1, Fig.pose(-0.05f, 2.6f, 2.9f, 2.5f, 2.8f, 0.14f, 0, -0.14f, -0.2f, 0), 1.5f, true, 0);
		}
		if (s == 10) { // lanterns
			for (int i = 0; i < 26; i++) {
				float x = l + (i * 61 % 100) / 100f * w + (float) Math.sin(t * 0.03 + i) * 4;
				float y = 118 - (t * (0.18f + i % 4 * 0.05f) + i * 23) % 125;
				float q = 2 + i % 3;
				Gfx.circ(x, y, q * 1.8f, 0x6A3E3A);
				Gfx.quad(x - q, y - q, x + q, y - q, x + q * 0.7f, y + q, x - q * 0.7f, y + q, 0xFFB84A);
				Gfx.rect(x - q * 0.4f, y - q * 0.3f, q * 0.8f, q, 0xFFF0B8);
			}
		}
	}

	private static void core(float x, float y, float r, int t) {
		for (int i = 0; i < 8; i++) {
			float a = i * 0.785f + t * 0.03f, q = r * (1.7f + 0.4f * (float) Math.sin(t * 0.13 + i * 2));
			float c = (float) Math.cos(a), s = (float) Math.sin(a);
			Gfx.tri(x - s * r * 0.3f, y + c * r * 0.3f, x + s * r * 0.3f, y - c * r * 0.3f, x + c * q, y + s * q, 0x2F8FA8);
		}
		Gfx.circ(x, y, r * 1.12f, 0x35C8E8);
		Gfx.circ(x, y, r * 0.86f, 0x9AF4FF);
		Gfx.circ(x - r * 0.2f, y - r * 0.2f, r * 0.45f, 0xFFFFFF);
	}

	private static void city(float l, float w, int lights, float base) {
		java.util.Random r = new java.util.Random(77);
		for (int k = 0; k < 2; k++) {
			int c = k == 0 ? 0x1A2446 : 0x101732;
			float x = l - 8;
			while (x < l + w) {
				float bw = 16 + r.nextInt(18), h = 22 + r.nextInt(34) - k * 8;
				float y = base - h + k * 6;
				int q = r.nextInt(6);
				if (q == 0) {
					Gfx.rect(x, y + 12, bw + 6, 80, c);
					Gfx.dome(x + bw / 2 + 3, y + 13, bw / 2 + 1, 18, Gfx.mix(c, 0x2FB8C8, lights > 50 ? 0.6f : 0.25f));
					Gfx.rect(x + bw / 2 + 2.5f, y - 10, 1, 7, c);
					bw += 6;
				} else {
					Gfx.rect(x, y, bw, 90, c);
				}
				for (float wy = y + (q == 0 ? 18 : 4); wy < base + 4; wy += 5) {
					for (float wx = x + 3; wx < x + bw - 3; wx += 4.5f) {
						int n = r.nextInt(100);
						if (n < lights) Gfx.rect(wx, wy, 1.8f, 2.4f, n % 5 == 0 ? 0x7FE8F0 : 0xFFD07A);
					}
				}
				x += bw + 1;
			}
		}
		Gfx.rect(l, base + 4, w, 60, 0x0A1024);
	}
}
