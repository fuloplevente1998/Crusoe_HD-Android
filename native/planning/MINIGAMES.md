# Natív minijátékok – 0.6.0

Saját Java-szimuláció és Android Canvas-felület, eredeti végrehajtható kód nélkül. Az eredeti szabályokat a felhasználó helyi példányán ellenőriztük; a nyilvános forrás nem tartalmazza a kereskedelmi JAR/JAD-ot vagy a visszafejtett kódját.

## Irányítás

A vadászat, kókuszdobálás és horgászat közös, folyamatos érintőkart használ. Az oldalirány a szöget, a fel/le irány az erőt változtatja a ballisztikus játékokban; horgászatkor két tengelyen a horgot mozgatja. A külön akciógomb másik ujjal is megnyomható. Elengedéskor a kar középállásba tér, de a beállított szög és erő megmarad. A kar elengedése nem lő és nem akasztja meg magától a horgot.

Az érintésmegszakítás, menüváltás és háttérbe küldés elengedi az aktív vezérlést. Visszatéréskor új érintés kell a folytatáshoz. A még repülő lövedék iránya utólag nem változtatható. A szög 10–85°, az erő 40–100%; a kezdőérték 70° és 40%. A vadászat röppályajelzője a lefelé tartó szakaszt is kirajzolja. Az arany karika előre jelzi, ha a nyíl hegye az állat várható helyzetét eléri. A horgászat egy mellément megakasztástól folytatódik a kör eredeti 45 másodperces natív időkeretén belül. A fizika és az érzékenység új megvalósítás, nem igazoltan azonos az eredetivel.

A vadászat sűrűbb időpontokban keresi a lefelé tartó nyíl várható találatát. A kókuszdobás a tényleges kőpályához tartozó céljelzést és az első találatból hátralévő időt mutatja. Horgászatnál arany jelzés mutatja a megakasztható helyzetet, és látható a 45 másodperces körből hátralévő idő. A horog elhúzása csak pozicionál. Megakasztáshoz külön gomb vagy rövid koppintás használható, felhúzáshoz a gomb, az érintőkar vagy a felszínre húzott horog.

A vadászat és a horgászat külön karakterpózt használ. A karakteren ugyanaz az öltözet jelenik meg, mint a szigeten. A vadászíj és az induló nyíl a beállított szöggel fordul, repülés közben a nyíl iránya a sebességvektort követi. A horgászbot a horog irányába mozdul, kapáskor hajlik, és a zsinór a bot hegyétől fut a horogig.

## Az eredetiben ellenőrzött, használt szabályok

- Horgászbot: 14-es eszköz, 90-es giliszta, szomszédos 5-ös terepkód. A lehetséges fogások 40, 56, 57, 58. A horog megakasztása után a halat a felszínre kell húzni. Az érintőkar mellett a közvetlen horoghúzás is használható.
- Háló: 83-as eszköz, 26-os burgonya, szomszédos 4-es terepkód. Legfeljebb öt merítés, legalább tíz elfogott hal. A siker egy tárgyat ad, nem tíz darabot. Az eredeti véletlen jutalomlista 59, 60, 2; a 60-as bejegyzés szőnyeg. Ezt egyelőre megtartjuk.
- Íj: 81-es eszköz, 45-ös nyílbejegyzés. Egy készletegység tízlövéses minijátékot jelent, ezért a felület nyílcsomagként magyarázza. Csak a lefelé tartó lövedék találata számít. Siker esetén az állat kikerül a világból, egy példány a tarisznyába kerül. A célpont harmadik tárgyadatoszlopának értéke 81.
- Kókusz: a világ 18-as dekorációs kódú pálmatípusa használható kővel (3). Egy kókuszt két külön dobás találata mozdít le. Az első találat 11 másodpercig érvényes, majd a kókusz visszaáll. Legalább öt kókuszt kell leverni, legfeljebb tíz dobásból. Egy dobás több külön kókuszt is érinthet. A leesés megjelenik, a sikeres kör jutalma egy 1-es kókuszbejegyzés.
- Veszélyes vadászat sikertelenségekor a védelem nélküli sérülés: alligátor/jaguár 50, zöld kígyó 10, boa 20 életpont.

## Natív szabályok és tudatos eltérések (#10)

