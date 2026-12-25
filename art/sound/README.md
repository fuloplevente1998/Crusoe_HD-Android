# A játék hangjai

Minden hang innen készül. A kész fájlok helye: `native/app/src/main/assets/sound`.

```
python3 art/sound/build.py                     # minden
python3 art/sound/build.py chop loop_rain      # csak a megnevezettek
python3 art/sound/build.py pack                # csak a rövid hangok közös fájlja
```

Szükséges: Python 3, numpy, ffmpeg (libvorbis). A felvételek egyszer töltődnek le a `clips/` mappába, a köztes hangok az `out/` mappába kerülnek; egyik sem része a gitnek.

| Fájl | Tartalom |
|---|---|
| `sources.json` | 74 felvétel: Freesound-azonosító, cím, szerző |
| `recipes.py` | melyik hang melyik felvétel melyik részéből készül (`SOUNDS`, `LOOPS`) |
| `music.py` | négy zeneszám és öt dallamjelzés, saját szerzemény, számítással megszólaltatott hangszerekkel |
| `dsp.py` | vágás, szűrés, zajcsökkentés, hangosság, keverés, mentés |

## Források és jogok

- **Felvételek:** kizárólag olyan Freesound-hangok, amelyeknél a szerző a CC0 1.0 (közkincs) feltételt választotta. A letöltés az FSD50K gyűjteményből történik (Fonseca és társai, doi:10.5281/zenodo.4060432). A szerzők neve a `sources.json` fájlban van; köszönet nekik.
- **Zene és jelzések:** ehhez a játékhoz írt saját anyag.
- Új felvételnél az egyes hang saját feltételét kell megnézni, nem a gyűjteményét. Beszéd ne maradjon a háttérben.

## A kész fájlok

- `effects.ogg` + `effects.txt`: az összes rövid hang egyetlen fájlban, a helyük mintában megadva. Az elején egy kattanás jelzi a dekóder pontos kezdetét. 32 kHz, mono.
- `loop_*.ogg`: tíz háttérhang, sztereó, varrat nélkül ismételhető.
- `music_*.ogg`: négy zeneszám.

## Új hang

1. Felvétel a `sources.json` fájlba, recept a `recipes.py` fájlba.
2. `build.py <név>`, majd hívás a [SoundScene.java](../../native/app/src/main/java/hu/crusoe/standalone/SoundScene.java) megfelelő helyén.
3. `bash native/scripts/test_engine.sh`: a `SoundChecks` jelzi a hiányzó és a soha meg nem szólaló hangot.
