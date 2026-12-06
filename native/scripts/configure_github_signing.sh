#!/usr/bin/env bash
# Run with the repository owner's gh account, with Actions secrets write access.
# Never prints the key, its base64 representation, or an authentication token.
set -euo pipefail
cd "$(dirname "$0")/.."
export CRUSOE_SIGNING_STORE_FILE="${CRUSOE_SIGNING_STORE_FILE:-private/signing/native-fresh.p12}"
: "${CRUSOE_SIGNING_STORE_PASSWORD:?Set the Fresh keystore password}"
./gradlew --no-daemon --console=plain verifyUpdateSigningIdentity
python3 - <<'PY'
import base64
import os
from pathlib import Path
import subprocess
key = Path(os.environ['CRUSOE_SIGNING_STORE_FILE']).read_bytes()
secrets = {
    'CRUSOE_FRESH_SIGNING_KEYSTORE_B64': base64.b64encode(key),
    'CRUSOE_FRESH_SIGNING_STORE_PASSWORD': os.environ['CRUSOE_SIGNING_STORE_PASSWORD'].encode(),
}
for name, value in secrets.items():
    subprocess.run(['gh', 'secret', 'set', name, '--repo', 'fuloplevente1998/Crusoe_HD-Android'],
                   input=value, check=True)
print('Repository Actions signing secrets configured.')
PY
