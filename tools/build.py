"""Package the extension without developer files, and write its checksum."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(__file__).resolve().parents[1]
source = root / 'browser'
manifest = json.loads((source / 'manifest.json').read_text(encoding='utf-8'))
assert manifest['manifest_version'] == 3
files = ['manifest.json', 'hide.js', 'hide.css', 'README.txt', 'background.js', 'popup.html', 'popup.css', 'popup.js'] + sorted(set(manifest['icons'].values()))
for size, icon in manifest['icons'].items():
    import struct
    data = (source / icon).read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n'
    assert struct.unpack('>II', data[16:24]) == (int(size), int(size)), icon
for item in files:
    assert (source / item).is_file(), item
out = root / 'dist'
out.mkdir(exist_ok=True)
archive = out / f"OzonClean-{manifest['version']}-chrome.zip"
with ZipFile(archive, 'w', compression=ZIP_DEFLATED) as z:
    for item in files:
        z.write(source / item, item)
    z.write(root / 'LICENSE', 'LICENSE')
checksum = hashlib.sha256(archive.read_bytes()).hexdigest()
archive.with_suffix('.zip.sha256').write_text(f'{checksum}  {archive.name}\n', encoding='utf-8')
print(archive.name)
print(checksum)
