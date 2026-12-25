# A tárgyak 2D-képlapjai

`bash art/items/build.sh` újraépíti a `camp`, `expansion1`, `expansion2`, `worn1` és `worn2` lapot a `native/app/src/main/assets/art` könyvtárba (kb. 10 másodperc, Python: Pillow, numpy, opencv). A retusálatlan lapokat a git-előzményből olvassa (`52d0705`), így a retus sosem fut a saját eredményén.

| Fájl | Feladat |
| --- | --- |
| `split.py` | Az eredeti lapok szétvágása tárgyanként |
| `clean.py`, `marks.py` | A bennragadt papírfoltok és a homokos talp eltávolítása, helyette lágy árnyék; tárgyanként megadva, mi maradjon |
| `raft.py` | Sima tutaj a vitorlás tutaj festett rönkjeiből, vitorla nélkül |
| `fresh.py` | Saját kép a korábban átszínezett tárgyaknak: sirály, pelikán, tukán, íbisz, óriáskígyó, nagy vitorla, kövek, óriásrönk |
| `pack.py` | Közös színhangolás és a WebP-lapok írása |

## A madarak forrása

| Kép | Eredeti | Jog |
| --- | --- | --- |
| `gull.webp` | Robert Havell, John James Audubon után: *Burgomaster Gull*, National Gallery of Art, 1945.8.396 | CC0 (NGA Open Access) |
| `pelican.webp` | Robert Havell, John James Audubon után: *Brown Pelican*, National Gallery of Art, 1945.8.251 | CC0 (NGA Open Access) |
| `ibis.webp` | Robert Havell, John James Audubon után: *Scarlet Ibis*, National Gallery of Art, 1945.8.397 | CC0 (NGA Open Access) |
| `toucan.webp` | John Gould: *A Monograph of the Ramphastidae*, 1834, *Ramphastos carinatus* | Közkincs |

A `plates` mappában a körbevágott, 560 képpontra kicsinyített madarak vannak. A többi kép a projekt saját festett lapjaiból készült.
