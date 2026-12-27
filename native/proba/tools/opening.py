"""Whether the game ever shows a black picture while its 3D view opens: opening.py <dir with *.raw from screencap>.
Writes a small sheet of them (opening.ppm) and fails when one is dark. Only what comes with Python."""
import pathlib, struct, sys

folder = pathlib.Path(sys.argv[1])
small, dark = [], []
for shot in sorted(folder.glob("*.raw")):
    data = shot.read_bytes()
    if len(data) < 16:
        continue
    wide, high = struct.unpack("<II", data[:8])
    head = len(data) - wide * high * 4
    step = 6
    rows = []
    for y in range(0, high - step, step):
        at = head + y * wide * 4
        row = bytearray()
        for x in range(0, wide - step, step):
            row += data[at + 4 * x:at + 4 * x + 3]
        rows.append(bytes(row))
    # The middle of the picture, without the panels of the HUD.
    middle = b"".join(r[len(r) // 5:3 * len(r) // 4] for r in rows[len(rows) // 3:4 * len(rows) // 5])
    light = sum(middle) / max(1, len(middle))
    print(f"{shot.name}: {light:.0f}")
    if light < 14:
        dark.append(shot.name)
    small.append(rows)
    shot.unlink()
if small:
    high = min(len(r) for r in small)
    lines = [b"".join(r[y] for r in small) for y in range(high)]
    (folder / "opening.ppm").write_bytes(b"P6 %d %d 255\n" % (len(lines[0]) // 3, high) + b"".join(lines))
print("dark:", ", ".join(dark) or "none")
sys.exit(1 if dark else 0)
