# Audit · 0.9.4 után (main `c263cf0`, #107)

Állapotfelvétel: 2026-12-13. Bizonyíték: `bash scripts/test_engine.sh`
(61 erőforrás + 1242 motor + 36 túlélési ellenőrzés, zöld), a
PlaythroughChecks/VoyageChecks/EngineChecks próbái és a 125 Android-teszt
(GameActivityTest 114, IslandCameraTest 9, FootbridgeShotsTest 2; GitHubon fut).
A #4–#16 és #87 issue-szövegek a 0.6.0-alpha állapotot rögzítik, ezért a
tábla a kód és a tesztek alapján készült. 📱 = csak fizikai telefonon igazolható.

| Feladat | Jelenlegi viselkedés | Bizonyíték | Hiány | Következő próba |
| --- | --- | --- | --- | --- |
| #5 Előrehaladás, napló | Fejezetek, állapotfüggő Napló, napi feladatok működnek | PlaythroughChecks teljes lánc | Napló-ajánlás minden elakadásnál nem bizonyított | Elakadt mentésekből Napló-ellenőrzés |
| #6 Mentés, migráció | CSV1–CSV8, atomikus mentéspár, journal, Drive | EngineChecks mentéspróbák, GameActivityTest | Folytatásmentés sérült fő fájlja nem esett vissza az ellenőrzőpontra (javítva ebben a PR-ban); Drive éles OAuth 📱 | Kéttelefonos Drive-próba 📱 |
| #7 Árapály, időjárás | Öböl gázlója mindkét vízállással; főszigeti időjárás nincs | VoyageChecks, PlaythroughChecks | Eredeti főszigeti időjárás bizonyíték nélkül nem építhető | Forrásbizonyíték keresése |
| #8 Túlélés, pihenés | Evés/ivás/pihenés/halál, átugrás tesztbuildben | SurvivalChecks 36 | Morál/betegség/eredeti alvásképlet nem bizonyított | Forrásbizonyíték keresése |
| #9 Építés, tároló, ruha | 45 recept, tároló, ruhavédelem, mozgatható sátor | EngineChecks, PlaythroughChecks | Sátor/kunyhó eredeti különbsége nem bizonyított | Telefonos táborpróba 📱 |
| #10 Minijátékok | Négy játék, álló lebegő panel (#106/#107), egyszeri jutalom | EngineChecks, GameActivityTest | Eredeti fizika pontos egyezése; horog/célzás 📱 | 616×1280, kétujjas, forgatás 📱 |
| #11 Tutaj, befejezés | Tutaj, öböl, kalózhajó, klasszikus + zátonyfinálé | PlaythroughChecks teleport nélkül | Telefonos végigjátszás 📱 | Végigjátszás készüléken 📱 |
| #12 Állatok | Mozgás, kontaktus, védelem, vadászat | EngineChecks | Cápa/üldözés nem bizonyított | Mozgó állat kijelölése 📱 |
| #13 Grafika | 2D klasszikus, 2,5D domborzat, minitérkép | GameActivityTest, referenciaképek | Zátony szögletes; 60 FPS mérés 📱 (Codex) | FPS-mérés erdő/tábor/fordulás 📱 |
| #14 Magyarítás | 120 leírás, Napló, panelek magyarul | EngineChecks szövegpróbák | Hosszú nevek minden panelen nem bizonyított | Keskeny kijelző, hosszú nevek 📱 |
| #15 Telefonos ellenőrzés | Motor- és Robolectric-próbák zöldek | test_engine.sh, 125 Android-teszt | Fizikai teljesítmény/érintés/fájlválasztó 📱 | Készülékpróba-menet (lásd HANDOFF) |
| #16 Erőforrás-újratermelődés | 04:00 megújulás, kőmentés CSV7-tel, farmolás kizárva | 61 erőforráspróba, EngineChecks | Régi kőhiányos mentés telefonon 📱 | Régi mentés betöltése készüléken 📱 |
| #87 Látvány, visszajelzés | #86–#107 felület/kamera/minijáték-panel mainen | HANDOFF, referenciaképek | Forgatás, takarás, sebesség 📱 (Codex) | Telefonos látványpróba 📱 |

## Három legfontosabb bizonyított hiány

1. A Csendes-zátony folytatásmentésének sérült fő fájlja mellett az érvényes
   élő ellenőrzőpont nem került betöltésre — a finálé elérhetetlenné vált,
   miközben a klasszikus mentéspár ugyanezt már helyreállította.
   **Ebben a PR-ban javítva** reprodukciós Android-próbával.
2. Fizikai telefonos igazolás hiánya több 0.9.4 ponton (minijáték-panel
   forgatása, horog, fájlválasztó, kamera sűrű erdőben) — szkripttel nem pótolható.
3. 60 FPS cél mérése fizikai készüléken még nem történt meg; Drive éles
   OAuth és kéttelefonos próba szintén nyitott.
