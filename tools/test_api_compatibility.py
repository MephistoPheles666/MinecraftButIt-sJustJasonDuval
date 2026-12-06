"""Run the same oldest-API-compiled mod against three real API runtimes."""
import hashlib,io,json,os,re,subprocess,sys,urllib.request,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
WORK=ROOT/'build/fabric-api-compat'
WORK.mkdir(parents=True,exist_ok=True)
sys.stdout.reconfigure(encoding='utf-8',errors='replace')
probe=subprocess.run(['java','-XshowSettings:properties','-version'],capture_output=True,text=True,encoding='utf-8',errors='replace',check=True)
java_home=re.search(r'^\s*java.home\s*=\s*(.+)$',probe.stderr,re.M).group(1).strip()
env=dict(os.environ,JAVA_HOME=java_home)
versions=[('0.161.0+26.3',False),('0.168.0+26.3',False),('0.169.0+26.3',False),('0.168.0+26.3',True)]
reports=[]
for version,modmenu in versions:
    assert re.fullmatch(r'\d+\.\d+\.\d+\+26\.3',version)
    pom_url=f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{version}/fabric-api-{version}.pom'
    with urllib.request.urlopen(pom_url,timeout=60) as response:pom=ET.fromstring(response.read())
    ns={'m':'http://maven.apache.org/POM/4.0.0'}
    dependencies=[f"{d.find('m:groupId',ns).text}:{d.find('m:artifactId',ns).text}:{d.find('m:version',ns).text}"
                  for d in pom.findall('m:dependencies/m:dependency',ns) if d.find('m:groupId',ns).text=='net.fabricmc.fabric-api']
    dependencies.append(f'net.fabricmc.fabric-api:fabric-api:{version}')
    (WORK/'runtime-dependencies.json').write_text(json.dumps({'version':version,'dependencies':dependencies}),encoding='utf-8')
    log_path=WORK/f'runtime-{version}{"-modmenu" if modmenu else ""}.log'
    optional=' -Pwith_modmenu=true' if modmenu else ''
    command=f'& .\\gradlew.bat build generatePomFileForMavenJavaPublication runClientGameTest "-Pfabric_api_runtime_version={version}" {optional} --console=plain; exit $LASTEXITCODE'
    print('Testing runtime',version,'Mod Menu:',modmenu,flush=True)
    with log_path.open('w',encoding='utf-8') as output:
        run=subprocess.run(['powershell.exe','-NoProfile','-Command',command],cwd=ROOT,env=env,stdout=output,stderr=subprocess.STDOUT)
    if run.returncode:
        print(log_path.read_text(encoding='utf-8',errors='replace')[-7000:],flush=True)
        raise SystemExit(run.returncode)
    smoke=json.loads((ROOT/'build/run/clientGameTest/jasonvoices-smoke-report.json').read_text(encoding='utf-8'))
    assert smoke['status']=='passed' and smoke['fabric_api_runtime']==version,smoke
    assert smoke['live_toggle_key_screen_stop_restore_and_persistence']
    assert smoke['modmenu_installed']==modmenu
    if modmenu: assert smoke['optional_modmenu_factory']
    official=WORK/'jars'/f'fabric-api-{version}.jar'
    with zipfile.ZipFile(official) as outer:
        for name in outer.namelist():
            if name.startswith('META-INF/jars/') and name.endswith('.jar'):
                with zipfile.ZipFile(io.BytesIO(outer.read(name))) as nested:
                    meta=json.loads(nested.read('fabric.mod.json'))
                    if meta.get('environment')=='server':continue
                    assert smoke['fabric_api_modules'].get(meta['id'])==meta['version'],(version,meta['id'],'mixed runtime modules')
    unit_count=0
    for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
        suite=ET.parse(path).getroot()
        assert int(suite.attrib.get('failures',0))==0 and int(suite.attrib.get('errors',0))==0
        unit_count+=int(suite.attrib['tests'])
    assert unit_count>=8
    reports.append({'runtime_api':version,'modmenu':modmenu,'unit_tests':unit_count,'game_test':smoke})
    (WORK/'runtime-report.json').write_text(json.dumps({'status':'running','compile_api':'0.161.0+26.3','runs':reports},indent=2),encoding='utf-8')
    print('PASS',version,flush=True)
assert len({r['game_test']['production_main_sha256'] for r in reports})==1,'Production bytecode changed between runtimes'
result={'status':'passed','compile_api':'0.161.0+26.3','same_production_bytecode':True,'runs':reports}
(WORK/'runtime-report.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
print('All API runtimes passed using identical production bytecode.',flush=True)
