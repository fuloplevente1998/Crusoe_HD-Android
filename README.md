# Robinson Crusoe: New Adventure

*[English version below](#robinson-crusoe-new-adventure-english)*

Hajótörést szenvedtél egy lakatlan szigeten. Gyűjts, építs, vadássz, készíts eszközöket, javítsd meg a tutajt, építs hajót – és találd meg a hazavezető utat. Ez a klasszikus mobilos túlélőjáték modern, saját motoros Android-változata, magyar felülettel.

| 2D nézet – tábor a déli parton | 3D nézet | Horgász-minijáték |
|---|---|---|
| <img src="native/docs/readme/2d-camp.jpg" width="260" alt="2D nézet: tábor sátorral és tűzzel, új HUD minitérképpel"> | <img src="native/docs/readme/3d-view.jpg" width="260" alt="Forgatható 3D nézet: vitorlás tutaj délutáni fényben"> | <img src="native/docs/readme/minigame-fishing.jpg" width="260" alt="Horgászat a sziget partján, 3D nézetben"> |

## A játékról

- **Natív Android-játék** saját Java/Canvas motorral, emulátor és Java ME futtató nélkül. Android 8.0 (API 26) vagy újabb szükséges.
- **Két nézet, egy világ:** klasszikus 2D felülnézet és forgatható 3D nézet automatikus kamerával – ugyanaz a térkép, ugyanazok a tárgyak és állatok.
- **120 tárgy és 45 recept:** eszközök, ruházat, műhelyek, tábor, ételek és gyógyszerek készítése nyersanyagokból.
- **Túlélés:** élet, élelem, víz és erő; evés, ivás, pihenés, sérülés és halálállapot, utolsó élő mentésből való visszatéréssel.
- **Minijátékok:** kókuszdobálás, horgászat és hálózás a sziget valódi pálmáján és vizén, egyetlen gombbal, 2D-ben és 3D-ben is.
- **Kis harc:** íjjal vadászhatsz, a rád támadó állatot egy szerszám ütésével is elűzheted.
- **Történet:** naplóvezetés útpontokkal a kezdőparttól a tutajjavításon és hajóépítésen át a klasszikus befejezésig, majd opcionális folytatás a **Csendes-zátonyon** jelzőtűzzel és a „Világító ösvény” melléktörténettel.
- **Élő sziget:** árapály az Uszadék-öbölben, naponta megújuló erőforrások, mozgó állatok, napi opcionális feladatok.
- **Mentések:** helyi mentéspárok ellenőrzőponttal és helyreállítással, kézi mentésfájlok, Google Drive-szinkron a rendszer fájlválasztóján keresztül. A régi mentések betölthetők maradnak.
- **Magyar felület:** teljes magyarítás, helyzetfüggő visszajelzések és naplószövegek.

## Letöltés és telepítés

Az aláírt APK a [GitHub Releases](https://github.com/fuloplevente1998/Crusoe_HD-Android/releases) oldalon érhető el. Töltsd le a legújabb kiadást, és telepítsd Androidon (a rendszer kérheti az ismeretlen forrásból való telepítés engedélyezését). A frissítések ugyanazzal az aláírással készülnek, így a meglévő telepítés és mentések megmaradnak.

A fejlesztői ágon az **1.1** készül, a nyilvános verzió az **1.03**. A játék végigjátszható; egyes részletek (telefonos teljesítmény, további grafika) még finomítás alatt állnak. Részletek: [kiadási jegyzetek](native/docs/releases/1.1.md) · [roadmap](native/planning/ROADMAP.md).

## Fejlesztőknek

A játék forrása a [`native/`](native/) mappában van (Java, Gradle). Motorellenőrzés Android SDK nélkül is fut:

```bash
cd native
bash scripts/test_engine.sh        # motor-, erőforrás- és túlélési próbák
./gradlew testDebugUnitTest        # Android felületi tesztek (JDK 21, SDK 36)
```

Az aláírt build és a tesztek GitHub Actionsben futnak ([workflow-k](.github/workflows/)). További dokumentáció:

- [Natív forrás és fordítás](native/README.md)
- [Irányítás képekkel](native/docs/CONTROLS.md)
- [Frissítő APK és aláírás](native/docs/ANDROID_UPDATES.md)
- [Kódtérkép](native/docs/CODEMAP.md) · [Munkarend](native/docs/AGENT_WORKFLOW.md)
- [Aktuális kézátadás](HANDOFF.md)

## Közreműködés

Hibajelentés és ötlet: [GitHub Issues](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues) – az összesítő feladat a [#4](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/4). Változást külön ágon, PR-ban kérünk, a mentések és receptek kompatibilitásának megőrzésével. Az eredeti kereskedelmi játék fájljai (JAR/JAD, nyers erőforrások) és az aláírókulcsok nem kerülnek a repóba.

## Licenc

Ez a projekt a [GNU General Public License v3.0](LICENSE) (GPL-3.0) feltételei szerint használható. Szerző: Fülöp Levente. Az eredeti játék jogai a jogtulajdonosukat illetik; ez a projekt saját megvalósítás, nem tartalmazza az eredeti programot.

---

# Robinson Crusoe: New Adventure (English)

*[Magyar változat fent](#robinson-crusoe-new-adventure)*

Shipwrecked on a deserted island, you gather, build, hunt and craft your way from a broken raft to a seaworthy ship – and find your way home. A modern, native Android take on the classic mobile survival game, with a Hungarian interface.

| 2D view – camp on the south shore | 3D view | Fishing minigame |
|---|---|---|
| <img src="native/docs/readme/2d-camp.jpg" width="260" alt="2D view: camp with tent and fire, current HUD with minimap"> | <img src="native/docs/readme/3d-view.jpg" width="260" alt="Rotatable 3D view: sailing raft in the afternoon light"> | <img src="native/docs/readme/minigame-fishing.jpg" width="260" alt="Fishing on the shore of the island in the 3D view"> |

## About the game

- **Native Android game** with its own Java/Canvas engine – no emulator, no Java ME runtime. Requires Android 8.0 (API 26) or newer.
- **Two views, one world:** classic 2D top-down and a rotatable 3D view with an automatic camera, sharing the same map, items and animals.
- **120 items and 45 recipes:** tools, clothing, workshops, camp structures, food and medicine crafted from raw materials.
- **Survival:** health, food, water and stamina; eating, drinking, resting, injuries and a death state with restore from the last living save.
- **Minigames:** coconuts, fishing and netting on the real palms and waters of the island, worked with a single button, in 2D and 3D.
- **Small fights:** hunt with the bow, and drive an attacking animal away with a blow of a tool.
- **Story:** a journal with waypoints from the starting shore through raft repair and shipbuilding to the classic ending, plus an optional continuation on the **Quiet Reef** with a signal fire and the “Lighted Path” side story.
- **Living island:** tides in the Driftwood Cove, daily-renewing resources, roaming animals and optional daily tasks.
- **Saves:** local save pairs with checkpoints and recovery, manual save files, and Google Drive sync via the system file picker. Older saves remain loadable.
- **Hungarian interface:** full Hungarian localisation with contextual feedback and journal texts.

## Download and install

The signed APK is available from [GitHub Releases](https://github.com/fuloplevente1998/Crusoe_HD-Android/releases). Download the latest release and install it on Android (you may need to allow installs from unknown sources). Updates use the same signing key, so your installation and saves carry over.

The development branch contains **1.1**. The public version is **1.03**. The game is playable end to end; some details (phone performance, further artwork) are still being refined. See the [release notes](native/docs/releases/1.1.md) and the [roadmap](native/planning/ROADMAP.md).

## For developers

The game source lives in [`native/`](native/) (Java, Gradle). Engine checks run without the Android SDK:

```bash
cd native
bash scripts/test_engine.sh        # engine, resource and survival checks
./gradlew testDebugUnitTest        # Android UI tests (JDK 21, SDK 36)
```

Signed builds and tests run in GitHub Actions ([workflows](.github/workflows/)). More documentation:

- [Native source and building](native/README.md)
- [Controls with pictures](native/docs/CONTROLS.md)
- [Update APK and signing](native/docs/ANDROID_UPDATES.md)
- [Code map](native/docs/CODEMAP.md) · [Workflow](native/docs/AGENT_WORKFLOW.md)
- [Current handoff](HANDOFF.md)

## Contributing

Bug reports and ideas: [GitHub Issues](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues) – the umbrella task is [#4](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/4). Please send changes on a feature branch as a PR, preserving save and recipe compatibility. The original commercial game's files (JAR/JAD, raw resources) and signing keys stay out of this repository.

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE) (GPL-3.0). Author: Levente Fülöp. Rights to the original game belong to its rights holders; this project is an original implementation and does not contain the original program.
