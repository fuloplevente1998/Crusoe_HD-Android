# A déli part két változatban

Álló képen balra, fekvő képen fent a 0.9.1 látható. Jobbra, illetve alul a 0.9.2 fejlesztési változata szerepel. Robinson ugyanazon a mezőn áll délelőtt tízkor. A mellette lévő ág mindegyik képen felvehető.

| Nézet | Álló · 720 × 1500 | Fekvő · 1500 × 720 |
|---|---|---|
| Felülnézet | [Előtte és utána](portrait-2d.jpg) | [Előtte és utána](landscape-2d.jpg) |
| 2,5D | [Előtte és utána](portrait-25d.jpg) | [Előtte és utána](landscape-25d.jpg) |

A felülnézetet a GameActivityTest.hudComparisonOnTheSameBeach rajzolja Android Canvasra Robolectric alatt. A próba a natív állapotot és az átlátszó kezelőfelületet is elmenti. A 2,5D képekhez Chromiumban a megfelelő verzió helyi WebGL-megjelenítője kapta ezt az állapotot és fölé a natív felületet. A kamera északra néz. Fizikai készüléken még ellenőrizni kell a WebView és a Canvas együttműködését, a sebességet, a takarást és a kijelzőkivágásokat.

A dőlésszög állóban 33°, fekvőben 28°. A kamera távolsága a korábbihoz képest 18%-kal nőtt. A láb a kép tetejétől mérve 73%-ra kerül. Az átmenet továbbra is 1,5 másodpercig tart, közben megfordítható.
