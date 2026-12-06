# Az eredeti Java ME-játék és a Crusoe Native 0.8 összevetése

A natív állapot alapja a [0.8-as PR](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/33). Az eredetihez a SHA-256-tal ellenőrzött [világadatcsomagot](../scripts/restore_world.py) és a [korábbi forrásvizsgálatok](gameplay-requirements.json) eredményeit használtuk. Az eredeti JAR nem érhető el ebben a környezetben, így új eredeti végigjátszás nem történt.

## Fűrész és a többi felszedhető szerszám

A **fűrész** (78) egyetlen eredeti térképi tárgy. A 45 recept egyikének sem kimenete. A natív szigeten a **Térkép → Fűrész** jelölőhöz sétálva, az akciógombbal felvehető. Az eredeti térképi kés, kalapács, gyalú, horgony, iránytű és bozótvágó szintén egyedi lelőhelyű tárgy, recept nélkül.

A 0.8-as motor bejárja az üres tarisznyás kezdőpartról a kés, a fűrész, a gyalú, a kalapács és a törött tutaj lelőhelyét. A tutaj javításához a fűrész és a kalapács szükséges, mindkettő megmarad. A deszkához a gyalú és a sátor kell. A receptpanel a hiányzó eszközt jelzi, a lelőhelyet az adott mezőből nem lehet megnyitni. [Motorpróba](../tests/EngineChecks.java)

## A 0.8-as eltérések és a nyitott kérdések

| Terület | Ellenőrzött natív állapot és hátralévő összevetés |
| --- | --- |
| Receptek és hozzáférés | Mind a 45 receptet külön, előkészített készlettel és helyszínnel ellenőrzi a motorpróba. A teljes szigeti beszerzési lánc ettől még nincs igazolva. Friss játékállásból a horgonyhoz, iránytűhöz, bozótvágóhoz és kalózhajóroncshoz a normál gyalogos útkeresés nem talál utat. A vízi és akadálynyitás utáni útvonalakat külön kell ellenőrizni. [#5](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| Kaland vége | A kalózhajó receptje betöltődik, és előkészített próbában megépíthető a roncsnál. A kész hajó használata jelenleg egy üzenetet ad. Az eredeti indulás, győzelem és az ezekhez vezető feltételek feltárása nyitott. [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| Tábor, ruházat, felszerelés | A sátor és a kunyhó közelében lehet pihenni, a helyfüggő receptek ellenőrzöttek. A ruhák felvétele és védelme, a tábori be- és kipakolás, valamint több építmény használata hiányzik. A szikla, óriásrönk és speciális eszközök eredeti műveleteit tételesen ellenőrizni kell. [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| Árapály és időjárás | Működik a saját Uszadék-öböl árapálya. A fő szigeten a terep bejárhatósága nem változik napszakkal. Az eredeti átkelők, időzítés és időjárási hatások igazolása hátravan. A természeti készletek 04:00-s újratermelődése működik, saját mentésvédő kivételekkel. [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) · [Erőforrások](RESPAWN_N12.md) |
| Túlélés | Fogyasztás, mérgezés, kritikus jelzés, halál és élő mentés visszatöltése működik. Az eredeti morál, betegség, részletes fogyás és alvásképlet a natív 0.8-ban nincs teljesen átültetve. [Korábbi forrásvizsgálat](SURVIVAL.md) |
| Állatok és minijátékok | A vadászat, horgászat, hálózás és kókuszdobálás játszható. Hiányzik a szigetbeli állatmozgás, üldözés, többállatos vadászat és a ruházati védelem. A horgászat horogmozgása és a kókuszdobálás kőkopása is eltér a korábban ellenőrzött eredeti szabályoktól. [Korábbi forrásvizsgálat](MINIGAMES.md) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) |

## Folytatás

1. A receptnél és a naplóban jelezni, ha egy hiányzó szerszám a pályáról szerezhető meg. Az ismert lelőhelyhez megnyitható a meglévő térképjelölő. A fűrészhez, kalapácshoz és gyalúhoz nem kell új recept.
2. Az eredeti példányon végigkövetni a horgony, az iránytű, az akadályok és a kalózhajóroncs útját. Minden lépéshez helyszínt, előfeltételt és játékbeli hatást kell rögzíteni. A natív hozzáférést üres tarisznyás indulásból is ellenőrizni kell.
3. Az eredeti példányban ellenőrizni a ruházat és a tárolás működését, majd az árapály, túlélés és állatmozgás szabályait a kapcsolódó issue-k alapján.

Az új ellenőrzésben a világadat visszaállítása és az egyedi lelőhelyek vizsgálata sikerült. Lefutott 525 motor-, 61 erőforrás- és 22 túlélési ellenőrzés. A gyalogos útkeresés friss natív világon futott. Fizikai telefonos próba és új Java ME-végigjátszás hátravan.
