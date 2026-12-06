import json,re,sys
from pathlib import Path
sys.stdout.reconfigure(encoding='utf-8',errors='replace')
base=Path(__file__).resolve().parents[2]
rows=json.loads((base/'RENDEZETT_VOICELINES'/'kategoria_jegyzek.json').read_text(encoding='utf-8'))
for name,pattern in {
 'cow':r'\b(cow|cows|cattle|bull|moo)\b',
 'mining':r'\b(mine|mining|dig|digging|ore|ores|stone|rocks?|diamonds?|pickaxe|gold)\b',
 'wood':r'\b(trees?|wood|logs?|lumber|axe|chop|chopping|timber)\b',
 'kill':r'\b(one down|another one|got him|got her|got them|rest in peace|bye|goodbye|you.re dead)\b',
}.items():
    hits=[r for r in rows if re.search(pattern,r['text'],re.I)]
    print(name,len(hits))
    for r in hits[:100]: print(r['part'],r['original_filename'].split('_')[1],repr(r['text']))
