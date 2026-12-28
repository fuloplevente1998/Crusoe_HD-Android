# 1.11 – finomítások

A felhasználó a hét javaslatot együtt kérte („Jöhet az összes”, a végén a grafika Opus 5.6 High-al).
Ág: `claude/filament-proba` (a fejlesztés a `crusoe-1.11` ágon folyt, hogy a `test200` (1.1) ne tartalmazzon félkész
részt). Teszt build: `test201`, verziónév 1.11. Mainre és nyilvános kiadásba csak a felhasználó szavára.

## Kész
1. **A felvett tárgy a tarisznya gombjába repül** +N jelzéssel: `Flights.java` (csak rajz, a tárolt készletet figyeli).
2. **Élő tűzrakás:** füst (`smoke.js`, natívban `veil.mat` 15-ös fajta, 2D-ben `GameView.drawCampfire`), sütéskor
   nyárson forog az étel (`Deed.COOK`, `deeds.js`, `DeedView.overFire`).
3. **Crusoe megmutatja, ha baja van:** liheg, fázik, lerázza a vizet (`Reactions.java`, `Deed.SHAKE/SHIVER/PANT`).
4. **Péntek rövid megjegyzései** magyarul és angolul, ha a közelben van, a tutajon vagy a kunyhóban: `FridayTalk.java`.
5. **A kunyhó emlékei** a polcon és a trófeák körül, a meglévő eredményekből: `Keepsakes.java`,
   `RoomPieces.treasures/catches`, `hut-furniture.js`.
6. **Fotó mód** a szünet menüből: `PhotoMode.java`; a kép az Android fájlválasztójával menthető.
7. **Vihar után partra mosott holmi:** `Washed.java`, 3D `flotsam.js`, angol szövegek a `TextsPart7`-ben.

## Új mentett állapot
`ExpansionState.sea[30]`: ahol a holmi fekszik (mező + 1, vagy 0). `sea[31]`: a fajtája (0–4), a 128-as bit
pedig azt jelzi, hogy vihar volt, és a holmi még nincs kint. A régi mentések változatlanul betöltődnek.
Az 1.1 és a korábbi változatok a két mezőt nem fogadják el: ha 1.11-ben már volt vihar, azt a mentést nem nyitják meg.
A többi újítás nem ment semmit.

## Hátravan
- Grafikai csiszolás kész: füst (natívban eddig nem is látszott, mert a 13-as fajta a szellem anyagára ment), nyárs és
  sült, reakciók, emléktárgyak, partra mosott kupacok (2D-ben `WashedView.java`), a repülő tárgy kicsiről nő. Telefonon nincs kipróbálva.
- Telefonos próba. A sebességet (FPS, melegedés) telefonon még nem mértük.
- Play-szöveg és kiadási jegyzet (`native/docs/releases/1.11.md`) az 1.11-hez, ha a felhasználó kéri a kiadást.
