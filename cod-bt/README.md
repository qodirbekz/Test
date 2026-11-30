# Call of Duty Bluetooth (J2ME, m3gworks): Bluetooth, sensorli boshqaruv, hajm

Samsung A13 va Tecno Spark 20C kabi telefonlarda J2ME Loader orqali o'ynash uchun.

## Bluetooth: nima o'zgardi

| Muammo (asl o'yinda) | Tuzatish |
|---|---|
| O'yin har kadrda ikki telefon o'rtasida ~33 ta mayda Bluetooth yozuvi yuboradi va har kadr javob kutadi | Bufer qo'shildi: har kadrda ~6 ta yozuv. Ma'lumotlar o'zi o'zgarmagan |
| Telefon qidiruvi tugashini abadiy kutadi. Tecno (MediaTek) qidiruv tugaganini bildirmaydi | 25 soniyalik chegara qo'yildi. Hech kim topilmasa, juftlangan (paired) telefonlar qo'shiladi |
| Xizmat qidiruvi ham abadiy kutadi | 20 soniyalik chegara |
| J2ME Loader ulanish xatosini yashiradi: o'yin "ulandi" deb o'ylab, keyin uziladi | Mijoz hostdan birinchi xabarni 6 soniya kutadi. Kelmasa, 3 martagacha qayta ulanadi |

Bluetooth protokoli o'zgarmagan, shuning uchun eski jar'dagi host bilan ham ishlaydi. Lekin ikkala telefonga yangi jar o'rnatish yaxshiroq.

## Sensorli boshqaruv

O'yin vaqtida ekranga birinchi marta tekkanda chiqadi:

| Joy | Vazifasi |
|---|---|
| Chap tomon (joystik) | Yurish: yuqori/past = oldinga/orqaga, chap/o'ng = yonga; diagonal ham ishlaydi |
| O'ng tomon (bo'sh joy) | Barmoqni chapga yoki o'ngga sursangiz, burilish |
| **FIRE** | O'q uzish (5) |
| **SCOPE** | Pritsel (9) |
| **WEAPON** | Qurolni almashtirish (7) |
| **AMMO** | O'q-dori sotib olish (\*) |
| **BUY** | Xarid menyusi (0) |
| **MENU** | O'yin menyusi (#) |

Yurish va burilishni bir vaqtda qilish mumkin (multi-touch).

Menyularda:
- surish: tanlov o'zgaradi;
- bosish: OK;
- **BACK**: orqaga (#).

Klaviatura ham avvalgidek ishlaydi.

## Hajm

500 684 → 402 495 bayt (−20%):
- keraksiz Windows fayllari (`Thumbs.db`, 12 ta) olib tashlandi;
- rasmlar sifat yo'qotmasdan qayta siqildi;
- 86 ta rasm asli bilan piksel-piksel solishtirilgan.

## J2ME Loader sozlamalari

1. **Resolution:** 640 x 360 (gorizontal 16:9) yoki asl 240 x 320. O'yin ekran o'lchamiga o'zi moslashadi. Spark 20C sekinlashsa, kichikroq o'lcham tanlang (masalan 480 x 270).
2. **Orientation:** Landscape (640x360 uchun).
3. **Virtual klaviatura:** o'chirilgan.
4. **Touch input:** yoqilgan.
5. Android ruxsatlari: **"Yaqin atrofdagi qurilmalar"**. Android 11 va undan eski versiyada **Joylashuv** ham kerak.

## Bluetooth'da o'ynash

1. Birinchi telefon: Multiplayer → **host**. "Ko'rinadigan qilish" so'ralsa, ruxsat bering.
2. Ikkinchi telefon: Multiplayer → **connect** → ro'yxatdan hostni tanlang (qidiruv 25 soniyagacha davom etadi).

## Qayta yig'ish

```
./build.sh asl_oyin.jar
```

Kerak: JDK 11+, python3, curl, pip.

- `src/BtLink.java`: buferli Bluetooth ulanishi, ulanishni tekshirish, qidiruv chegaralari
- `src/CodTouch.java`: sensorli boshqaruv
- `build/PatchCod.java`: o'yin klasslariga ulash (`y`, `av`, `t`, `b`)
- `build/shrink.py`, `build/Verify.java`: hajm va tekshiruv
