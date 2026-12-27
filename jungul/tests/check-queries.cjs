const fs=require('fs'),assert=require('node:assert/strict')
const db=JSON.parse(fs.readFileSync('tests/catalog.json'))
const search=new Function(fs.readFileSync('web/search.js','utf8')+';return search')()
const cases=Object.fromEntries(fs.readFileSync('tests/actual.tsv','utf8').trim().split('\n').map(x=>x.split('\t')))
const expected={'나 오늘 늦잠 자서 버스 놓쳤어':'late-bus','아침에 눈 뜨기가 너무 어려워':'morning-agree','한 번만 더 말씀해주실래요?':'interview-repeat','매일 아아를 마셔요':'coffee-everyday','잠깐만 생각 좀 해볼게요':'interview-think','이거 포장 가능해요?':'pack','핸드폰 케이스':undefined}
for(const s of db)expected[s.title]=s.id
for(const [q,id] of Object.entries(expected))assert.equal(search(db,q,JSON.parse(cases[q]||'[]'))[0]?.id,id,q)
console.log('Passed',Object.keys(expected).length)
