const fs=require('fs'),assert=require('node:assert/strict')
const db=JSON.parse(fs.readFileSync('tests/catalog.json'));
const search=new Function(fs.readFileSync('web/search.js','utf8')+';return search')();
let passed=0
const cases=fs.readFileSync('tests/actual.tsv','utf8').trim().split('\n').map(x=>x.split('\t'));
for(const [q,p] of cases){
 const r=search(db,q,JSON.parse(p)); console.log(q, r.map(s=>s.id)); 
}
for(const s of db)assert.equal(search(db,s.title,[])[0]?.id,s.id);
