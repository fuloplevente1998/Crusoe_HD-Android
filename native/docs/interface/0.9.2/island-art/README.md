# A déli part nappal és éjszaka

A [#87](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/87) szigeti grafikája. Minden képpárban balra vagy felül a `ccfc166` állapot, jobbra vagy alul az új rajz látható.

| Napszak | Nézet | Álló · 720 × 1500 | Fekvő · 1500 × 720 |
| --- | --- | --- | --- |
| 10:00 | 2D | [Kezelőszervek](day-portrait-2d.jpg) | [Kezelőszervek](day-landscape-2d.jpg) |
| 10:00 | 2,5D | [Part és rönkök](day-portrait-25d.jpg) | [Part és rönkök](day-landscape-25d.jpg) |
| 21:00 | 2D | [Kezelőszervek](night-portrait-2d.jpg) | [Kezelőszervek](night-landscape-2d.jpg) |
| 21:00 | 2,5D | [Esti fények](night-portrait-25d.jpg) | [Esti fények](night-landscape-25d.jpg) |

A `GameActivityTest.islandArtComparisonOnTheSameBeach` rögzített helyen, két napszakban készíti el az Android Canvas képet, az átlátszó kezelőfelületet és a WebGL-nek átadott állapotot. A próba egy rönköt, egy óriásrönköt és egy kijelölt ágat helyez a jelenetbe. Ez csak a tesztben történik. A 2,5D képeken Chromium rajzolta a játék helyi WebGL-nézetét, fölé került az Android esti színrétege és a natív kezelőfelület.

## Grafikai források

- A két rönköt a `props.py` készíti. Az `art/island` könyvtárban az `npm run models` Blender 4.3.2-vel újraépíti a modellcsomagot. Az óriásrönk vastagabb, mohás, két ágcsonkkal. A kéreg mintázata a fával együtt fordul.
- A `menu.webp` két sorban tartalmazza a tarisznya, a készítés, a napló és a felvétel rajzát. Az `actions.webp` kilenc további művelethez ad ikont. A két, ehhez a játékhoz generált képet az `IslandHud` használja mindkét kameranézetben.

## Telefonos ellenőrzés

Ugyanazon a partszakaszon válts nézetet, fordítsd el a telefont, majd járd körbe mindkét rönköt. Érdemes megnézni a vágásfelületet, az éjszakai olvashatóságot és az érintési célokat. A sebességet és a WebView megjelenését fizikai készüléken még ellenőrizni kell.
