import csv,hashlib,io,json,shutil,sys,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
sys.stdout.reconfigure(encoding='utf-8',errors='replace')
properties=dict(line.split('=',1) for line in (ROOT/'gradle.properties').read_text().splitlines() if '=' in line and not line.startswith('#'))
version=properties['version']
DIST=ROOT/'dist'/version
DIST.mkdir(parents=True,exist_ok=True)
jar=ROOT/'build/libs'/f'jason-voices-{version}.jar'
audio=json.loads((ROOT/'build/audio-import/progress.json').read_text(encoding='utf-8'))
assert audio['status']=='complete' and audio['done']==49162
catalog=json.loads((ROOT/'generated/voice-assets/assets/jasonvoices/catalog.json').read_text(encoding='utf-8'))
with zipfile.ZipFile(jar) as z:
    names=set(z.namelist())
    assert len([n for n in names if n.startswith('assets/jasonvoices/sounds/') and n.endswith('.ogg')])==49162
    for path in ['client/JasonVoicesClient','VoiceDirector','mixin/MerchantMixin','client/mixin/SoundManagerMixin',
                 'client/VoiceSettingsScreen','client/ModMenuIntegration','client/ClientPreferences','ClientEnabledPayload']:
        assert 'hu/yello/jasonvoices/'+path+'.class' in names
    assert json.loads(z.read('fabric.mod.json'))['depends']['minecraft']=='26.3'
    assert json.loads(z.read('fabric.mod.json'))['depends']['fabric-api']=='*'
    assert json.loads(z.read('fabric.mod.json'))['version']==version
    assert not any(name.startswith('META-INF/jars/') and 'fabric-' in name and name.endswith('.jar') for name in names)
    metadata=json.loads(z.read('fabric.mod.json'))
    assert metadata['license']=='MIT-0' and metadata['authors']==['Sir Mephisto Pheles']
    assert z.read('LICENSE_jason-voices')==(ROOT/'LICENSE').read_bytes()
    production_hash=hashlib.sha256(z.read('hu/yello/jasonvoices/JasonVoices.class')).hexdigest()
    assert json.loads(z.read('assets/jasonvoices/catalog.json'))['hash']==catalog['hash']
    assert z.testzip() is None
with zipfile.ZipFile(ROOT/'build/libs'/f'jason-voices-{version}-sources.jar') as sources:
    assert sources.read('LICENSE')==(ROOT/'LICENSE').read_bytes()
pom=ET.parse(ROOT/'build/publications/mavenJava/pom-default.xml').getroot()
ns={'m':'http://maven.apache.org/POM/4.0.0'}
assert pom.findtext('m:licenses/m:license/m:name',namespaces=ns)=='MIT-0'
assert pom.findtext('m:developers/m:developer/m:name',namespaces=ns)=='Sir Mephisto Pheles'
tests=[]
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
    suite=ET.parse(path).getroot()
    assert int(suite.attrib.get('failures',0))==0 and int(suite.attrib.get('errors',0))==0
    tests.append({'suite':suite.attrib['name'],'tests':int(suite.attrib['tests'])})
