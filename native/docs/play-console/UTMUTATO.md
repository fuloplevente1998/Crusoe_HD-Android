# Play áruház és weboldal frissítése · 1.01

Ez az útmutató annak szól, aki a feltöltést végzi (Muse vagy a tulajdonos). Minden szöveg és kép kész, csak a helyére kell tenni. A csomag neve `hu.crusoe.standalone.fresh`, a fejlesztő FulTechStudios.

**A név mindenhol, mindkét nyelven: `Robinson Crusoe: New Adventure`.** A „Robinson Crusoe – Új kaland” és az „A New Adventure” alak megszűnt. Kettősponttal pontosan 30 karakter, ennyi a Play felső határa, gondolatjellel már nem férne bele. A játékban az „Új kaland” gomb marad, mert az új játékot indít.

## 1. Play Console → Fő áruházi adatlap

A magyar (hu-HU) és az angol (en-US) adatlapot is ki kell tölteni.

| Mező | Magyar | Angol |
|---|---|---|
| Alkalmazás neve | `hu-HU/nev.txt` | `en-US/nev.txt` |
| Rövid leírás (80) | `hu-HU/rovid-leiras.txt` | `en-US/rovid-leiras.txt` |
| Teljes leírás (4000) | `hu-HU/teljes-leiras.txt` | `en-US/teljes-leiras.txt` |
| Ikon, 512 × 512 | `ikon.png` | ugyanaz |
| Kiemelt grafika, 1024 × 500 | `kiemelt-grafika.png` | ugyanaz |
| Telefonos képek | `hu-HU/telefon-allo/` 1–8. | `en-US/telefon-allo/` 1–8. |
| 7 és 10 hüvelykes táblagép | `hu-HU/telefon-fekvo/` 1–8. | `en-US/telefon-fekvo/` 1–8. |
| Kiadási megjegyzések (500) | `hu-HU/ujdonsagok-1.01.txt` | `en-US/ujdonsagok-1.01.txt` |

- A Play készüléktípusonként legfeljebb 8 képet enged. Ezért az álló sorozat megy a telefonhoz, a fekvő a táblagéphez. A fekvő képek a telefonhoz is jók, ha a tulajdonos vegyesen szeretné: 5 álló és 3 fekvő.
- A számozás a sorrend: 1–5. 3D, 6–8. 2D. A régi képeket előbb törölni kell.
- Kategória: Játék → Kaland.

## 2. Play Console → Alkalmazástartalom

A táblázat a `play` címkével készült, hirdetés nélküli csomagra igaz. **A tesztreklámos csomagnál** (belső vagy zárt teszt) a Hirdetések és a Hirdetésazonosító válasza Igen (cél: hirdetés vagy marketing), az adatbiztonság pedig a Google [adatközlési oldala](https://developers.google.com/admob/android/privacy/play-data-disclosure) szerint töltendő ki.

| Kérdés | Válasz | Miért |
|---|---|---|
| Adatvédelmi irányelvek | `https://fuloplevente1998.github.io/Crusoe_HD-Android/privacy.html` | A magyar oldal: `adatkezeles.html` |
| Hirdetések | Nem | A `play` build nem tartalmaz hirdetési SDK-t |
| Hozzáférés | Minden funkció belépés nélkül elérhető | A Drive-mentés választható |
| Adatbiztonság: gyűjt vagy megoszt adatot? | Nem | A mentés a telefonon marad. A Drive-mentés a játékos saját tárhelyére megy, a fejlesztő nem fér hozzá |
| Hirdetésazonosító | Nem használja | Nincs hirdetési SDK |
| Tartalmi besorolás | Enyhe, fantázia jellegű erőszak állatokkal szemben (íj, elűző ütés), vér nélkül | Nincs vásárlás, csevegés, szerencsejáték vagy felhasználói tartalom |
| Célközönség | 13 év felett | 13 év alatti célközönségnél a családi irányelvek is érvényesek |

Az adatbiztonsági és a tartalmi kérdőívet a tulajdonos nézze át beküldés előtt, mert ő felel érte. Ha később éles jutalmazott hirdetés kerül a játékba, a hirdetés, az adatbiztonság, a hirdetésazonosító és az adatkezelési oldal is módosul ([ADMOB.md](https://github.com/fuloplevente1998/Crusoe_HD-Android/blob/main/native/docs/ADMOB.md)).

## 3. A feltöltendő csomag

**Nyilvános kiadásba** csak a `play` címkével készült, hirdetés nélküli `Crusoe-Native-Play.aab` való. **Belső vagy zárt tesztbe** a `github` címkével készült `.aab` is mehet, abban Google-tesztreklám van.

A GitHub Releases `Crusoe.apk` fájlja szintén Google-tesztreklámot tartalmaz.

Újabb csomag később így készül: GitHub → Actions → **Native Android update APK** → Run workflow, `build_label`: `play`, a hirdetéses mezők üresen. A kész futás Artifacts részéből 14 napig tölthető le.

Új, személyes fejlesztői fióknál a nyilvános kiadáshoz előbb zárt teszt kell: legalább 12 tesztelő, 14 napig folyamatosan ([Google-leírás](https://support.google.com/googleplay/android-developer/answer/14151465)). A zárt teszt oldala: `https://play.google.com/apps/testing/hu.crusoe.standalone.fresh`.

## 4. Weboldal

A `web/` mappa három fájlja a `gh-pages` ág `docs/` mappájában lévő, azonos nevű fájl helyére kerül. Más fájlt nem kell módosítani, a képek az oldalba vannak ágyazva.

| Fájl | Mi változott |
|---|---|
| `index.html` | Új név, új képek, „2,5D” helyett „3D”, új részek a horgászatról, hajózásról, felfedezésről. Javítva: 144 tárgy és 64 recept van, a korábbi „144 készíthető tárgy” téves volt |
| `adatkezeles.html` | Új név. Leírja, hogy a Drive-mentésnél a fiókazonosító és az e-mail-cím a telefonon tárolódik, és hogy a GitHubos próbakiadásban mintahirdetés van |
| `privacy.html` | Ugyanez angolul |

- A két adatkezelési oldalon a hatálybalépés napja legyen a közzététel tényleges napja (most 2026. december 25.).
- A „Csatlakozás a zárt teszthez” gomb a nyilvános megjelenésig marad, utána törölhető.
- Élő cím: `https://fuloplevente1998.github.io/Crusoe_HD-Android/`

## 5. Egyéb helyek, ahol a régi név állhat

- Google Cloud Console → OAuth beleegyezési képernyő (a Drive-mentés engedélykérésekor ez a név jelenik meg)
- AdMob → az alkalmazás neve, ha már fel van véve
- A GitHub-tároló leírása

## Ellenőrzés a végén

- [ ] Mindkét nyelven az új név, a rövid és a teljes leírás látszik
- [ ] Mindkét nyelven 8 új telefonos és 8 új táblagépes kép van, régi nem maradt
- [ ] A feltöltött csomag verziója 1.01, és nyilvános kiadásnál `play` címkével készült
- [ ] A weboldalon sehol nincs „Új kaland” vagy „2,5D”
- [ ] Az adatvédelmi link a Play-adatlapról megnyílik
