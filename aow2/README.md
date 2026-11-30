# Art of War 2 Online (J2ME): FPS, hajm va ekran sozlamalari

Samsung A13 va Tecno Spark 20C kabi telefonlarda J2ME Loader orqali o'ynash uchun.

## Nima o'zgardi

| | Asl | Yangi |
|---|---|---|
| Menyu, lobbi, xarita, qo'shin joylash | 10 FPS (100 ms/kadr) | **20 FPS** (50 ms/kadr) |
| Jang | 10 FPS, 2x tugmasi bilan 20 FPS | O'zgarmagan |
| Ekran chizilishini kutish | Protsessor yadrosini 100% band qiladi (fonda ham) | 1 ms uxlab kutadi: protsessor kamroq ishlaydi, telefon kamroq qiziydi |
| Jar hajmi | 1 030 019 bayt | **937 234 bayt** (−9%) |

- **Jang tezligi:** jang simulyatsiyasi kadrga bog'langan va onlayn o'yinchilar bilan "tick"lar bo'yicha sinxronlanadi. Shuning uchun jang tezligiga tegilmagan. Tezroq jang uchun o'yindagi **2x** tugmasidan foydalaning.
- **Menyu va xarita:** u yerdagi har-kadr kod faqat ko'rinadigan maydonni hisoblaydi. Vaqt esa soat bo'yicha o'lchanadi, shuning uchun 20 FPS hech narsani tezlashtirmaydi. Faqat xaritani surish va menyular silliqroq bo'ladi.
- **Hajm:** 322 ta rasm sifat yo'qotilmasdan qayta siqildi (zopflipng). Har bir rasm piksel-piksel asl bilan solishtirildi. Barcha fayllar zopfli bilan qayta joylandi. O'yin ko'radigan ma'lumot o'zgarmagan.

## Ekran o'lchami va boshqaruv (muhim)

O'yin **640 x 360** (16:9) ekran uchun yaratilgan. U sensorli ekranni o'zi boshqaradi: bosilgan nuqta koordinatasini 2 ga bo'lib, 320x180 o'yin maydoniga o'tkazadi.

J2ME Loader'da boshqa o'lcham (masalan, standart 240x320) tanlansa:
- ekranning bir qismi kesiladi;
- bosilgan joylar noto'g'ri tushadi.

J2ME Loader → o'yin → Sozlamalar:

1. **Resolution: 640 x 360**.
2. **Orientation: Landscape**.
3. **Scaling:** ekranga moslash. Telefon ekraniga J2ME Loader o'zi kattalashtiradi.
4. **Virtual klaviatura:** o'chirilgan (o'yinda o'z sensorli tugmalari bor).
5. **Touch input:** yoqilgan.
6. **FPS limit:** 0 (cheklovsiz).

O'yin onlayn: ishlashi uchun internet va `aow2.ru` serveri kerak.

## Qayta yig'ish

```
./build.sh asl_oyin.jar
```

Kerak: JDK 11+, python3, curl, pip. Natija `out/` papkasida.

- `build/PatchAow.java`: kadr vaqti va kutish tsikli (`e` klassi)
- `build/shrink.py`: rasmlarni sifat yo'qotmasdan siqish va jar'ni qayta yozish
- `build/Verify.java`: yangi jar asl bilan bir xil ma'lumot berishini tekshiradi