assert sum(t['tests'] for t in tests)>=8
smoke=json.loads((ROOT/'build/run/clientGameTest/jasonvoices-smoke-report.json').read_text(encoding='utf-8'))
assert smoke['status']=='passed' and smoke['mannequin_idle_hurt_death'] and smoke['player_hurt'] and smoke['player_death']
compatibility=json.loads((ROOT/'build/fabric-api-compat/runtime-report.json').read_text(encoding='utf-8'))
abi=json.loads((ROOT/'build/fabric-api-compat/abi-report.json').read_text(encoding='utf-8'))
assert compatibility['status']=='passed' and compatibility['same_production_bytecode']
assert all(run['game_test']['production_main_sha256']==production_hash for run in compatibility['runs'])
assert all(run['game_test']['live_toggle_key_screen_stop_restore_and_persistence'] for run in compatibility['runs'])
assert any(run.get('modmenu') and run['game_test']['optional_modmenu_factory'] for run in compatibility['runs'])
assert abi['all_compatible']
assert all(run['game_test']['rapid_hurt_interrupts_active_sound_and_advances_shuffle'] for run in compatibility['runs'])
assert '0.168.0+26.3' in [run['runtime_api'] for run in compatibility['runs']]
report={'status':'passed','license':'MIT-0','author':'Sir Mephisto Pheles','mod_version':version,'minecraft':'26.3','java':25,'fabric_loader_minimum':'0.20.1',
        'fabric_api_requirement':'* (must itself support Minecraft 26.3)','fabric_api_bundled':False,
        'fabric_api_compatibility':compatibility,'fabric_api_binary_surface':abi,
        'audio_import':audio,'unit_tests':tests,'game_test':smoke,
        'packaged_ogg_count':49162,'jar_crc_check':'passed','catalog_hash':catalog['hash'],
        'pools':{name:len(ids) for name,ids in catalog['pools'].items()}}
index=io.StringIO(newline='')
writer=csv.writer(index)
writer.writerow(['id','masodperc','szoveg','szoveges_kategoria','alap_keszletek'])
membership={clip['id']:[] for clip in catalog['clips']}
for pool,ids in catalog['pools'].items():
    for clip in ids:membership[clip].append(pool)
for clip in catalog['clips']:writer.writerow([clip['id'],clip['seconds'],clip['text'],clip['category'],'|'.join(membership[clip['id']])])
defaults={'enabled':True,'muteVanillaVoices':True,'activityChance':.10,'hearingRange':32,
 'mobVolume':.85,'playerVolume':.9,'maxNearbySpeakers':3,
 'tradeCooldownTicks':50,'activityCooldownTicks':160,'mobIdleMinTicks':600,'mobIdleMaxTicks':1800,
 'playerIdleMinTicks':900,'playerIdleMaxTicks':2400,'entityPools':{},'customPools':{}}
readme=(ROOT/'README.md').read_bytes()
index_bytes=index.getvalue().encode('utf-8-sig')
shutil.copy2(jar,DIST/jar.name)
(DIST/'README.md').write_bytes(readme)
(DIST/'LICENSE').write_bytes((ROOT/'LICENSE').read_bytes())
(DIST/'hangjegyzek.csv').write_bytes(index_bytes)
(DIST/'TEST-REPORT.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
checksums={jar.name:hashlib.sha256(jar.read_bytes()).hexdigest()}
(DIST/'SHA256SUMS.txt').write_text(''.join(f'{digest}  {name}\n' for name,digest in checksums.items()),encoding='ascii')
package=DIST/f'Jason-Voices-{version}.zip'
with zipfile.ZipFile(package,'w',allowZip64=True) as z:
    z.write(jar,'mods/'+jar.name,compress_type=zipfile.ZIP_STORED)
    z.write(ROOT/'LICENSE','LICENSE',compress_type=zipfile.ZIP_DEFLATED)
    z.writestr('README.md',readme,compress_type=zipfile.ZIP_DEFLATED)
    z.writestr('hangjegyzek.csv',index_bytes,compress_type=zipfile.ZIP_DEFLATED)
    z.writestr('config-example/jasonvoices.json',json.dumps(defaults,indent=2),compress_type=zipfile.ZIP_DEFLATED)
    z.writestr('config-example/jasonvoices-client.json',json.dumps({'enabled':True},indent=2),compress_type=zipfile.ZIP_DEFLATED)
    for file in ['TEST-REPORT.json','SHA256SUMS.txt']:z.write(DIST/file,file,compress_type=zipfile.ZIP_DEFLATED)
with zipfile.ZipFile(package) as z:
    assert z.testzip() is None
    assert [name for name in z.namelist() if name.endswith('.jar')]==['mods/'+jar.name]
print(json.dumps({'package':str(package),'bytes':package.stat().st_size,'jar':str(DIST/jar.name),
                  'unit_tests':sum(t['tests'] for t in tests),'pool_counts':report['pools'],'game_test':'passed'},indent=2))
