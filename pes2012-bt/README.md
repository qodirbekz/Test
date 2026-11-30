# PES 2012 (J2ME): Android uchun Bluetooth tuzatmasi va sensorli boshqaruv

Samsung A13 va Tecno Spark 20C kabi telefonlarda J2ME Loader orqali o'ynash uchun.
FPS o'yinning asl holatida qoldirilgan (55 ms/kadr, ~18 FPS), o'yin tezligi o'zgarmagan.

## Sensorli boshqaruv

O'yin vaqtida ekranda tugmalar chiqadi (ekranga birinchi marta tekkanda paydo bo'ladi;
faqat klaviaturadan foydalansangiz ko'rinmaydi):

| Tugma | Vazifasi |
|---|---|
| Chapdagi joystik | Yugurish, 8 yo'nalish. Ekranning chap yarmida qayerga bossangiz, joystik o'sha yerda paydo bo'ladi |
| **PAS** (ko'k) | 5 tugmasi: pas; ushlab tursangiz zarba; ikki marta tez bossangiz chuqur pas yoki to'p olish |
| **ZARBA** (qizil) | 0 tugmasi: zarba ("Standard" boshqaruvda) yoki to'p olish |
| **SPRINT** (sariq) | Bir bosish = tezlashish. Ushlab tursangiz tezlik saqlanib turadi. Endi yo'nalishni ikki marta bosish shart emas |
| **\*** | O'yinchini almashtirish yoki chuqur pas |
| **#** | Darvozabonni chaqirish |
| **II** | Pauza |

Joystik va tugmani bir vaqtda bosish mumkin (multi-touch).

Menyularda:
- yuqoriga/pastga surish: tanlov o'zgaradi;
- bosish: OK;
- pastki chap burchak: chap soft-tugma (NEXT);
- pastki o'ng burchak: o'ng soft-tugma (BACK).

O'yindagi ko'rsatma oynalari **PAS** tugmasi bilan yopiladi.

J2ME Loader sozlamalari (o'yin → Sozlamalar):
- **Sensorli kiritish** (Touch input) yoqilgan bo'lsin.
- Virtual klaviaturani o'chirib qo'ying (yoki ekrandan pastga joylashtiring). Aks holda u o'yin tugmalarini yopib qo'yadi.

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
