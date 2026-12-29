# Péntek

A felhasználó kérte: „Jöhet Péntek a saját kis történetével”. Péntek egyenrangú társ, nem szolga: a neve közös játékból lesz, segít és tanít. Régi recept, cél és tárgyszám nem változott, új tárgy nincs.

## A történet · `Friday.java`, ablakok: `FridayPanel.java`

| Lépés | Mi történik | Mi kell hozzá |
| --- | --- | --- |
| 1 | A 4. naptól idegen lábnyomok a déli homokos parton (23,163). Régi mentésben is elindul. | „Lábnyomok” gomb |
| 2 | Kihűlt, idegen tűzhely a tisztáson (36,158). | egy ennivaló ajándékba |
| 3 | A következő naptól, sötétedés után megjelenik a játékos **saját tábortüzénél**. Ha nem szólítják meg, a következő éjjel újra jön. | „Megszólítás” |
| 4 | A saját táborában él. Kunyhót építenek. | 6 ág, 4 bambusz, 2 kötél |
| 5 | Közös vacsora: +35 étel, +15 energia. | két hal |
| 6 | Sötétedés után közös máglya ott, ahol a nyomai voltak. | 10 ág, 4 száraz fű |
| 7 | Barátok. A máglya minden éjjel ég. | – |

A kunyhó után naponta **egy** dologban segít, a hozományt másnaptól adja át: halászat (2 barna hal), favágás (4 ág, 1 bot), gyümölcsszedés (3 banán), vagy hajnalig megöntözi a veteményest.

A tábora és az éjszakai máglya melegít, világít, és távol tartja a nagymacskákat, mint a saját tábortűz. Az első tennivalót, az irányt és az állapotot a Napló → „Eredmények és társak” mutatja. A hajó elkészültekor Péntek is a fedélzeten van.

Ha a két hely valamelyikén már áll valami, a legközelebbi gyalog elérhető, 5×5 mezőn szabad hely lesz belőle. Csak a tűzhely, a kunyhó és a máglya mezője nem járható, körülöttük mindig szabad az út. A 3×3-as környékük nem építhető be.

## Mentés

A 4-es elrendezés ([HOMESTEAD.md](HOMESTEAD.md)) eddig fenntartott mezői. Amíg nullák, a mentés bájtra a régi. **Az 1.01 a megkezdett történetű mentést már nem olvassa**, az új verzió minden régit olvas.

| Hely | Mező |
| --- | --- |
| 51 | a történet lépése, 0–7 |
| 52 | az ajándék, később a kiadott munka napja |
| 53 | a tábor mezője + 1 |
| 54 | a lábnyomok, később a máglya mezője + 1 |
| 55 | a mai munka: 0 nincs, 1 hal, 2 fa, 3 gyümölcs, 4 öntözés |

Faragványcsere (`tradeCarving`): barátként hetente egyszer, madárért 2 gyógynövény, kecskéért 1 tartósított gyümölcs, hajóért 2 gyanta és 2 szög. A napja a `Nova.TRADE_DAY` mező.

Hogy éppen a játékos tüzénél áll-e, nem mentett állapot.

Ellenőrzés: `FridayChecks` (végigjátszás, sikertelen mentés, útvonalak, beépített helyek, angol szövegek), `FridayViewTest` (ablakok), `FridayArtTest`, `friday.test.mjs`.
