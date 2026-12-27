import numpy as np,json,os,re,struct
from pathlib import Path
from tokenizers import Tokenizer
import onnxruntime as ort

d = Path('../toolchain')
def read(s):return Path(s).read_text(encoding='utf8')
def rows(s):return [x.split('|') for x in read(s).splitlines() if x]
initial={r['id']:r for r in json.loads(read('original.json'))}
scenes=[]
def add(key,group,title,en,words,p1,p2,src,start,end,name,kind):
    aliases=list(dict.fromkeys([title]+words))
    scenes.append(dict(id=key,category=group,title=title,en=en,keys=aliases,before=p1,after=p2,video=src,start=float(start),end=float(end),channel=name,kind=kind))
for key,group,title,en,*w in rows('lessons.tsv'):
    orig=initial[key]
    add(key,group,title,en,w+orig['aliases'],*[orig[x] for x in ['beforeKo','afterKo','videoId','startSeconds','endSeconds','channel','kind']])
version=int(os.environ.get('CATALOG_VERSION','1'))
for row in rows('extra.tsv')+(rows('more.tsv') if version>=2 else []):
    if len(row)==4:src,name,kind,group=row;continue
    key,start,end,title,en,p1,p2,*w=row
    add(key,group,title,en,w,p1,p2,src,start,end,name,kind)
assert len({s['id'] for s in scenes})==len(scenes)
assert all(re.fullmatch(r'[A-Za-z0-9_-]{11}',s['video']) and 2<s['end']-s['start']<=20 for s in scenes)
print(len(scenes),len({s['video'] for s in scenes}),flush=True)
tok=Tokenizer.from_file(str(d/'tokenizer.json'))
conf=ort.SessionOptions();conf.intra_op_num_threads=3
sess=ort.InferenceSession(str(Path('assets/meaning.onnx')),conf)
def embed(txt):
    ids=np.array([tok.encode('query: '+txt).ids],dtype=np.int64)
    x=sess.run(None,dict(input_ids=ids, attention_mask=np.ones_like(ids),token_type_ids=np.zeros_like(ids)))[0][0].mean(axis=0)
    return x/np.linalg.norm(x)
idx=[]
for j,s in enumerate(scenes):
    for t in s['keys'][:3]:idx.append([j,embed(t)])
with open('assets/catalog.bin' if version==1 else 'build/catalog.bin','wb') as f:
    jd=json.dumps(scenes,ensure_ascii=False,separators=(',',':')).encode()
    f.write(struct.pack('>iii',version,len(jd),len(idx)));f.write(jd)
    for j,x in idx:
        f.write(struct.pack('>i',j));f.write(x.astype('>f4').tobytes())
vocab=json.load(open(d/'tokenizer.json'))['model']['vocab']
with open('assets/words.bin','wb') as f:
    f.write(struct.pack('>i',len(vocab)))
    for w,p in vocab:
        b=w.encode();f.write(struct.pack('>H',len(b))+b+struct.pack('>f',p))
Path('tests/catalog.json' if version==1 else 'build/catalog.json').write_bytes(jd)
examples=['나 아침에 진짜 약해','나 오늘 좀 늦을거같아','잠깐만 생각 좀 해볼게요','아침에 눈 뜨기가 너무 어려워','다시 한번 말해 주시겠어요','저녁 뭐 먹지','버스 놓쳤어','매일 아아를 마셔요','오늘 너무 힘들었어','피자 먹을래?','안 들려','배가 너무 고파','지하철을 반대로 탔어','영화보고 싶다','오늘은 공부좀 해야겠다','표현이 기억이 안나','핸드폰 케이스','발이 아프다','연락처가 어떻게 되세요?','오늘 할 일 진짜 산더미야','날씨가 좋다','너 때문에 짜증나','코딩 테스트가 힘들다','이거 얼마야']
for t in examples:
    v=embed(t); scores=np.zeros(len(scenes))
    for i,x in idx:scores[i]=max(scores[i],np.dot(x,v))
    print(t,' '.join('%s %.3f'%(scenes[i]['id'],scores[i]) for i in scores.argsort()[::-1][:3]))
if version==1:Path('tests/tokens.tsv').write_text(''.join(x+'\t'+' '.join(map(str,tok.encode('query: '+x).ids))+'\n' for x in examples))
