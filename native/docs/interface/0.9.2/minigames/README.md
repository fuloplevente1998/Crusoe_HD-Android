# A négy minijáték látványa

A [#87](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/87) minijátékai azonos játékállásban. Álló képen balra, fekvőn fent látható a `ccfc166` változat. Jobbra, illetve alul az új rajz látható.

| Minijáték | Álló · 720 × 1280 | Fekvő · 1280 × 720 |
| --- | --- | --- |
| Kókuszdobálás | [Part és pálmák](coconut-portrait.jpg) | [Part és pálmák](coconut-landscape.jpg) |
| Vadászat | [Erdei tisztás](hunt-portrait.jpg) | [Erdei tisztás](hunt-landscape.jpg) |
| Horgászat | [Stég](rod-portrait.jpg) | [Stég](rod-landscape.jpg) |
| Halászat hálóval | [Korallzátony](net-portrait.jpg) | [Korallzátony](net-landscape.jpg) |

A jóváhagyott négy háttér egyetlen WebP képen van. A játék az első minijátéknál tölti be. A pálmákat, a karaktert, az állatokat, a kókuszokat és az eszközöket a játék továbbra is külön rajzolja. A megmaradt 680 × 640 egységes játéktérben ugyanazok a koordináták érvényesek a rajzolásra és az érintésre.

## Eredmények

A [sikeres kókuszszüret](coconut-success.jpg) rövid visszajelzést kapott. A [lejárt horgászidő](rod-timeout.jpg) hosszabb üzenetéhez a panel további sorral bővül.

A képek a GameActivityTest osztály `harvestSceneryInBothOrientations` és `harvestResultsUseTheActivityAndFitShortAndLongMessages` próbáiból készültek Android 36-os Robolectric környezetben, natív Canvas rajzolással. A két változat azonos véletlenmaggal és időlépéssel készült. A fizikai készülékes próba még hátravan.
