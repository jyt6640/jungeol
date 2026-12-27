const norm=s=>s.toLowerCase().normalize('NFKC').replace(/너무나|너무|막상|진짜|정말|엄청|완전|되게|약간|조금/g,'').replace(/[^가-힣0-9a-z]/g,'');
function search(items,text,scores){
 const q=norm(text);
 if(!q)return [];
 const gram=new Set(Array.from(q.slice(1),(_,i)=>q.slice(i,i+2)));
 return items.map((s,i)=>{
    let sim=scores[i]||0, best=0, strong=false;
    for(const a of [...s.keys,s.en]){
      const k=norm(a);
      if(!k)continue;
      if(k===q){best=1;strong=true;break}
      if(k.length>=2 && q.includes(k)){best=Math.max(best,.67+.28*k.length/q.length);strong=true}
      if(q.length>=2 && k.includes(q)){best=Math.max(best,.51+.32*q.length/k.length);strong=true}
      let common=0;
      const kg=new Set(Array.from(k.slice(1),(_,j)=>k.slice(j,j+2)));
      for(const g of gram)if(kg.has(g))common++;
      if(common>=2)best=Math.max(best,(2*common/(gram.size+kg.size))*.84);
    }
    const exact=norm(s.title)===q;
    const relevant=strong||sim>=.69||(best>=.55&&(!scores.length||sim>=.48))||(best>=.29&&sim>=.58);
    return {s,match:relevant,score:sim*.72+best*.60+(exact?.4:0)+(strong?.13:0)};
 }).filter(x=>x.match).sort((a,b)=>b.score-a.score).slice(0,5).filter((x,i,a)=>i===0||x.score>=a[0].score*.63).map(x=>x.s);
}
