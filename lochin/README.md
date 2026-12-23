# Tungi Lochin (J2ME)

Syujetli 2D ekshn-platformer. Noldan yozilgan, original qahramon va olam. Personajlar, shahar va hikoya sahnalari
loyiha egasi AI bilan yaratgan rasmlardan kesib olingan (`res/`). Shrift, effektlar (WAV) va musiqa (MIDI) koddan yaratiladi.

**Syujet.** Nurobod shahrini Nur O'zagi yoritadi. General Zulmat uni o'g'irlaydi, shahar zulmatga cho'kadi. Kuryer Temur nur-arqonli
"Lochin qo'lqopi"ni kiyib, tomdan tomga uchadi. Lekin O'zakning ham, Zulmatning ham siri bor. Oxirida tanlov: 2 xil yakun.

5 bob, 4 xil dushman, 2 boss (Temir Burgut, General Zulmat), 3 xil kuch oshirish, saqlash.

## Boshqaruv

| Ekran | Klaviatura | Vazifa |
|---|---|---|
| chap stik | 4 / 6 | yurish; devor tomonga bosib turilsa tirmashish |
| JUMP | 2 | sakrash, devordan sakrash |
| LINE | 0, 1, 3, # | havoda bosib turilsa fonardan osilib uchish, qo'yib yuborilsa otilish; yerda dushmanni tortish |
| HIT | 5 | zarba, o'qni qaytarish |
| II | * | pauza |

## J2ME Loader

Resolution 640 x 360, Orientation Landscape, virtual klaviatura o'chirilgan, Touch input yoqilgan.
O'yin istalgan o'lchamga moslashadi (240 x 320 vertikal ham ishlaydi).

## Yig'ish

`./build.sh` -> `out/TungiLochin.jar` (JDK 11+, curl). Kod haqiqiy CLDC 1.1 / MIDP 2.0 API bilan kompilyatsiya qilinadi va preverify qilinadi.

- `World.java`, `Foe.java`: qoidalar, fizika, bo'limlar generatori, dushmanlar
- `Art.java`: rasmlarni yuklaydi, bo'laklarni aylantiradi va kattalashtiradi, natijani xotirada saqlaydi
- `Atlas.java`: har bo'lakning joyi va bo'g'imlari (`art/tools/pack.py` yaratadi)
- `Draw.java`, `Fig.java`, `Gfx.java`: olam, bo'g'imli personajlar, yordamchi chizish
- `Story.java`: matnlar; `Snd.java`: tovush va musiqa; `View.java`: ekran, menyu, boshqaruv; `Save.java`: saqlash
- `test/`: `Sim` (bot 5 bobni o'taydi), `TouchTest`, `FlowTest`, `SoundTest`, `Shot`, `Poses`. MIDP'ning kompyuterdagi o'rinbosari kerak, u repoda yo'q.

## Rasmlar

`python3 art/tools/pack.py <asl rasmlar> <ro'yxat> res src/Atlas.java` fonni o'chiradi, qahramonlarni 7 bo'lakka kesadi va
`res/` ni yaratadi (Pillow, NumPy, SciPy). Asl katta rasmlar repoda yo'q.
