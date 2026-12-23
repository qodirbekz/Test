/** All texts of the story. Format: scene|speaker|text; scene n is the picture sN.jpg. */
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
}
