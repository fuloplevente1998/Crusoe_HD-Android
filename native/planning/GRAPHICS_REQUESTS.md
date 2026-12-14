# Grafikai igények és állapot – játékmenet-bővítés

## 1. szakasz (küldetésrendszer)

### Elkészült látványtervek (mockup, nem játékbeli kép)
- Küldetéstárgy-ikonok vázlata (hajónapló-lap, térképrészlet, jelzőfény,
  rakományláda, szextáns, iránytű).
- Napló küldetéslista kártyavázlata (állapot, haladás, jutalomgomb, jelölőgomb).
- Térképjelölő és 2,5D jelzőállomás vázlata karakter-méretaránnyal.
A mockupok a munkaanyagban vannak; a játékba ebben a szakaszban
új grafika nem került, a Napló meglévő panelstílust használ.

### Megvalósított / integrált grafika
- Nincs új tárgyazonosító, ikon vagy modell ebben a szakaszban.
- A térképjelölő meglévő tárgyak meglévő térképi megjelenését nyitja meg.
- Jutalom meglévő tárgy (mangó, vitorlavászon, bambusz, kő), meglévő ikonnal.

### Még hiányzó grafikai elemek (későbbi szakaszokhoz)
- Küldetéstárgyak festett 2D ikonjai és térképi megjelenése (2–3. szakasz).
- Ködsziget 2D/2,5D elemei: kikötő, barlang, rom, jelzőállomás, roncs.
- Új receptek tárgyikonjai és 2,5D modelljei (esővízgyűjtő, szárító,
  lámpás, halcsapda, függőágy stb.), talajkapcsolattal és árnyékkal.
- Időjárási effektek adatkapcsolata (állapot, erősség, napszak) – 4. szakasz.

### Codex közreműködését igénylő feladatok
- Meglévő sziget grafika, kamera, animáció, HUD és teljesítmény (#87).
- A fatörzsek és ágak maradjanak mozdulatlanok; csak a lomb mozogjon enyhén (#136).
- 60 FPS csak készülékes méréssel állítható; ebben a körben mérés nem történt.

## 2–5. szakasz

### Elkészült mockupok (nem játékbeli képek)
- `native/docs/interface/gameplay-expansion/mockup-fog-island.png`
- `native/docs/interface/gameplay-expansion/mockup-camp.png`
- `native/docs/interface/gameplay-expansion/mockup-items-endgame.png`
Mindegyik ikon / térképi / kártya / 2,5D vázlat / karakter melletti
méret nézetet mutat tartalmi csoportonként.

### Megvalósított és integrált grafika
- 24 új tárgy (120–143) saját Canvas-rajzzal `ItemArt.java`-ban:
  világban, Tarisznyában és Készítés-kártyán azonos identitás,
  `ItemArtMap` kulcs mindegyikhez, motor-teszttel ellenőrizve.
- Vitorlás tutaj: tutajrajz + vitorla; építmények nagyobb világméret.
- Ködsziget 2D térkép/minimap, terep, zónanév, HUD időjárás-sor.
- 2,5D: `fog` terület és ködös paletta (`landscape.js`), új tárgyak
  meglévő kit-geometriára képezve eltérő méretben (`world.js` finds),
  bója Ködszigeten rejtve, időjárás fény/ködhatás
  (`IslandFrame` weather/forecast → `daylight.js`, `viewer.js`).
- Új geometria nem került be: rajzolási hívás és memória nem nő;
  60 FPS továbbra is csak készülékes méréssel állítható.

### Még hiányzó / Codexnek
- Dedikált festett 2D atlasz és 2,5D modellek az új tárgyakhoz
  (esővízgyűjtő, szárítóállvány, függőágy, halcsapda, menedék,
  világítótorony-alkatrészek, kincsesláda), talajkapcsolattal,
  árnyékkal, minden kameraállásból olvashatóan.
- Ködsziget saját 2,5D elemei: barlangnyílás, jelzőállomás-torony,
  forrásfelszín. Eső/vihar részecske-effekt, ha a teljesítmény engedi.
- Meglévő sziget grafika, kamera, mozgás, UI, render-optimalizálás
  továbbra is Codexé (#87); törzsek/ágak mozdulatlanok, csak lomb
  mozog enyhén (#136).
