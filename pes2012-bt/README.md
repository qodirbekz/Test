# PES 2012 (J2ME): Android uchun Bluetooth, gorizontal ekran va sensorli boshqaruv

Samsung A13 va Tecno Spark 20C kabi telefonlarda J2ME Loader orqali o'ynash uchun.
FPS o'yinning asl holatida qoldirilgan (55 ms/kadr, ~18 FPS), o'yin tezligi o'zgarmagan.

## Gorizontal ekran (16:9)

J2ME Loader'da o'yin sozlamalarini oching va quyidagilarni belgilang:

1. **Ekran o'lchami (Resolution): 568 x 320** (16:9).
2. **Ekran yo'nalishi (Orientation): Landscape**.
3. **Masshtab (Scaling):** ekranga moslash.
4. **Virtual klaviatura:** o'chirilgan.
5. **Sensorli kiritish (Touch input):** yoqilgan.

O'yin rasmi 240x320 o'lchamda va markazda turadi. Joystik chap panelda, tugmalar o'ng panelda bo'ladi,
shuning uchun maydon va mini-xarita yopilmaydi. Boshqa o'lchamlar ham ishlaydi (masalan 640x360).
O'lcham 240x320 qolsa, o'yin vertikal holatda ishlaydi va tugmalar o'yin ustida chiqadi.

## Sensorli boshqaruv

| Tugma | Vazifasi |
|---|---|
| Joystik (chapda) | Yugurish, 8 yo'nalish. Barmoq qo'yilgan joyda paydo bo'ladi |
| **PASS** (ko'k) | 5 tugmasi: pas; ushlab tursangiz zarba; ikki marta tez bossangiz chuqur pas yoki to'p olish |
| **SHOOT** (qizil) | 0 tugmasi: zarba ("Standard" boshqaruvda) yoki to'p olish |
| **SPRINT** (sariq) | Bir bosish = tezlashish. Ushlab tursangiz tezlik saqlanadi |
| **SWITCH** | O'yinchini almashtirish yoki chuqur pas (\*) |
| **KEEPER** | Darvozabonni chaqirish (#) |
| **II** | Pauza |

Joystik va tugmani bir vaqtda bosish mumkin (multi-touch).

Menyularda:
- surish: tanlov o'zgaradi;
- bosish: OK;
- **SELECT**: chap soft-tugma (NEXT);
- **BACK**: o'ng soft-tugma.

Vertikal rejimda SELECT va BACK pastki burchaklarda joylashgan.

O'yindagi ko'rsatma oynalari **PASS** tugmasi bilan yopiladi.

## Bluetooth: nima o'zgardi

| Muammo (asl o'yinda) | Tuzatish |
|---|---|
| `btl2cap://` (L2CAP) ishlatadi. J2ME Loader'ning ko'p versiyalarida bu yo'q yoki sekin ishlaydi | `btspp://` (RFCOMM). U J2ME Loader'ning hamma versiyalarida ishlaydi |
| Bluetooth endi yoqilganda telefon "ko'rinmas" deydi va o'yin darrov xato beradi | Bu tekshiruv olib tashlandi |
| MediaTek telefonlarda (Tecno, Infinix, itel) qidiruv tugamaydi | Qidiruv 25 soniyada o'zi to'xtaydi |
| Xizmat qidiruvi javob bermasa, o'yin abadiy kutadi | 15 soniyalik chegara qo'yildi |
| Ulanish xatosi tutilmaydi | Telefonlar ulanishda bir-birini tekshiradi (salomlashuv) va xato bo'lsa qayta urinadi |
| Faqat ko'rinadigan telefonlar chiqadi | Juftlangan (paired) telefonlar ham ro'yxatda |
| 2 soniyalik kechikishda o'yin uziladi | 8 soniyagacha chidaydi |

## O'rnatish

1. Ikkala telefonga J2ME Loader'ning eng yangi versiyasini o'rnating.
2. **Ikkala telefonga bir xil jar** o'rnating: `PES2012_BT_Touch.jar`.
3. Android sozlamalari: J2ME Loader → Ruxsatlar → **"Yaqin atrofdagi qurilmalar"** ruxsatini bering.
   Android 11 va undan eski bo'lsa, **Joylashuv** ruxsatini bering va GPS'ni yoqing.
4. Ikkala telefonda Bluetooth'ni yoqing.

## Bluetooth'da o'ynash

1. Birinchi telefon: Bluetooth → **server**. "Ko'rinadigan qilish" so'ralsa, **Ruxsat bering**.
2. Ikkinchi telefon: Bluetooth → **ro'yxatdan tanlash** → birinchi telefonni tanlang.

## Qayta yig'ish

```
./build.sh asl_oyin.jar
```

Kerak: JDK 11+, python3, curl. Natija: `out/PES2012_BT_Touch.jar`.
O'yin fayllari repoga qo'shilmaydi.

- `src/BtNet.java`: yangi Bluetooth kodi (o'yindagi `f` klassi o'rniga)
- `src/TouchPad.java`: sensorli boshqaruv (tugmalarni o'yinga oddiy tugma bosish sifatida uzatadi)
- `build/PatchCanvas.java`: `b` klassiga (o'yin ekrani) sensorli hodisalar va chizishni ulaydi
- `build/Remap.java`: nomlarni o'yin kutgan nomlarga (`f`, `a`, `b`) o'giradi
- `stubs/`: faqat kompilyatsiya uchun interfeyslar
