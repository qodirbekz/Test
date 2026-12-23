// Tungi Lochin: every image prompt. The page builds the full text as body + style + background.
const STYLE = "STYLE: bold 2D art for a side-scrolling action game. Hand-painted cel shading, 2 to 3 tones per colour, thick clean dark outline, strong simple silhouette that stays readable when shrunk to 100 pixels tall. Large flat shapes, no tiny details, no texture noise. One soft key light from the upper left. Original design, not based on any existing superhero, film, comic or game.";
const NOTEXT = "No text, no letters, no numbers, no logo, no watermark, no border.";
const BG = {
	m: "BACKGROUND: one perfectly flat solid magenta #FF00FF from edge to edge. No gradient, no floor, no cast shadow, no glow around the object, no reflection. Do not use magenta, pink or purple anywhere in the artwork itself.",
	g: "BACKGROUND: one perfectly flat solid green #00FF00 from edge to edge. No gradient, no floor, no cast shadow, no glow around the object, no reflection. Do not use green anywhere in the artwork itself."
};

const LOOK = {
	hero: "an agile young rooftop vigilante called Night Falcon: lean athletic build, fitted royal-blue suit with lighter blue chest and upper arms, turquoise gauntlets and boots, amber belt, a turquoise chevron on the chest like a falcon's breast. A smooth blue helmet shaped like a falcon's head, with a swept-back crest, a short amber beak-like brim and ONE narrow glowing turquoise visor band",
	thug: "a street gang member: slim build, dark purple hooded jacket with a pointed hood, black face shadow with one glowing violet eye slit, violet belt, dark grey trousers, heavy boots, fingerless gloves",
	gunner: "a gang shooter: medium build, dark wine-red hooded jacket with a pointed hood, black face shadow with one glowing red eye slit, red belt and shoulder pad, dark brown trousers, heavy boots",
	heavy: "a gang brute: huge wide shoulders, short thick legs, steel-grey armoured jacket with a hood, black face shadow with one glowing amber eye slit, amber belt, thick armoured boots",
	zulmat: "General Zulmat, the main villain: tall and imposing, dark violet armour with sharp shoulder plates, a black helmet with a crown of three tall horns, one glowing crimson eye slit, crimson belt, long clawed gauntlets"
};
const TITLE = {hero: "Qahramon", thug: "Tayoqli bezori", gunner: "Otuvchi", heavy: "Qalqonli", zulmat: "General Zulmat"};
const EXTRA = {
	hero: ["an open hand with the forearm, fingers curled as if gripping a rope", "Do not draw any scarf or cape."],
	thug: ["a steel baton lying horizontally, handle on the left", "The hands are empty."],
	gunner: ["a short futuristic blaster rifle lying horizontally, barrel pointing right", "The hands are empty."],
	heavy: ["a big round steel shield seen from the front, with an amber boss in the middle", "The hands are empty."],
	zulmat: ["a long torn crimson cape hanging straight down, seen from the side", "The cape is a separate piece, not attached to the torso."]
};
const master = k => `Full-body character design of ${LOOK[k]}. Exact side profile facing RIGHT, standing relaxed, arms hanging slightly away from the body, legs slightly apart, both feet flat. The whole figure is visible with space around it, one character only. ${EXTRA[k][1]} The attached sketch shows the present in-game figure: keep its colours and side view, but redesign it with much better, professional art.`;
const parts = k => `Using the attached character, draw his separated body parts for a 2D cut-out puppet (skeletal animation). Same design, same colours, same scale for every part. All parts are in exact side view facing RIGHT.
Draw exactly 7 separate pieces, none of them touching each other, with wide empty space between them, in two rows.
Top row: (1) head with neck, (2) torso from the neck to the hips without arms, legs or head, (3) ${EXTRA[k][0]}.
Bottom row, every limb straight and perfectly vertical: (4) upper arm from shoulder to elbow, (5) forearm with a closed fist, fist at the bottom, (6) thigh from hip to knee, (7) shin with the boot, toe pointing right.
Every joint end is a full rounded shape that extends a little past the joint, so the pieces overlap without gaps when rotated. ${EXTRA[k][1]}`;

