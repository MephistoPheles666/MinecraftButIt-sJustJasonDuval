from pathlib import Path
from zipfile import ZipFile
root=Path(__file__).resolve().parents[1]
out=root/'build'/'api-sources'
out.mkdir(parents=True,exist_ok=True)
for jar in (root/'.gradle'/'loom-cache'/'minecraftMaven').rglob('*-sources.jar'):
    with ZipFile(jar) as z:
        z.extractall(out)
modules=['fabric-entity-events-v1','fabric-events-interaction-v0','fabric-lifecycle-events-v1','fabric-networking-api-v1','fabric-gametest-api-v1','fabric-client-gametest-api-v1']
import urllib.request
cache=Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api'
for module in modules:
    for binary in (cache/module).rglob('*.jar'):
        if binary.name.endswith('-sources.jar'): continue
        version=binary.parent.parent.name
        url=f'https://maven.fabricmc.net/net/fabricmc/fabric-api/{module}/{version}/{module}-{version}-sources.jar'
        target=root/'build'/f'{module}-sources.jar'
        urllib.request.urlretrieve(url,target)
        with ZipFile(target) as z:z.extractall(out)
        break
print(out)