- A lövedékfizika, célméretek, elrendezés és sebességek új megvalósítások. Az eredeti célzás minden lövés utáni visszaállítása helyett itt megmarad a beállítás. A bot 45 másodperces korláttal működik, az eredeti teljes menekülési/horogmozgási modell nincs átültetve.
- A kókuszjáték 5–7 célpontot sorsol, két eltolt sorban. Az eredeti öt–hét kókuszt választott változó pálmaelrendezésből. A natív változat minden közeli 18-as dekorációs pálmánál indítható; az eredetiben a pálma véletlen belső képkockája (8) is feltétel volt. A hozzáférést a játékos számára látható pálmához kötjük, így egy rejtett képkocka nem akadályozza a dobást.
- Most egy kő fogy egy teljes kókuszos kör indításakor. Az eredeti kő-újrahasználati/kopási számlálója és az eredmény utáni automatikus következő minijáték-indítás nincs átültetve. A pálma nem tűnik el, a kör újraindítható új kővel.
- A háló hét halból álló egyszerűsített hullámokat használ. A kiválasztott szárazföldi állat mellett a legközelebbi, szintén elérhető másik szárazföldi állat is megjelenik. Egy lövés legfeljebb egy egyedet talál el. A két külön pálya kis kijelzőn is megkülönböztethető. A vadászati kudarc ugyanazt a ruházati védelmet használja, mint a szigeti támadás. Sikertelen körnél az eredetileg kiválasztott állat jelenti a veszélyt. [Szigeti állatok](ORIGINAL_AUDIT_0_8.md#állatok-a-szigeten)
- A minijáték közben a világ ideje és túlélési értékei szünetelnek. Az eredeti összes erőnléti és morálhatása még nincs átültetve.
- A csali, kő vagy nyílcsomag indításkor fogy el. Megszakítás vagy folyamatújraindítás sem adja vissza. Folyamaton belüli háttérbe helyezés szüneteltet; folyamatkilövés után a szigetre tér vissza a játék az elhasznált készlettel. A lezárt jutalom mentődik. Tele tarisznyánál a sikeres vadászat nem tünteti el az állatot jutalom nélkül. A bot 45 másodperces köre akasztott hallal is lejárhat; ilyenkor kifejezett üzenet jelzi, hogy a giliszta elfogyott és jutalom nincs.
- A grafika és az animáció fejlesztés alatt áll; több faj még közös képet használ.

A 45 másodperces botidő és a háló hét halból álló, merítésenként újrainduló hulláma rövid, önálló mobilos köröket ad. A jutalomlistát megtartottuk a 60-as szőnyeggel együtt. A célzás elengedése nem lő, a következő körhöz külön indítás kell. Az egy kő/kör szabály és az idő megállítása megszakításkor is egyértelmű költséget ad. A saját célméretek, 600 egység/s² gyorsulás és a nyílhegyre számított ütközés a képernyőn látható előrejelzést követik. A történeti képletek teljes egyezése nem igazolt.

## Ellenőrzés

A tiszta Java-motorvizsgálat valódi lövedékröptetésekkel éri el az öt kókuszos célt: az egy és két találat különbsége, 11 másodperces visszaállás, tízdobásos korlát, egyszeri költség és jutalom is ellenőrzött. A joystick két tengelye, elengedett és hibás bemenet, határok és halászati horogmozgás is vizsgált. A 4. lépés regressziós próbái külön ellenőrzik a horogpozicionálás és akasztás szétválasztását, a 45 másodperces határt, a lefelé tartó nyíl előnézetét, a tele készletes vadászatot, az eredménymentési hiba rollbackjét sikerült és sikertelen vadászatnál, valamint a háló- és kókuszmegszakítás elszámolását.

Az Android/Skia-tesztek valódi, külön ujjazonosítókkal küldött kétujjas eseményekkel tartják a kart és adják le a lövést; elengedés, ACTION_CANCEL és háttérből visszatérés után is ellenőrzik a viselkedést. A horgászati érintőkar és külön megakasztásgomb teljes fogási, felhúzási és mentési folyamata is lefut.

A helyi ellenőrzés a változatlan 0.3.1-es és a GitHubon rögzített 0.5.0-s motorral készített mentéseket is betölti. Ezek helyi, eredeti világadatokat tartalmazó tesztbemenetek. A minijátékok állapota továbbra is az eddigi jutalom- és mentési útvonalon halad. A 0.8 ruházata külön mentési mezőket használ.

## Horgászhelyek és táborparti horgászat

A mély víz melletti parti mező horgászhelyként három minőségű lehet: szegényes, átlagos vagy gazdag. A minőség a szomszédos mély vizű mező koordinátájából determinisztikusan adódik, ezért nem kerül a mentésbe. A szegényes hely főleg barna halat ad (60%), a gazdag hely a kék, sárga és gömbhalat (25/30/35%). Az átlagos hely az eddigi egyenlő esélyt tartja. Ha a játékos zászlója, sátra vagy kunyhója 8 mezőn belül van, a hely egy fokozatot javul, és „Táborparti" előtagot kap. A gazdag hely gombja csillagot kap, a minijáték állapotsora kiírja a hely nevét. Az arányok és a 8 mezős sugár új natív megvalósítás, nem igazoltan az eredeti szabálya. A tesztek: `SurvivalChecks`.
