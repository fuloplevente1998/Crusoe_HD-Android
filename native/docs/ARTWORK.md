# A projekt grafikai bemenetei

A játékhoz generált rajzok, nem az eredeti JAR-ból kinyert képek. A világ, a natív tarisznya és a készítés ugyanazokat a tárgyikonokat használja. Minden tárgynak saját festett képe van.

| Fájl | Szerep | Méret |
| --- | --- | --- |
| [objects.png](../app/src/main/assets/art/objects.png) | 16 környezeti tárgy | 1254 × 1254 |
| [broken-raft.png](../app/src/main/assets/art/broken-raft.png) | A törött tutaj festett, átlátszó tárgyképe | 384 × 228 |
| [robinson.png](../app/src/main/assets/art/robinson.png) | Nyolcirányú járás és álló póz. A hatodik sor íjász- és horgászpóza már nem használt | 1584 × 1056 |
| [robinson-clothing.png](../app/src/main/assets/art/robinson-clothing.png) | Színezhető fejfedő, felső, lábbeli, hosszú és rövid alsóruha | 1584 × 1584 |
| [robinson-deeds.png](../app/src/main/assets/art/robinson-deeds.png) | Nyolc munkapóz: lehajol, tart, harap, iszik, emel, lecsap, felemel, kopogtat (`build_deed_atlas.py`) | 1408 × 176 |
| [robinson-deeds-clothing.png](../app/src/main/assets/art/robinson-deeds-clothing.png) | Ugyanezek színezhető ruhái: fejfedő, felső, lábbeli, nadrág, ágyékkötő | 704 × 440 |
| [satchel.png](../app/src/main/assets/art/satchel.png) | A hátára vett tarisznya hátulról, félig oldalról és oldalról, Muse nyolcirányú képéből (`build_satchel_atlas.py`) | 288 × 120 |
| [title.png](../app/src/main/assets/art/title.png) | Főmenü illusztrációja | 1672 × 941 |
| [terrain.png](../app/src/main/assets/art/terrain.png) | 16 tereptextúra | 1254 × 1254 |
| [fauna.png.b64](../app/src/main/assets/art/fauna.png.b64) | 16 hal- és állatrajz, cellánként margóval újracsomagolva (`build_fauna_atlas.py`) | 1254 × 1254 |
| [shore.png](../app/src/main/assets/art/shore.png) | 16 kagyló-, parti és gyümölcsikon | 1254 × 1254 |
| [gear.png](../app/src/main/assets/art/gear.png) | 16 szerszám- és felszerelésikon | 1254 × 1254 |
| [supplies.png](../app/src/main/assets/art/supplies.png) | 16 alapanyag- és eszközikon | 1254 × 1254 |
| `camp.webp`, `expansion1.webp`, `expansion2.webp`, `worn1.webp`, `worn2.webp` | Tábori és bővítési tárgyak, ruhák, madarak, óriáskígyó, sima tutaj, vitorla, kövek, óriásrönk; előállítás: [art/items](../../art/items/README.md) | 1254 × 1254 |
| `torch.webp`, a `deeds.webp` 25–43. cellája | A meg nem gyújtott fáklya, a „Mese”, Péntek, a pihenés és a többi műveletgomb festett képe (Muse, 2026-12; a kivágás színes pereme letisztítva) |
| `painted/*.webp` (102 fájl) | Az újabb 2D-dolgok festett képei: barlang, kőrakás, Péntek és tábora, kecskék, papagáj, veteményes, teknős, kenuk, delfin, a 20 érem és a 16 történetkép. Betöltő: `Painted.java`, forráslapok: [art/items/painted](../../art/items/painted), vágás: `scripts/build_painted_art.py` | darabonként, legfeljebb 768 × 512 |
| [cave-rock.jpg, cave-sand.jpg](../../art/island) | A bejárható 3D-s barlang kő- és homokmintája, a felhasználó ChatGPT-vel generált képeiből ismételhetőre vágva. A termek és a tárgyak rajza kódból készül, a felhasználó Muse-képei szerint |  |
| [ground-stones.jpg](../../art/island) | A 3D-s talaj kavics-, köves föld- és repedésmintája, egy képben három rétegként: a kavics és a szórt kő kódból rajzolt, szabálytalan, sötét darabok (a 2D talaj mintájára), a repedezett szikla a felhasználó Muse-képéből ismételhetőre vágva | 512 × 512 |
| Állatok és növények a 3D-ben ([beasts.js](../../art/island/beasts.js), [leaf-paint.js](../../art/island/leaf-paint.js), [trees.js](../../art/island/trees.js)) | A felhasználó Muse-zal készített 28 képes csomagja a minta. A képek nincsenek a repóban és a játékban: a modellek és a levélképek kódból készülnek. | – |

