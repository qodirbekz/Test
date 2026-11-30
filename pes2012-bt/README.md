# PES 2012 (J2ME): Android uchun Bluetooth tuzatmasi va FPS

Samsung A13 va Tecno Spark 20C kabi telefonlarda J2ME Loader orqali o'ynash uchun.

## Nima o'zgardi

| Muammo (asl o'yinda) | Tuzatish |
|---|---|
| `btl2cap://` (L2CAP) ishlatadi. J2ME Loader'ning ko'p versiyalarida yo'q yoki sekin | `btspp://` (RFCOMM). U J2ME Loader'ning hamma versiyalarida ishlaydi. Har paket bitta yozishda ketadi |
| Bluetooth endi yoqilganda telefon "ko'rinmas" deydi va o'yin darrov xato beradi | Bu tekshiruv olib tashlandi |
| MediaTek telefonlarda (Tecno, Infinix, itel) qidiruv tugamaydi, o'yin "qidirilmoqda"da qotadi | Qidiruv 25 soniyada o'zi to'xtaydi |
| Xizmat qidiruvi javob bermasa o'yin abadiy kutadi | 15 soniya chegara qo'yildi |
| Ulanish xatosi tutilmaydi, o'yin qotib qoladi | Qisqa salomlashuv (handshake) bor: xato ulanish darrov aniqlanadi, keyingi urinishga o'tiladi |
| Faqat ko'rinadigan telefonlar chiqadi | Ro'yxatda juftlangan (paired) telefonlar ham bor |
| 2 soniya kechikishda o'yin uziladi | 8 soniyagacha chidaydi, paketlar navbatda (64 ta) saqlanadi |
| ~18 FPS (har kadr 55 ms) | 25 FPS (40 ms) yoki 30 FPS (33 ms) |

Muhim: o'yin mantig'i kadrga bog'langan. FPS oshganda o'yin tezligi ham oshadi:
25 FPS taxminan 1.4 marta, 30 FPS taxminan 1.65 marta tezroq.

## O'rnatish

1. Ikkala telefonga J2ME Loader'ning eng yangi versiyasini o'rnating.
2. **Ikkala telefonga bir xil jar** o'rnating (`PES2012_BT_25fps.jar` yoki `PES2012_BT_30fps.jar`).
   Yangi Bluetooth protokoli eski jar bilan ishlamaydi.
3. Android sozlamalari: J2ME Loader → Ruxsatlar → **"Yaqin atrofdagi qurilmalar"** (Nearby devices)
   ruxsatini bering. Android 11 va undan eski versiyada **Joylashuv** ruxsatini bering va GPS'ni yoqing.
4. Ikkala telefonda Bluetooth'ni yoqing. Telefonlarni oldindan juftlash (pair) shart emas,
   lekin juftlansa topish osonroq.

## O'ynash

1. Birinchi telefon: Bluetooth → **server (host)**. "Ko'rinadigan qilish" so'ralsa, **Ruxsat bering**.
2. Ikkinchi telefon: Bluetooth → **qo'shilish (ro'yxatdan tanlash)**. Ro'yxatdan birinchi telefonni tanlang.
3. Qidiruv 25 soniyagacha davom etadi.

J2ME Loader sozlamalarida (o'yin → Sozlamalar): **FPS limit = 0** (cheklovsiz) qoldiring.

## Qayta yig'ish (build)

```
./build.sh asl_oyin.jar
```

Kerak: JDK 11+, python3, curl. Natija: `out/PES2012_BT_25fps.jar`, `out/PES2012_BT_30fps.jar`.
O'yin fayllari repoga qo'shilmaydi. Bu yerda faqat tuzatish kodi saqlanadi.

- `src/BtNet.java`: yangi Bluetooth kodi (o'yindagi `f` klassi o'rniga)
- `build/Remap.java`: klass va metod nomlarini o'yin kutgan nomlarga o'giradi (`f`, `a`, `b`)
- `build/patch_fps.py`: `b.class`dagi 55 ms kadr vaqtini o'zgartiradi
- `stubs/`: faqat kompilyatsiya uchun JSR-82 interfeyslari
