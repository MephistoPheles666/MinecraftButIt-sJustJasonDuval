"""Restore the matching voice assets from a released JAR using only Python's standard library."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import shutil
import tempfile
import time
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def sha256(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def prepare(jar, output, lock):
    if sha256(jar) != lock['release_jar_sha256']:
        raise ValueError('JAR checksum mismatch. Use the original release matching voice-assets.lock.json.')
    prefix = 'assets/jasonvoices/'
    metadata = {'catalog.json', 'sounds.json', 'lang/en_us.json', 'lang/hu_hu.json'}
    with zipfile.ZipFile(jar) as archive:
        mod = json.loads(archive.read('fabric.mod.json'))
        if mod['id'] != 'jasonvoices' or mod['version'] != lock['mod_version']:
            raise ValueError('Wrong mod or release version.')
        entries = [info for info in archive.infolist() if info.filename.startswith(prefix) and not info.is_dir()]
        names = [info.filename for info in entries]
        if len(names) != len(set(names)):
            raise ValueError('Duplicate asset paths in JAR.')
        catalog_bytes = archive.read(prefix + 'catalog.json')
        if hashlib.sha256(catalog_bytes).hexdigest() != lock['catalog_sha256']:
            raise ValueError('Catalog checksum mismatch.')
        catalog = json.loads(catalog_bytes)
        expected = {prefix + item for item in metadata}
        for clip in catalog['clips']:
            if not re.fullmatch(r'part[12]_[0-9]{6}', clip['id']):
                raise ValueError('Invalid clip identifier.')
            part, number = clip['id'].split('_')
            expected.add(f'{prefix}sounds/voice/{part}/{number}.ogg')
        if len(catalog['clips']) != lock['clip_count'] or set(names) != expected:
            raise ValueError('Incomplete or unexpected asset collection.')
        if sum(info.file_size for info in entries) > 1024**3 or any(info.file_size > 32*1024**2 for info in entries):
            raise ValueError('Unexpected asset size.')
        output = output.resolve()
        start = time.perf_counter()
        audio_bytes = 0
        for info in entries:
            path = PurePosixPath(info.filename)
            if path.is_absolute() or '..' in path.parts or any(':' in part or '\\' in part for part in path.parts):
                raise ValueError('Unsafe asset path.')
            target = output.joinpath(*path.parts).resolve()
            if not target.is_relative_to(output):
                raise ValueError('Asset escapes destination.')
            target.parent.mkdir(parents=True, exist_ok=True)
            # Never extract classes or execute anything from the supplied JAR.
            with archive.open(info) as source, target.open('wb') as destination:
                shutil.copyfileobj(source, destination)
            if info.filename.endswith('.ogg'):
                audio_bytes += info.file_size
        progress = ROOT / 'build/audio-import/progress.json'
        progress.parent.mkdir(parents=True, exist_ok=True)
        progress.write_text(json.dumps({
            'status': 'complete', 'done': lock['clip_count'], 'total': lock['clip_count'],
            'bytes': audio_bytes, 'elapsed_seconds': round(time.perf_counter()-start, 2),
            'method': 'restored from checksum-verified release JAR',
            'release_jar_sha256': lock['release_jar_sha256'],
        }, indent=2), encoding='utf-8')
    print(f"Ready: {lock['clip_count']} voice clips and their metadata in {output}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument('--jar', type=Path, help='Local original Jason Voices release JAR')
    source.add_argument('--url', help='HTTPS URL of the original release JAR; checksum is enforced')
    parser.add_argument('--output', type=Path, default=ROOT / 'generated/voice-assets')
    args = parser.parse_args()
    lock = json.loads((ROOT / 'voice-assets.lock.json').read_text(encoding='utf-8'))
    if args.url:
        if not args.url.startswith('https://'):
            parser.error('--url must use HTTPS')
        with tempfile.TemporaryDirectory(prefix='jason-voices-download-') as directory:
            jar = Path(directory) / 'release.jar'
            with urllib.request.urlopen(args.url, timeout=60) as response, jar.open('wb') as destination:
                if not response.url.startswith('https://'):
                    raise ValueError('Refusing a non-HTTPS redirect.')
                total = 0
                while chunk := response.read(1024**2):
                    total += len(chunk)
                    if total > 1024**3:
                        raise ValueError('Download exceeds expected release size.')
                    destination.write(chunk)
            prepare(jar, args.output, lock)
    else:
        prepare(args.jar.resolve(), args.output, lock)


if __name__ == '__main__':
    main()
