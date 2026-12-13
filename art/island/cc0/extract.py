"""Reproduce the geometry-only subset of the CC0 archive. No network access."""

from hashlib import sha256
from pathlib import Path
import sys
import zipfile

archive = Path(sys.argv[1])
expected = '8c49adf65f6307f09b2bb41bb776224f597430a374486d99d810855e8e85dbfe'
if sha256(archive.read_bytes()).hexdigest() != expected:
    raise ValueError('Expected the original September 2020 Survival Pack archive')

with zipfile.ZipFile(archive) as source:
    for name in ('Tent', 'Raft_Paddle', 'Axe'):
        vertices, faces, group = {}, [], None
        lines = source.read(f'Survival Pack - Sept 2020/OBJ/{name}.obj').decode().splitlines()
        for line in lines:
            fields = line.split()
            if not fields:
                continue
            if fields[0] == 'v':
                vertices[len(vertices) + 1] = ' '.join(fields)
            if fields[0] == 'usemtl':
                group = fields[1]
            if fields[0] == 'f':
                face = [int(token.split('/')[0]) for token in fields[1:]]
                # Keep only the four corner stakes of the modern tent.
                if name == 'Tent' and (group != 'DarkWood' or max(face) > 76):
                    continue
                faces.append((group, face))
        used = sorted({i for _, face in faces for i in face})
        indices = {index: i for i, index in enumerate(used, 1)}
        output = [vertices[i] for i in used]
        previous = None
        for group, face in faces:
            if group != previous:
                output.append('g ' + group)
                previous = group
            output.append('f ' + ' '.join(str(indices[i]) for i in face))
        Path(__file__).with_name(name + '.obj').write_text('\n'.join(output) + '\n')
