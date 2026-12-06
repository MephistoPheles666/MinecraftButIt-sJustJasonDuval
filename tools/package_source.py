"""Create a GitHub-ready source tree and ZIP without local history, audio or caches."""
import hashlib
import json
from pathlib import Path
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[1]
PROPERTIES = dict(line.split('=', 1) for line in (ROOT / 'gradle.properties').read_text().splitlines()
                  if '=' in line and not line.startswith('#'))
VERSION = PROPERTIES['version']
DESTINATION = ROOT / 'dist' / f'github-source-{VERSION}'
TREE = DESTINATION / 'jason-voices'
FILES = ['.gitignore', '.gitattributes', 'LICENSE', 'README.md', 'CHANGELOG.md',
         'build.gradle', 'build.ps1', 'gradle.properties', 'settings.gradle',
         'gradlew', 'gradlew.bat', 'voice-assets.lock.json']
DIRECTORIES = ['src', 'gradle', '.github', 'tools', 'docs', 'publishing']


def included():
    paths = [ROOT / file for file in FILES]
    for directory in DIRECTORIES:
        paths.extend(path for path in (ROOT / directory).rglob('*')
                     if path.is_file() and '__pycache__' not in path.parts
                     and path.suffix not in {'.pyc', '.pyo'})
    return sorted(paths, key=lambda path: path.relative_to(ROOT).as_posix())


def main():
    paths = included()
    expected = {path.relative_to(ROOT).as_posix() for path in paths}
    # Refuse stale/unexpected files instead of deleting a user-modified directory.
    if TREE.exists():
        actual = {path.relative_to(TREE).as_posix() for path in TREE.rglob('*') if path.is_file()}
        unexpected = actual - expected - {'SOURCE-MANIFEST.sha256'}
        if unexpected:
            raise RuntimeError(f'Unexpected files in staging tree; choose a fresh destination: {sorted(unexpected)[:5]}')
    manifest = []
    for source in paths:
        relative = source.relative_to(ROOT)
        target = TREE / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, target)
        digest = hashlib.sha256(target.read_bytes()).hexdigest()
        manifest.append(f'{digest}  {relative.as_posix()}')
    (TREE / 'SOURCE-MANIFEST.sha256').write_text('\n'.join(manifest) + '\n', encoding='utf-8')
    archive_path = DESTINATION / f'Jason-Voices-{VERSION}-GitHub-Source.zip'
    with zipfile.ZipFile(archive_path, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for path in sorted(TREE.rglob('*')):
            if not path.is_file():
                continue
            name = 'jason-voices/' + path.relative_to(TREE).as_posix()
            info = zipfile.ZipInfo.from_file(path, name)
            info.create_system = 3
            info.external_attr = (0o100755 if path.name == 'gradlew' else 0o100644) << 16
            archive.writestr(info, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    with zipfile.ZipFile(archive_path) as archive:
        assert archive.testzip() is None
        assert len(archive.namelist()) == len(paths) + 1
        assert not any('/.git/' in name or name.endswith(('.m4a', '.ogg', '.class')) for name in archive.namelist())
    checksum = hashlib.sha256(archive_path.read_bytes()).hexdigest()
    (DESTINATION / 'SHA256SUMS.txt').write_text(f'{checksum}  {archive_path.name}\n', encoding='ascii')
    print(json.dumps({'source_folder': str(TREE), 'source_zip': str(archive_path),
                      'source_files': len(paths), 'bytes': archive_path.stat().st_size,
                      'sha256': checksum}, indent=2))


if __name__ == '__main__':
    main()
