"""Import the existing, user-provided library as positional Ogg/Vorbis sounds."""
import argparse,collections,concurrent.futures,hashlib,json,re,subprocess,time
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
BASE=ROOT.parent
RES=ROOT/'generated'/'voice-assets'
ASSETS=RES/'assets'/'jasonvoices'
ASSETS.mkdir(parents=True,exist_ok=True)
WORK=ROOT/'build'/'audio-import'
WORK.mkdir(parents=True,exist_ok=True)

def write(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    temp=path.with_suffix(path.suffix+'.tmp')
    temp.write_text(json.dumps(value,ensure_ascii=False,separators=(',',':')),encoding='utf-8')
    temp.replace(path)

def normalize(text):
    return re.sub(r'\s+',' ',re.sub(r"[^\w\s']",'',text.lower().replace('\u2019',"'").replace('-',' '))).strip()

rows=json.loads((BASE/'RENDEZETT_VOICELINES'/'kategoria_jegyzek.json').read_text(encoding='utf-8'))
by_id={f'{r["part"].lower()}_{r["original_filename"].split("_")[1]}':r for r in rows}
assert len(by_id)==49162
ids=sorted(by_id)
neutral=set('yeah|okay|ok|all right|alright|yes|yep|yup|sure|huh|wow|hmm|mm hmm|uh huh|oh|whoa|cool|nice|well|right|really|so|hm|mm|mhm|all good|sounds good|got it|yeah sure|yeah okay|oh yeah|oh okay|i guess|maybe|of course|i know|you got it|no problem|no worries'.split('|'))
short=[i for i in ids if normalize(by_id[i]['text']) in neutral]
negative={'Duh_sertesek','Elutasitas_tiltakozas','Karomkodas_durva_reakcio','Fenyegetesek','Felelem_aggodalom'}
hurt=[i for i in ids if by_id[i]['type'] in negative and by_id[i]['word_count']>0]
death=[i for i in ids if by_id[i]['type'] in {'Elkoszonesek','Szomorusag_csalodottsag'} and i!='part2_030924']
trade=[i for i in ids if normalize(by_id[i]['text']) in neutral|{'thanks','thank you','thanks man','hello','hey','good','great','nice one'}]
pools={'mob_idle':short,'player_idle':short,'mob_hurt':hurt,'player_hurt':hurt,
       'mob_death':death,'player_death':death,'villager_talk':trade,'villager_trade':trade}
def selected(*values):
    assert all(v in by_id for v in values)
    return list(values)
bye=[i for i in ids if normalize(by_id[i]['text']) in {'bye','goodbye','see ya','see you later'}]
kill=[i for i in ids if normalize(by_id[i]['text']) in {'got him','i got him','got her','i got her','got them','i got them','another one','and another one','got another one','okay got him'} and not by_id[i]['asr_review']]
generic=[i for i in ids if normalize(by_id[i]['text']) in {'here we go','there we go','nice','all right','alright'} and not by_id[i]['asr_review']][:12]
pools['player_kill']=kill+bye
plain_bye=next(i for i in bye if normalize(by_id[i]['text'])=='bye')
plain_see_you=next(i for i in bye if normalize(by_id[i]['text'])=='see you later')
pools['player_kill_cow']=selected('part2_030924',plain_bye,plain_see_you)
pools['player_interact_cow']=selected('part2_009134','part2_009135')+generic[:1]
pools['player_mine']=selected('part1_004268','part2_006315','part2_006317','part2_011254')
pools['player_mine_gold']=selected('part1_006412','part2_011188','part2_011246','part2_011258','part2_011259')
pools['player_chop']=selected('part1_000900','part1_003160')+generic[:4]
for name,pool in pools.items():
    pools[name]=sorted(set(pool))
    assert len(pools[name])>=3,(name,len(pools[name]))
clips=[dict(id=i,seconds=by_id[i]['duration_seconds'],text=by_id[i]['text'],category=by_id[i]['type']) for i in ids]
catalog={'schema':1,'minecraft':'26.3','clips':clips,'pools':pools}
catalog['hash']=hashlib.sha256(json.dumps(catalog,ensure_ascii=False,sort_keys=True).encode()).hexdigest()
write(ASSETS/'catalog.json',catalog)
write(ASSETS/'sounds.json',{f'voice.{i}':{'subtitle':f'subtitles.jasonvoices.{i}','sounds':[{
    'name':f'jasonvoices:voice/{i.split("_")[0]}/{i.split("_")[1]}','stream':True,
    'preload':False,'attenuation_distance':32}]} for i in ids})
translations=json.loads((ROOT/'tools/ui-translations.json').read_text(encoding='utf-8'))
for locale,ui in translations.items():
    subtitles={f'subtitles.jasonvoices.{i}':by_id[i]['text'][:160] for i in ids} if locale=='en_us' else {}
    write(ASSETS/'lang'/f'{locale}.json',subtitles|ui)
write(WORK/'pool-summary.json',{'clips':len(clips),'pools':{k:len(v) for k,v in pools.items()},
    'context_lines':{k:[by_id[i]['text'] for i in v] for k,v in pools.items() if k.startswith('player_mine') or k=='player_chop' or k=='player_kill_cow'}})

parser=argparse.ArgumentParser()
parser.add_argument('--metadata-only',action='store_true')
args=parser.parse_args()
if args.metadata_only:
    prior=json.loads((WORK/'progress.json').read_text(encoding='utf-8'))
    assert prior['status']=='complete' and prior['done']==len(ids)
    assert len(list((ASSETS/'sounds').rglob('*.ogg')))==len(ids)
    print('Updated pool metadata; existing validated Ogg files unchanged.',flush=True)
    raise SystemExit(0)

def encode(i):
    row=by_id[i]
    source=BASE/'PROCESSED_VOICELINES'/row['part']/'clips'/row['original_filename']
    output=ASSETS/'sounds'/'voice'/i.split('_')[0]/f'{i.split("_")[1]}.ogg'
    output.parent.mkdir(parents=True,exist_ok=True)
    if not output.exists():
        temporary=output.with_suffix('.tmp.ogg')
        result=subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-y','-i',str(source),
            '-map','0:a:0','-ac','1','-ar','24000','-c:a','libvorbis','-q:a','3','-map_metadata','-1',str(temporary)],capture_output=True)
        if result.returncode:raise RuntimeError(result.stderr.decode(errors='replace'))
        temporary.replace(output)
    result=subprocess.run(['ffprobe','-v','error','-select_streams','a:0','-show_entries',
        'stream=codec_name,channels,sample_rate:format=duration','-of','json',str(output)],capture_output=True,check=True)
    info=json.loads(result.stdout)
    stream=info['streams'][0]
    assert stream['codec_name']=='vorbis' and stream['channels']==1 and int(stream['sample_rate'])==24000,i
    assert abs(float(info['format']['duration'])-row['duration_seconds'])<.2,i
    return output.stat().st_size

start=time.perf_counter()
total_bytes=0
print('Encoding/validating',len(ids),'mono Ogg/Vorbis files',flush=True)
with concurrent.futures.ThreadPoolExecutor(max_workers=8) as executor:
    for done,size in enumerate(executor.map(encode,ids),1):
        total_bytes+=size
        if done%500==0 or done==len(ids):
            state={'status':'running','done':done,'total':len(ids),'bytes':total_bytes,'elapsed_seconds':time.perf_counter()-start}
            write(WORK/'progress.json',state)
            print(done,'/',len(ids),flush=True)
assert len(list((ASSETS/'sounds').rglob('*.ogg')))==len(ids)
write(WORK/'progress.json',{'status':'complete','done':len(ids),'total':len(ids),'bytes':total_bytes,'elapsed_seconds':time.perf_counter()-start})
print('Audio import complete:',total_bytes,'bytes',flush=True)
