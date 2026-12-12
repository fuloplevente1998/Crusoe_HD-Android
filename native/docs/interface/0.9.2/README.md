# Crusoe 0.9.2 · Minitérkép, vezérlés és kamera

A 0.9.1-es alap a `main` ágon az `ffab107` commit. A #82, #83 és #84 már benne van. Ez a dokumentum a következő fejlesztés terve. A látványtervek a kezelést és a képkivágást szemléltetik. A játékban a meglévő sziget, a magyar szövegek és az élő játékállás maradnak.

## Melyik képet kövesd?

| Álló nézet · végleges gombelhelyezés | Fekvő nézet · célzott kamerakép |
|---|---|
| [![Ág felvétele](portrait-action.png)](portrait-action.png) | [![Előretekintés a parton](landscape-camera.png)](landscape-camera.png) |

Az álló képen lévő három gomb a mérvadó mindkét tájolásban. A fekvő kameraképen tévesen térképikon látszik a harmadik helyen. Oda a könyvjelzős Napló kerül. A kamera látványtervén szereplő távoli part csak a látótávolságot szemlélteti.

### Korai minitérkép-vázlatok

[Álló minitérkép](portrait-minimap.png) · [Fekvő minitérkép](landscape-minimap.png)

Ezekről a térkép helyét, méretét és a jelölőket vedd át. A régi feliratos sáv és a vízszintes menü elvetett változat.

## Megvalósítási sorrend

1. **Közös kezelőfelület.** A 2D és 2,5D játékban három különálló sötét petrolzöld kör, vékony arany keret és arany vonalikon. Felülről lefelé Tarisznya (hátizsák), Készítés (kalapács), Napló (könyv). Állóban jobb alsó sarok, fekvőben a jobb szél közepe. Nincs közös háttérsáv, állandó felirat vagy külön Térkép gomb. A bal alsó joystick marad. A felszabadult területet töltse ki a pálya.
2. **Élő minitérkép.** Állóban a nézetváltó és szünet alatt jobbra, fekvőben az állapotpanel és az átmeneti üzenet alatt balra. Az üzenet eltűnésekor maradjon a helyén. Kiindulásként a rövid oldal ötöde legyen az átmérő. Kör alakú kivágás, arany perem, kis nagyításjel, víz, part és növényzet. A közös pályaadatok alapján frissüljön a játékos helye és iránya, a tábor, zászlók és kijelölt cél. Tartsa tiszteletben a nagy térkép felfedezési szabályait. A teljes körre koppintva a meglévő nagy térkép nyíljon meg. Visszalépéskor maradjon meg a nézet, a tájolás és a cél. A receptekből indított célkeresés is működjön.
3. **Helyzetfüggő művelet.** A gomboszlop bal oldalán arany, lekerekített gomb sötét, rajzolt ikonnal és rövid szöveggel. Fölötte a cél neve kis sötét címkén. Példa az Ág és a nyitott tenyérrel jelölt Felvétel. További párok a Favágás és fejsze, Horgászat és bot, Főzés és fazék, Pihenés és hold, Építés és kalapács, Ivás és vízcsepp, Tutajozás és evező. Csak az elérhető műveleteket mutasd. Több lehetőségnél mind maradjon elérhető. A gombok ne fedjék egymást.
4. **2,5D követőkamera.** Először csökkentsd a lefelé nézés szögét. Robinson kerüljön az alsó harmadba, maradjon látható a lába és a közeli tárgy. Próbálj 15–20% távolítást, majd a két tájolás képei alapján finomíts. Lágy követés, enyhe távoli köd, folyamatos oda-vissza nézetváltás. Ellenőrizd a terep szélét, a takarást, az érintés és a célpont egyezését és a sebességet. A 2D kamera és a játék szabályai maradjanak meg.

## Kód és ellenőrzés

- A `native/app/src/main/java/hu/crusoe/standalone/GameView.java` fájlban keresd a `NAV`, `controlsLeft`, `openMap`, `drawMap` és `tab>=0` részeket. A rajzolás és az érintés közös méretezést használjon. A menü érintése ne indítson mozgást. Forgatás után se maradjon régi érintési terület.
- Kamera és átmenet a `art/island/follow.js`, `art/island/viewer.js` és `IslandCamera.java` fájlokban. Tesztek a `GameActivityTest.java`, `IslandCameraTest.java` és `art/island/follow.test.mjs` környékén. A régi térképgomb koordinátáira építő teszteket is igazítsd.
- A [0.9.1 teljes GitHub-futása](https://github.com/fuloplevente1998/Crusoe_HD-Android/actions/runs/49013441159) a tesztlépésnél hibázott. A pontos ok még ismeretlen. Különítsd el az alap hibáit az új regresszióktól.
- Ellenőrizd mind a négy kombinációt, keskeny telefonon is. Készíts összehasonlítható játékképeket álló és fekvő módban, 2D-ben és 2,5D-ben, azonos helyen. Próbáld ki az üres partot, az ág felvételét, a többműveletes tábort, a térkép nyitását és a forgatást. Rögzítsd a teszteredményeket és a még hiányzó fizikai próbákat.

## Bemásolható folytatási prompt

```text
Folytasd a fuloplevente1998/Crusoe_HD-Android natív játékot. A terv a codex/092-hud-plan ág native/docs/interface/0.9.2/README.md fájljában van. Olvasd el az AGENTS.md-t, a HANDOFF.md elejét és a tervet, nézd meg a hivatkozott mockupokat. Az aktuális mainből indulj új fejlesztői ágon, a még be nem olvasztott tervet a fenti ágról olvasd. Valósítsd meg a 0.9.2 kezelőfelületét és kameráját a terv szerint. Az álló akcióképet kövesd a gombokhoz, a fekvő kameraképet a látószöghöz. A harmadik ikon Napló, a nagy térképet a minitérkép nyitja. Őrizd meg a mentéseket, recepteket, a közös pályát, a Drive-ot és a pihenésátugrást. Ellenőrizd a 0.9.1 ismert CI-hibáját, futtasd a célzott teszteket, készíts összehasonlító képeket, frissítsd a HANDOFF.md-t, majd push és piszkozat PR. Kiadást és verzióemelést külön kérésre végezz. Magyarul, tömören válaszolj. Nagy fájloknál rg -n után csak a releváns sorokat olvasd, tesztkimenethez tail -n 30.
```
