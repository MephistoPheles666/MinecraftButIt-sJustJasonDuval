"""Check production Fabric API call sites against every published 26.3 API jar.

This is a binary surface check, not a substitute for the recorded game tests.
Only files owned by this project are written; jars are inspected in memory.
"""
import argparse,concurrent.futures,io,json,re,struct,sys,urllib.request,zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
WORK=ROOT/'build/fabric-api-compat'
WORK.mkdir(parents=True,exist_ok=True)
PREFIX='net/fabricmc/fabric/api/'
sys.stdout.reconfigure(encoding='utf-8',errors='replace')

class ClassFile:
    def __init__(self,data):
        self.data=data; self.pos=0
        assert self.take(4)==b'\xca\xfe\xba\xbe'
        self.take(4)
        count=self.u2(); self.cp=[None]*count
        i=1
        while i<count:
            tag=self.u1()
            if tag==1: value=self.take(self.u2()).decode('utf-8',errors='replace'); self.cp[i]=(tag,value)
            elif tag in (3,4): self.take(4)
            elif tag in (5,6): self.take(8); i+=1
            elif tag in (7,8,16,19,20): self.cp[i]=(tag,self.u2())
            elif tag in (9,10,11,12,17,18): self.cp[i]=(tag,self.u2(),self.u2())
            elif tag==15:self.cp[i]=(tag,self.u1(),self.u2())
            else:raise ValueError(f'Unsupported constant pool tag {tag}')
            i+=1
        self.access=self.u2(); self.name=self.class_name(self.u2())
        parent=self.u2(); self.parent=self.class_name(parent) if parent else None
        self.interfaces=[self.class_name(self.u2()) for _ in range(self.u2())]
        self.fields=self.members(); self.methods=self.members()
    def take(self,count):
        value=self.data[self.pos:self.pos+count];self.pos+=count;return value
    def u1(self):return self.take(1)[0]
    def u2(self):return struct.unpack('>H',self.take(2))[0]
    def u4(self):return struct.unpack('>I',self.take(4))[0]
    def utf(self,index):return self.cp[index][1]
    def class_name(self,index):return self.utf(self.cp[index][1])
    def members(self):
        result={}
        for _ in range(self.u2()):
            flags=self.u2();name=self.utf(self.u2());descriptor=self.utf(self.u2())
            result[(name,descriptor)]=flags
            for _ in range(self.u2()):self.u2();self.take(self.u4())
        return result
    def references(self):
        members=set();classes=set()
        for entry in self.cp:
            if entry is None:continue
            if entry[0] in (9,10,11):
                owner=self.class_name(entry[1]);nt=self.cp[entry[2]]
                if owner.startswith(PREFIX):members.add((entry[0]==9,owner,self.utf(nt[1]),self.utf(nt[2])))
            if entry[0]==7:
                name=self.utf(entry[1])
                if name.startswith(PREFIX):classes.add(name)
            if entry[0]==1:
                classes.update(re.findall(r'L(net/fabricmc/fabric/api/[^;<>]+);',entry[1]))
        return members,classes

versions=json.loads((ROOT/'tools/fabric-api-versions.json').read_text(encoding='utf-8-sig'))
def acquire(version):
    target=WORK/'jars'/f'fabric-api-{version}.jar'
    target.parent.mkdir(exist_ok=True)
    if not target.exists():
        cached=Path.home()/'.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api'/version
        files=[p for p in cached.rglob('*.jar') if not p.name.endswith('-sources.jar')]
        if files: target.write_bytes(files[0].read_bytes())
        else:
            url=f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{version}/fabric-api-{version}.jar'
            with urllib.request.urlopen(url,timeout=60) as response: data=response.read()
            with zipfile.ZipFile(io.BytesIO(data)) as archive: assert archive.testzip() is None
            target.write_bytes(data)
    return version,target

def load_api(path,needed):
    result={}
    with zipfile.ZipFile(path) as outer:
        metadata=json.loads(outer.read('fabric.mod.json'))
        for name in outer.namelist():
            if name.startswith('META-INF/jars/') and name.endswith('.jar'):
                with zipfile.ZipFile(io.BytesIO(outer.read(name))) as nested:
                    available=set(nested.namelist())
                    for owner in needed:
                        if owner+'.class' in available:result[owner]=ClassFile(nested.read(owner+'.class'))
    return result,metadata

def exists(api,owner,member,field=False,seen=None):
    if seen is None:seen=set()
    if owner in seen or owner not in api:return False
    seen.add(owner);cls=api[owner]
    if member in (cls.fields if field else cls.methods):return True
    return any(exists(api,parent,member,field,seen) for parent in cls.interfaces+([cls.parent] if cls.parent else []))

if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('--download-only',action='store_true');args=parser.parse_args()
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool: jars=dict(pool.map(acquire,versions))
    print(f'Cached {len(jars)} official Fabric API jars.',flush=True)
    if args.download_only:raise SystemExit(0)
    refs=set();needed=set()
    for source_set in ['main','client']:
        for path in (ROOT/'build/classes/java'/source_set).rglob('*.class'):
            member_refs,class_refs=ClassFile(path.read_bytes()).references()
            refs.update(member_refs);needed.update(class_refs)
    assert refs and needed,'Compile production code first'
    baseline,_=load_api(jars[versions[0]],needed)
    callbacks={(owner,name,desc) for owner,cls in baseline.items() if cls.access&0x200
               for (name,desc),flags in cls.methods.items() if flags&0x400 and not flags&0x8}
    reports=[]
    for version in versions:
        api,meta=load_api(jars[version],needed)
        missing=[f'class {name}' for name in needed if name not in api]
        missing += [f'{owner}.{name}{desc}' for field,owner,name,desc in refs if not exists(api,owner,(name,desc),field)]
        missing += [f'callback {owner}.{name}{desc}' for owner,name,desc in callbacks if not exists(api,owner,(name,desc))]
        report={'version':version,'minecraft_constraint':meta.get('depends',{}).get('minecraft'),
                'abi_compatible':not missing,'missing_symbols':sorted(set(missing))}
        reports.append(report)
        print(version,'PASS' if not missing else 'FAIL',len(missing),flush=True)
    output={'kind':'production API binary surface audit','class_count':len(needed),'member_reference_count':len(refs),
            'callback_signatures':len(callbacks),'versions':reports,'all_compatible':all(r['abi_compatible'] for r in reports)}
    (WORK/'abi-report.json').write_text(json.dumps(output,indent=2),encoding='utf-8')
    if not output['all_compatible']:raise SystemExit(1)
