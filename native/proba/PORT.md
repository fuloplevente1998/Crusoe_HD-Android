# A 3D-nézet átvitele natív motorra

Kérés: a játék 3D-nézete menjen át a Filamentre, ha a motorpróba beválik. Cél: 60 FPS akadás nélkül Ultrán, változatlan képpel, mentéssel és szabályokkal.

## Miért éri meg

Ugyanazon az úton, 60-as ütemben, Ultrán: a játékban 41 és 12 akadás (40 ms fölött), a próbában 0 és 1 ([mérés](README.md#állapot)). A próbában nincs játéklogika és felület, ezért ez felső becslés: az 1. lépcső mérése dönt.

## Út

A `art/island` 109 fájl, kb. 18 ezer sor. A telefonon a képenkénti saját munka 4 ms, ebből 2,8 ms a kirajzolás és 0,9 ms a növényválogatás; a tárgyak, állatok, Crusoe és a kamera együtt 1 ms alatt marad.

Ezért **a jelenet számítása marad, a rajzolás megy át**:

1. A meglévő JavaScript kiszámolja a jelenetet, de nem rajzol: nincs WebGL-kép, amelyet a rendszernek a játék ablakába kell illesztenie.
2. Képenként csak a változást adja át: mozgás, új vagy eltűnő tárgy, csontok, alakváltás, fény, kamera. A `tools/gather.js` `scene` és `recorder` része ma is pontosan ezt gyűjti, fájlba.
3. A Filament egy saját felületre rajzol a 2D-s kezelőfelület alá. A növényeket natívan válogatja ki (a próbában gépen 1–2 ms).

A Three.js-es rajzoló megmarad tartaléknak, ha a natív motor egy telefonon nem indul el. A mentés és a `GameEngine` nem változik.

## Lépcsők

| # | Mi kerül át | Kész, ha |
|---|---|---|
| 1 | Élő híd: a sziget nappal, napon és esőben, valódi irányítással, a játékon belül, teszt-kapcsolóval | A telefonon ugyanaz a bejárás natívan és a mostani rajzolóval mérve; a natív kevesebbet akad |
| 2 | Éjszaka, alkony, köd, vihar, lámpa, tűz | Képpárok minden időjárásra és napszakra |
| 3 | Tárgyak, állatok és ruhák apró mintái (`coat`, `craft`, `attire`), építmények, tanya, Péntek, tenger, kenu | Képpárok a tárgyleltárról |
| 4 | Kunyhó, sátor, barlang, minijátékok, elhelyezés, koppintás | Minden helyszín bejárva mindkét rajzolóval |
| 5 | Alacsony, Közepes, Magas, Egyedi fokozat; gyenge telefonok; csomagméret | Fokozatonként mérés; a natív az alap, a régi a tartalék |

Minden lépcső külön teszt APK. Mainre csak a felhasználó szavára kerül.

## 1. lépcső, állás

- Kész: a játék oldala képenként egy adatcsomagot adhat (`art/island/native.js`, `?native` címmel): kamera, fény, test a viselt ruhával, tárgyak és állatok változásai, karikák, lábnyomok, kitisztított mezők. A csomag a `drawIsland` válasza, base64-ben. Kapcsoló nélkül a játék nem használja.
- Kész: a natív mag ugyanazzal a `show` hívással rajzol felvételt és élő csomagot (`Moment`, `Island.h`).
- Hátra: az élő csomagok ellenőrzése számítógépen a felvétellel szemben, a natív felület a játékban, a fordítás a kiadási folyamatban, mérés telefonon.

## Kockázatok

- **A híd ára.** Az adat a WebView-ból jön, egy képpel késhet. Ha az 1. lépcsőben ez akadást okoz, a számítás külön JavaScript-motorba kerül, WebView nélkül.
- **Vulkan.** A felhasználó telefonján a próba OpenGL-lel futott; az okát a proba3 jelentése mondja meg.
- **Csomagméret.** A natív könyvtár 3 MB processzortípusonként, az anyagok kb. 0,5 MB.
- **minSdk.** A játék 26, a próba 29. Az eltérés okát az 1. lépcsőben tisztázni kell; régebbi telefonon marad a mostani rajzoló.