const S = (n, title, refs, text) => ({id: "S" + n, title, ratio: "16:9", refs: ["ref/scene" + n + ".png", ...refs], look: "ref/scene" + n + ".png",
	text: "Wide story illustration for a game cutscene. The attached sketch shows the composition; the other attached images show the characters, keep them exactly the same. " + text + " Cinematic lighting, rich atmosphere, clear focal point. Keep the bottom third calm and dark, a dialogue box will cover it."});

const GROUPS = [
{name: "Sinov: avval shu uchtasi", key: "sinov", why: "Uchalasini qilib menga yuboring. Kesib, o'yinga solib ko'raman. Uslub yoqsa, qolganini shu uslubda davom ettirasiz. Yoqmasa, 40 ta rasm behuda ketmaydi.", items: [
	{id: "Q1", title: "Qahramon, namuna", ratio: "1:1", bg: "m", look: "ref/hero.png", refs: ["ref/hero.png"], note: "Eng muhim rasm. 4-6 variant qiling, eng zo'rini tanlang. Sharf chizilmasin: uni o'yin o'zi jonli hilpiratadi.", text: master("hero")},
	{id: "Q2", title: "Qahramon, qismlari", ratio: "16:9", bg: "m", look: "ref/hero.png", refs: ["Q1"], note: "Shu 7 bo'lakdan yugurish, sakrash, zarba, hamma harakat yig'iladi. Bo'laklar bir-biriga tegmasin.", text: parts("hero")},
	{id: "B1", title: "Bino devori, chiroqlar o'chiq", ratio: "1:1", refs: ["ref/game.jpg"], look: "ref/game.jpg", note: "Yonma-yon va ustma-ust qo'yilganda choki bilinmasligi kerak.", text: "Seamless tileable square texture of a building wall for a 2D game, future Samarkand at night. Exact front view, perfectly flat, no perspective, no vanishing point. Exactly 4 identical windows in a 2 by 2 grid, evenly spaced, each a tall window with a pointed Central Asian arch and a simple carved frame, all windows dark. Wall of muted blue-grey brick with very few simple turquoise tile accents. The left edge continues into the right edge and the top into the bottom without a visible seam. Even lighting over the whole tile, no sky, no ground, no people."}
]},
{name: "Dushmanlar", key: "dushman", why: "Har biriga ikki rasm: avval namuna, keyin uni biriktirib qismlari. Faqat 1-uchlik tasdiqlangach boshlang.", items: [
	...["thug", "gunner", "heavy", "zulmat"].flatMap((k, i) => [
		{id: "D" + (i * 2 + 1), title: TITLE[k] + ", namuna", ratio: "1:1", bg: "g", look: `ref/${k}.png`, refs: [`ref/${k}.png`, "Q1"], text: master(k) + " Match the art style of the attached hero, but do not copy the hero's design."},
		{id: "D" + (i * 2 + 2), title: TITLE[k] + ", qismlari", ratio: "16:9", bg: "g", look: `ref/${k}.png`, refs: ["D" + (i * 2 + 1)], text: parts(k)}
	]),
	{id: "D9", title: "Dron", ratio: "1:1", bg: "g", look: "ref/drone.png", refs: ["ref/drone.png", "Q1"], note: "Parraklar chizilmasin: ularni o'yin aylantiradi.", text: "A small hostile surveillance drone, side view facing RIGHT. Rounded dark steel body, one big glowing violet camera eye at the front, a short barrel under the belly, two thin vertical rotor masts on top, left and right. Do not draw the rotor blades. One object only, fully visible."},
	{id: "D10", title: "Temir Burgut, namuna", ratio: "16:9", bg: "g", look: "ref/eagle.png", refs: ["ref/eagle.png", "Q1"], text: "A giant mechanical eagle, the boss of the level, side view facing RIGHT, wings spread wide. Gunmetal armour plates, wing feathers made of long steel blades, hooked amber beak, one glowing red eye, a round glowing red reactor in the chest, heavy amber talons. Menacing, clear silhouette. The whole machine is visible."},
	{id: "D11", title: "Temir Burgut, qismlari", ratio: "16:9", bg: "g", look: "ref/eagle.png", refs: ["D10"], text: "Using the attached mechanical eagle, draw its separated parts for a 2D cut-out puppet. Same design, colours and scale. Draw exactly 6 separate pieces, none touching, wide empty space between them, in two rows. Top row: (1) body with the chest reactor, without head, wings, tail or legs, facing right, (2) head with neck and beak, facing right, (3) tail. Bottom row: (4) inner half of one wing with its blade feathers hanging down, lying horizontally, (5) outer half of the same wing with blade feathers, lying horizontally, (6) one leg with talons, vertical. Every joint end is rounded and extends a little past the joint."}
]},
{name: "Shahar", key: "shahar", why: "Rangini har bobga o'zim moslayman, shuning uchun bitta to'plam 5 bobga yetadi. Osmon esa har bobda alohida.", items: [
	{id: "B2", title: "Bino devori, chiroqlar yoniq", ratio: "1:1", refs: ["B1"], look: "ref/game.jpg", note: "Yangi rasm emas, B1 ni tahrirlash. Hamma narsa joyida qolsin.", text: "Edit the attached image. Change only one thing: all 4 windows are now lit from inside with warm golden light. Keep the wall, the window shapes, the positions, the framing and the size exactly the same, pixel for pixel. No light spill outside the window frames."},
	{id: "B3", title: "Zamonaviy bino devori", ratio: "1:1", refs: ["B1"], look: "ref/game.jpg", text: "Seamless tileable square texture of a modern high-rise wall for the same game as the attached tile, same art style, same brightness. Exact front view, flat, no perspective. Exactly 4 identical wide rectangular windows in a 2 by 2 grid, evenly spaced, all dark, between smooth dark panels with thin turquoise lines. Left edge continues into right edge, top into bottom, no visible seam. Even lighting, no sky, no ground, no people."},
	{id: "B4", title: "Port devori", ratio: "1:1", refs: ["B1"], look: "ref/scene7.png", text: "Seamless tileable square texture of a port warehouse wall for the same game as the attached tile, same art style, same brightness. Exact front view, flat, no perspective. Riveted corrugated metal, light rust, exactly 4 identical small square windows with bars in a 2 by 2 grid, evenly spaced, all dark. Left edge continues into right edge, top into bottom, no visible seam. Even lighting, no sky, no ground, no people."},
	{id: "B5", title: "Tom cheti", ratio: "4:1", bg: "m", refs: ["B1"], look: "ref/game.jpg", text: "A horizontal roof edge strip for the building in the attached tile, for a 2D side-scrolling game. Exact front view, flat, no perspective. A straight stone ledge with a perfectly level flat top, and under it a frieze of repeating turquoise diamond tiles. The strip runs from the left edge of the image to the right edge at constant height in the middle of the image and tiles horizontally without a seam. Empty background above and below."},
	{id: "F1", title: "Uzoq shahar silueti", ratio: "4:1", bg: "m", refs: ["ref/game.jpg"], look: "ref/game.jpg", note: "Kulrang bo'lishi ataylab: har bobga boshqa rang beraman.", text: "A distant city skyline strip for a parallax background in a 2D side-scrolling game: future Samarkand, with big ribbed domes, slender minarets and tall simple towers mixed together. Exact side view, no perspective. Flat shapes in only 3 shades of cool grey, a few tiny pale lit windows, soft hazy look, no outlines. The buildings stand on the bottom edge and fill the lower 60 percent. The skyline continues from the left edge to the right edge at the same height so it tiles horizontally. Do not draw sky, moon, clouds or stars."},
	{id: "F2", title: "Yaqin shahar silueti", ratio: "4:1", bg: "m", refs: ["F1"], look: "ref/game.jpg", text: "A nearer city skyline strip that goes in front of the attached one, same art style. Darker and larger: rooftops, domes with carved tile bands, market halls with arches, water towers, antennas, chimneys. Exact side view, no perspective. Flat shapes in only 4 shades of dark cool grey, some small pale lit windows. The buildings stand on the bottom edge and fill the lower 70 percent. The left edge matches the right edge so it tiles horizontally. Do not draw sky, moon, clouds or stars."},
	{id: "F3", title: "Port silueti", ratio: "4:1", bg: "m", refs: ["F1"], look: "ref/scene7.png", text: "A harbour skyline strip for the same game as the attached one, same art style: tall cargo cranes, stacked containers, ship masts, a lighthouse. Exact side view, no perspective. Flat shapes in only 4 shades of dark cool grey, a few small pale lamps. The objects stand on the bottom edge and fill the lower 65 percent. The left edge matches the right edge so it tiles horizontally. Do not draw sky, water, moon or clouds."},
	...[["O1", "Osmon, 1-bob", "a clear deep-blue night with a big pale moon at the upper right, thin clouds and many stars"],
		["O2", "Osmon, 2-bob", "a warm plum and dusty orange evening with a huge apricot moon at the upper right and long thin clouds"],
		["O3", "Osmon, 3-bob", "a cold teal night with a white moon at the upper right, wind-torn clouds and faint light beams far away"],
		["O4", "Osmon, 4-bob", "a foggy grey-green night over a harbour, a blurred moon at the upper right, low mist"],
		["O5", "Osmon, 5-bob", "a dark crimson storm night, a blood-orange moon at the upper right, heavy swirling clouds, one distant lightning"]
	].map(([id, title, d]) => ({id, title, ratio: "16:9", refs: ["ref/game.jpg"], look: "ref/game.jpg", text: `Night sky background for a 2D side-scrolling game: ${d}. Only sky: no buildings, no ground, no characters, no birds. Smooth simple shapes, low contrast so that game characters stand out in front of it, darker at the top, lighter towards the horizon.`}))
]},
{name: "Buyumlar", key: "buyum", why: "Bitta rasmda 6 ta buyum. Nur, porlash va zarralarni o'yin o'zi chizadi, rasmda bo'lmasin.", items: [
	{id: "N1", title: "Buyumlar, 1-to'plam", ratio: "3:2", bg: "m", refs: ["ref/game.jpg", "Q1"], look: "ref/game.jpg", text: "Six separate game objects in a neat grid of 3 columns and 2 rows, wide empty space between them, none touching, exact side view, same scale and same art style as the attached hero. (1) a small grey balloon carrying a diamond-shaped amber lantern on two cords, (2) a tall rooftop signal lamp post with a turquoise crystal on top, (3) a square metal air-conditioning box with a round fan, (4) a rooftop water tank on short legs with a conical roof, (5) a small ribbed turquoise dome, (6) a tall thin blue crystal shard."},
	{id: "N2", title: "Buyumlar, 2-to'plam", ratio: "3:2", bg: "g", refs: ["ref/game.jpg", "Q1"], look: "ref/scene7.png", text: "Six separate game objects in a neat grid of 3 columns and 2 rows, wide empty space between them, none touching, exact side view, same scale and same art style as the attached hero. (1) a heavy steel generator with a round violet energy core on top, (2) the same generator broken and burnt out, core shattered, (3) a tall empty prison cage with violet bars and a dark metal roof and floor, (4) a chubby red heart, (5) a round black bomb with a red light, (6) a straight horizontal steel walkway with yellow and black warning stripes."}
]},
{name: "Odamlar", key: "odam", why: "Syujet sahnalarida yuzlari bir xil chiqishi uchun namunalar.", items: [
	{id: "P1", title: "Doktor Laylo", ratio: "1:1", bg: "m", look: "ref/laylo.png", refs: ["ref/laylo.png", "Q1"], text: "Full-body character design of Doctor Laylo, a brilliant Central Asian scientist aged about 40: kind but tired face, long dark-brown hair in a loose braid, round thin glasses, open white lab coat over a turquoise shirt, dark-blue trousers. Exact side profile facing RIGHT, standing, one hand slightly raised as if explaining. One character only, the whole figure visible. Same art style as the attached hero. The attached sketch shows the present in-game figure."},
	{id: "P2", title: "Temur, niqobsiz", ratio: "1:1", bg: "m", look: "ref/temur.png", refs: ["ref/temur.png", "Q1"], text: "Full-body character design of Temur, a 19-year-old Central Asian bicycle courier: friendly determined face, short black messy hair, teal-blue zip jacket, amber belt bag, dark trousers, worn sneakers. Exact side profile facing RIGHT, standing. One character only, the whole figure visible. Lean build like the attached hero, because he is the same person without the suit. Same art style. The attached sketch shows the present in-game figure."},
	{id: "P3", title: "Bozorchi", ratio: "16:9", bg: "m", look: "ref/civil.png", refs: ["ref/civil.png", "Q1"], text: "The same character drawn twice, side by side with wide empty space between, not touching: a cheerful middle-aged Central Asian market trader with a moustache, an ochre quilted robe with a teal sash, a black and white embroidered skullcap, dark-blue trousers. Left: scared, shoulders hunched, both hands holding invisible bars in front of him. Right: happy, both arms raised high. Exact side view facing RIGHT, whole figures. Same art style as the attached hero."}
]},
{name: "Syujet sahnalari", key: "sahna", why: "Eskiz kompozitsiyani ko'rsatadi, uni albatta biriktiring. Pastki uchdan biri tinch bo'lsin, u yerga matn tushadi.", items: [
	S(0, "Nurli shahar", [], "The shining night city of Nurobod, a future Samarkand with domes, minarets and towers, thousands of windows glowing gold and turquoise. High above the centre floats a brilliant turquoise star-shaped energy core. Peaceful and magical."),
	S(1, "O'zak o'g'irlandi", [], "The same city in total darkness, not a single lit window. A black armoured airship with red lamps hangs over the centre and pulls the small turquoise energy core upwards inside a red light beam. Deep crimson and black, ominous."),
	S(2, "Laboratoriya", ["P1", "P2"], "A dim high-tech laboratory with blue screens. On the left Doctor Laylo explains something, on the right Temur listens, doubtful. Between them a small turquoise energy core floats above a round pedestal and lights their faces."),
	S(3, "Lochin qo'lqopi", ["Q1"], "Close-up of the hero's powerful blue and turquoise gauntlet, forearm rising from the lower left, open hand with amber falcon-claw fingertips, a turquoise energy core glowing in the back of the hand, a bright line of light shooting from it to the upper right. Radiating light rays behind."),
	S(4, "Tomda", ["Q1"], "The hero crouches on the edge of a tiled roof at night, facing right, long amber scarf streaming behind to the left. A dark city with a few lit windows and a big pale moon behind. Heroic and quiet."),
	S(5, "Zulmat taxti", ["D7"], "General Zulmat stands in a huge dark hall with tall crimson banners, facing right, torn crimson cape on his shoulders, one clawed hand raised towards the captured turquoise energy core that floats before him and lights his armour."),
	S(6, "Temir Burgut", ["D10"], "The giant mechanical eagle with spread steel wings hovers above dark rooftops, facing left, red eye and red chest reactor glowing, teal stormy sky."),
	S(7, "Uxlamas port", [], "A foggy harbour at night: three huge cargo cranes, containers, black water. Under the cranes three generators glow violet, thick cables run from them. Grey-green mist."),
	S(8, "O'zak va tushlar", [], "A great turquoise energy core in the middle of a dark violet space. Dozens of soft glowing dream bubbles spiral into it from all sides, each with a tiny dream inside: a bird, a boat, a flying child, a tree. Beautiful and unsettling."),
	S(9, "Tanlov", ["Q1", "S8"], "The same violet space with the dream bubbles. The hero stands in the centre and holds the great turquoise energy core above his head with both hands, light pouring over him. The moment of decision."),
	S(10, "Fonarlar kechasi", [], "The dark city at night, and hundreds of small warm paper lanterns rising from the rooftops and windows into a plum sky. Tiny silhouettes of families on the roofs. Hopeful, tender."),
	{id: "T1", title: "Bosh ekran", ratio: "16:9", look: "ref/game.jpg", refs: ["Q1", "ref/game.jpg"], note: "O'yin nomini AI yozmasin, uni kod bilan chizaman.", text: "Key art for a mobile game title screen. The attached hero swings across the night city of future Samarkand on a bright turquoise line of light, body stretched dynamically, facing right, long amber scarf streaming behind. The hero fills the left half of the picture. The right half is calm night sky over domes and minarets, left empty for the game title. Dramatic, rich colours."},
	{id: "T2", title: "Ikonka", ratio: "1:1", refs: ["Q1"], look: "ref/hero.png", text: "Square app icon: close-up of the attached hero's falcon helmet in side profile facing right, glowing turquoise visor, amber beak brim, in front of a big pale moon on a deep blue night. Very simple, bold, readable at 48 pixels. The artwork fills the whole square, no rounded corners."}
]}
];
const full = p => [p.text, STYLE, p.bg ? BG[p.bg] : "", NOTEXT, `Aspect ratio ${p.ratio}${p.ratio === "4:1" ? " (21:9 if 4:1 is not available)" : ""}, highest resolution.`].filter(Boolean).join("\n\n");
// ---- one message with everything, for the Google Flow agent ----
const refName = r => r.startsWith("ref/") ? `sketch ${r.slice(4).replace(/\..*/, "")}` : r;
const WHO = {Q1: "hero", Q2: "hero", D1: "thug", D2: "thug", D3: "gunner", D4: "gunner", D5: "heavy", D6: "heavy", D7: "zulmat", D8: "zulmat"};
const SCENE = "Wide story illustration for a game cutscene. The attached sketch shows the composition; the other attached images show the characters, keep them exactly the same. ";
const SCENE_END = " Cinematic lighting, rich atmosphere, clear focal point. Keep the bottom third calm and dark, a dialogue box will cover it.";
const short = p => {
	const k = WHO[p.id];
	if (k && p.ratio === "1:1") return `Use TEMPLATE CHARACTER. [WHO] = ${LOOK[k]}. ${EXTRA[k][1]}`;
	if (k) return `Use TEMPLATE PARTS. [PIECE 3] = ${EXTRA[k][0]}. ${EXTRA[k][1]}`;
	return p.text.startsWith(SCENE) ? "Use TEMPLATE SCENE. " + p.text.slice(SCENE.length, -SCENE_END.length) : p.text;
};
const allInOne = () => `You are the art director for my original 2D side-scrolling mobile game "Tungi Lochin" (Night Falcon): a courier swings between the rooftops of a dark future Samarkand on a line of light. I will cut your images out and use them as game sprites, so technical precision matters more than beauty. This one message contains the whole project: rules, templates and ${GROUPS.reduce((n, g) => n + g.items.length, 0)} image tasks.

START NOW with task Q1 only: make 4 variants, then stop and wait until I choose one. After my choice do Q2 and B1, then stop again, because I test these three in the game first. Do the other tasks only when I write "continue", group by group.

RULES
1. Nano Banana 3, images only, no video.
2. Follow every task text exactly. Do not shorten it, do not "improve" it, do not add scenery to isolated objects.
3. Name each result with its code and variant (Q1-a, Q1-b) and keep each group in its own collection.
4. Make 4 variants for tasks marked CHARACTER, 2 for the others.
5. ATTACH lists the reference images. "sketch hero" is a file I uploaded to this project. A code such as Q1 means the variant of that task that I approved. If I have not approved it yet, stop and ask.
6. Check every result before showing it: flat background with no shadow or gradient, separate pieces do not touch, nothing is cut off by the edge, exact side view where asked, no text. Redo it if it fails.
7. When I ask for a fix, change only that and keep everything else identical.
8. Highest resolution. If the ratio 4:1 is not available, use 21:9.

ADD TO EVERY PROMPT
${STYLE} ${NOTEXT}

BACKGROUNDS (add the one named in the task)
MAGENTA: ${BG.m.replace("BACKGROUND: ", "")}
GREEN: ${BG.g.replace("BACKGROUND: ", "")}
FULL: the picture fills the whole frame as described.

TEMPLATE CHARACTER
Full-body character design of [WHO]. Exact side profile facing RIGHT, standing relaxed, arms hanging slightly away from the body, legs slightly apart, both feet flat. The whole figure is visible with space around it, one character only. The attached sketch shows the present in-game figure: keep its colours and side view, but redesign it with much better, professional art. If Q1 is attached too, match its art style but do not copy the hero's design.

TEMPLATE PARTS
${parts("hero").replace(EXTRA.hero[0], "[PIECE 3]").replace(" " + EXTRA.hero[1], "")}

TEMPLATE SCENE
${SCENE}[SCENE]${SCENE_END}

${GROUPS.map(g => `##### GROUP: ${g.key.toUpperCase()}\n\n` + g.items.map(p => `${p.id}${WHO[p.id] && p.ratio === "1:1" || /^P|^D10$/.test(p.id) ? " (CHARACTER)" : ""} | ratio ${p.ratio} | background ${p.bg ? p.bg === "m" ? "MAGENTA" : "GREEN" : "FULL"} | ATTACH: ${p.refs.map(refName).join(", ")}\n${short(p)}`).join("\n\n")).join("\n\n")}

Now confirm in one line which sketches you can see, and make Q1.`;
if (typeof module !== "undefined") module.exports = {GROUPS, full, allInOne};
