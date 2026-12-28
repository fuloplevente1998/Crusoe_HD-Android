# A kis szigetek saját hangulata (terv, jóváhagyásra)

A felhasználó kérése: előbb legyenek változatosabban megírva, mindegyik a nevéhez illő hangulattal,
utána jöhet a grafikus. Ma a három terület ugyanabból a pálmából, sziklából és fűből áll.

Nem változik: a pályák járhatósága, a történet, a szabályok és a mentés. Az új díszek nem zárhatnak el utat.
Ultrán semmi nem romolhat, szemcse nem jöhet vissza, a telefon terhelése nem nőhet észrevehetően.

## Uszadék-öböl – amit a tenger hozott
- **Hangulat:** meleg késő délután, világos homok, ezüstszürkére szívott fa, fakókék vászon.
- **Látnivalók:** homokba süllyedt hajóbordák a keleti parton, törött árboc rongyos vitorlával, kötelek,
  hordók, ládák, halászháló úszókkal, hínárcsík a dagály vonalán, apálykor tócsák a gázló körül.
- **Növényzet:** kevés, alacsony pálma; több a parti bozót.
- **Hang:** csobogás, reccsenő fa, sirályok.

## Csendes-zátony – a mozdulatlan víz
- **Hangulat:** nyugodt reggel, türkiz sekély lagúna, fehér homok, rózsaszín és narancs korall.
- **Látnivalók:** korallfejek a tiszta víz alatt, tengeri csillagok, nagy kagylók; az elhagyott tábor rongyos
  sátorral; az északi szirten kőrakás a jelzőtűznek; mohos rönk mint rövidítés; este a Világító ösvény
  kékeszöld fénye a víz szélén.
- **Növényzet:** szélhajlított pálmák, parti fű, kevés bozót.
- **Hang:** halk hullám, madár, szinte semmi szél.

## Ködsziget – ami a ködben rejtőzik
- **Hangulat:** szürkészöld, gomolygó köd (reggel sűrűbb), pala és moha; meleg szín csak a lámpafény.
- **Látnivalók:** romos kővilágítótorony az északkeleti magaslaton, messziről is látszik; mohos forrás kis
  zúgóval; öreg hajóroncs a keleti parton; barlangszáj; az expedíció tábora ládákkal és tépett zászlóval.
- **Növényzet:** nyugaton sűrű, sötét pálma- és páfrányerdő, óriás levelek, gyökerek.
- **Hang:** csöpögés, távoli ködkürtszerű szél, kevés madár.

## Forma (kész a `claude/filament-proba` ágon)
A felhasználó kérésére a **járható pályák** is szabálytalanok lettek (`SHORE` táblák a `DriftwoodCove`,
`QuietReef`, `FogIsland` fájlban): öblök, félszigetek, fodros part, a sziklafalakon kiugrások.
Minden eredeti tárgy, helyszín és történeti útvonal megmaradt. Járható mezők: öböl 125 → 195, zátony
483 → 518, Ködsziget 998 → 979. Régi mentésben a vízre vagy szikla alá került lerakott tárgy partra
kerül, a partra került tutaj vízre csúszik (`ShoreChanges.java`, próba: `ExpansionChecks.redrawnCoast`);
új mentett állapot nincs.

## Képek (Muse, 2026-12)
Szigetenként látkép, parti nézet és tárgylap érkezett (a felhasználótól; az eredetik nincsenek a repóban).
A látképek az átrajzolás előtti vázlatot követik: hangulathoz és tárgyakhoz mérce, a formához a `SHORE`.

## Külön döntés (új tartalom, csak kérésre)
Apálykor plusz leletek az öbölben; kagylógyűjtés a zátonyon; lámpagyújtás a világítótoronyban.