A fájlok SHA-256 ellenőrzőösszege: [artwork-manifest.json](artwork-manifest.json).

A karakteratlasz öt rajzolt nézetéből a három nyugati irány vízszintes tükrözéssel készül. Az egy sorban lévő nyolc járásképkockát a megtett út lépteti, az utolsó oszlop a külön álló póz. A mentés továbbra is a négy alapirányt tárolja.

A hatodik sor külön íjász- és horgászképét a játék már nem rajzolja: az íj, a nyíl, a bot, a csúzli és a háló a játék közben készül (`PlayerArt.java`, `FieldView.java`). A [ruházati atlasz előállítója](../scripts/build_clothing_atlas.py) a pózokhoz igazítja az öt réteget. A motor négy mentett viseleti helye választja ki a vásznon megjelenő réteget, a tárgyazonosító pedig az anyag színét. Járáskor a cipő a lépés adott képkockájához igazodik. A három tükrözött nyugati irány a megfelelő ruharétegeket is tükrözi.


## Előnézetek a natív rajzolóból

A #61 hídtervei a #69 véglegesítése előtt, balra a régi, jobbra a tervezett rajz (nyugati és középső híd, fedélzetről és partról, 720 × 1280 és 720 × 1600): ![Híd 9:16](previews/footbridge-before-after-720x1280.png) ![Híd 9:20](previews/footbridge-before-after-720x1600.png)

![Tarisznya](previews/backpack.png)

![Recept](previews/recipe.png)

[Tárgyikonok](previews/item-icons.png) · [Kés és láda](previews/knife-crate.png). Az előnézetek helyi Android/Skia felületi tesztből származnak; a tarisznya és a recept képén teszthez előkészített készlet szerepel.

A tárgyképek hozzárendelését az `ItemArtMap` tartalmazza (atlasz, cella), az `ItemArt` csak rajzol; a pálya, a tarisznya, a receptkártya és a hozzávalólista ugyanazt a képet mutatja. Nincs két tárgy közös cellával, nincs színszűrő és nincs vonalas pótrajz. Ezt az `EngineChecks` ellenőrzi.

## Gyaloghidak

A FootbridgeArt az IslandTrail két átkelőjéhez külön képet rajzol a nézet létrehozásakor. A pallók és az erezet mintáját a sor száma rögzíti. A GameView a talaj után, a karakter és tárgyak előtt helyezi el a hidakat. A parti rámpák a már járható partmezők közepéig érnek. Az árnyék nem bővíti a járható sávot.

## Használható tutaj

A sima tutaj (94) rönkökből, két keresztrúdból és kötésekből áll, hordóval és kötéltekerccsel, árboc és vitorla nélkül. A vitorlás tutaj (138) külön tárgy, külön képpel. A kettő a térképen, a receptben és a 3D nézetben is ránézésre megkülönböztethető. A fedélzet közepe az alsó széltől a magasság ötödére van, ide kerül a karakter talpa. A 84-es roncs külön rajza megmarad.
