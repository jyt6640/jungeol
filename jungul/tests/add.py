import json
from tokenizers import Tokenizer
from pathlib import Path
tok=Tokenizer.from_file('../toolchain/tokenizer.json')
with open('tests/tokens.tsv','a') as f:
    data=['나 오늘 늦잠 자서 버스 놓쳤어','아침에 약해','커피 한잔할래?','너무 피곤해','잠깐 생각해 볼게요','아이스 아메리카노 한잔 주세요','커피 마시러 갈래?','이거 포장 가능해요?','지금 길이 엄청 막히네','미안해 좀 늦을 것 같아','한 번만 더 말씀해주실래요?','보고 싶었어','오랜만이야 잘 지냈어?','내일 약속 미뤄도 될까?','배고파','오늘 날씨 좋네','오늘 지각했어','잠깐 생각할 시간 좀 주시겠어요?','이거 좀 깎아 주세요','왜 이렇게 피곤하지?','면접관이 질문했는데 못 알아들었어','이거 제가 시킨 게 아닌데요','와이파이 잘 안 터져','나 아침에 침대에서 일어나는 게 너무 힘들어','아침마다 알람을 못 듣고 늦잠을 자','오늘은 우산을 챙겨야겠다','늦잠','아아 한잔 주실래요','시간 좀 줘','제가 화면 공유해도 될까요','호텔 체크인이요','오늘 저녁 뭐 먹을까','죄송한데 다시 한번 말씀해 주실 수 있을까요','what is your major','검색할 수 없는 상황']+[s['title'] for s in json.load(open('tests/catalog.json'))]
    f.writelines(x+'\t'+' '.join(map(str,tok.encode('query: '+x).ids))+'\n' for x in data)
