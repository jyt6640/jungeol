'use strict';
const $=s=>document.getElementById(s), app=$('app'), nav=$('nav');
const esc=x=>String(x).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
const read=(key,def)=>{try{return JSON.parse(localStorage.getItem(key))??def}catch{return def}};
const persist=(key,v)=>{try{localStorage.setItem(key,JSON.stringify(v))}catch{}};
via=read('coachRoute','chatgpt')==='pc'?'pc':'chatgpt';
const cats=['일상','약속','카페·식당','여행','면접·회의'], cicons=['sun','chat','coffee','bag','work'];
const db=/*CATALOG*/[];
const map=Object.fromEntries(db.map(s=>[s.id,s]));
let port=null,version=/*VERSION*/1, page='home',from='home',ret='home',cat='전체',query='',pending=0,rec=read('recent',[]),stars=new Set(read('saved',[]).filter(i=>map[i])),day=Math.floor((Date.now()+32400000)/86400000)%db.length,toastTimer;
let result=[],active=null,show=false,count=0,done=false,loop=false,rate=1,auto=read('auto',true),updateText='',upAction='',updateOn=true;
const send=(kind,data={})=>{if(port)port.postMessage(JSON.stringify({kind,...data}))};
const toast=t=>{clearTimeout(toastTimer);$('toast').textContent=t;toastTimer=setTimeout(()=>$('toast').textContent='',2500)};
const clock=t=>[Math.floor(t/60),Math.floor(t%60)].map(x=>String(x).padStart(2,'0')).join(':');
const duration=s=>Math.ceil(s.end-s.start)+'초';
const btn=(act,label,cl='',extra='')=>'<button type="button" data-do="'+act+'" class="'+cl+'" '+extra+'>'+label+'</button>';
const square=(act,name,desc,cl='')=>btn(act,icon(name),'square '+cl,'aria-label="'+desc+'"');
const bar=(title,last='')=>'<header class="bar"><div class="row">'+square('back','back','뒤로','back')+'<h2>'+title+'</h2></div>'+last+'</header>';
const mark=s=>square('star:'+s.id,'bookmark',stars.has(s.id)?'보관함에서 빼기':'보관함에 저장',stars.has(s.id)?'starred':'');
const row=s=>{let n=cats.indexOf(s.category);return '<div class="item">'+btn('open:'+s.id,'<span class="tile c'+n+'">'+icon(cicons[n]||'chat')+'</span><span class="copy"><strong>'+esc(s.title)+'</strong><span class="mini">'+esc(s.channel)+' · '+duration(s)+'</span></span>','open')+mark(s)+'</div>'};
const empty=(label,sub)=>'<div class="empty">'+icon('bookmark')+'<h2>'+label+'</h2><p class="sub">'+sub+'</p>'+btn('all','모든 장면 보기','soft')+'</div>';
function navigate(newPage,html){
 stopVideo();pending++;page=newPage;app.innerHTML=html;
 nav.innerHTML=['journal','home','all','saved'].includes(page)?[['journal','pen','영어 기록'],['home','search','장면 검색'],['all','grid','모아보기'],['saved','bookmark','보관함']].map(([v,k,l])=>btn(v,icon(k)+l,page===v?'on':'',page===v?'aria-current="page"':'')).join(''):'';
 window.scrollTo(0,0);
}
function feature(){
 const s=db[day];
 return btn('open:'+s.id,'<div class="category">'+esc(s.category)+' · 영어로 말해 보기</div><h2>'+esc(s.title)+'</h2><div class="mini">'+icon('clock')+duration(s)+' · '+esc(s.channel)+'</div><span class="play">'+icon('play')+'</span>','feature')
}
function home(){
 const html='<header class="bar"><div class="brand">'+logo+'중얼</div>'+square('settings','gear','설정','edge')+'</header>'+
 '<section class="hero"><h1>지금 떠오른 말,<br><span>영어로는?</span></h1>'+pal+'</section>'+
 '<form class="ask" id="ask"><textarea id="query" rows="2" maxlength="180" aria-label="한국어로 상황 입력" enterkeyhint="search" placeholder="예) 나 오늘 늦잠 자서 버스 놓쳤어">'+esc(query)+'</textarea>'+
 '<div class="row mainact">'+square('mic','mic','한국어 음성 입력')+'<button type="submit" class="primary" id="find">'+icon('search')+'장면 찾기</button></div></form>'+
 '<div class="pills">'+[['morning-trait','아침에 약해'],['invite','커피 한잔할래?'],['tired','너무 피곤해'],['interview-think','잠깐 생각해 볼게요']].map(([k,l])=>btn('ask:'+k,esc(l),'pill')).join('')+'</div>'+
 aiEntry()+'<div class="between heading"><h2>오늘의 한마디</h2>'+btn('shuffle',icon('shuffle')+'다른 장면','shuf')+'</div><div id="feature">'+feature()+'</div>'+
 (rec.length?'<div class="between heading"><h2>최근 검색</h2>'+btn('remove','지우기','shuf')+'</div>'+rec.map((q,i)=>btn('recent:'+i,icon('clock')+esc(q),'rec')).join(''):'<div class="between heading"><h2>먼저 연습해 볼까요?</h2>'+btn('all','전체 보기','shuf')+'</div>'+['latte','late-bus','interview-repeat'].filter(k=>map[k]).map(k=>row(map[k])).join(''));
 navigate('home',html);
 $('query').addEventListener('input',e=>{query=e.target.value;pending++;resetSearch()});
 $('query').addEventListener('keydown',e=>{if(e.key==='Enter'&&!e.isComposing){e.preventDefault();run()}});
 $('ask').onsubmit=e=>{e.preventDefault();run()};
}
function resetSearch(){if($('find')){$('find').innerHTML=icon('search')+'장면 찾기';$('find').disabled=false}}
function run(q){
 query=(q??$('query').value).trim().slice(0,180);
 if(!norm(query)){toast('찾고 싶은 상황을 먼저 적어 주세요.');$('query').focus();return}
 $('query').value=query;$('query').blur();
 rec=[query,...rec.filter(v=>v!==query)].slice(0,6);persist('recent',rec);
 const id=++pending;$('find').disabled=true;$('find').textContent='장면을 찾고 있어요…';
 const finish=(scores)=>{if(id!==pending||page!=='home')return;result=search(db,query,scores);if(result.length)openScene(result[0],true);else noResult()};
 window.finishSearch=(ticket,scores)=>{if(ticket===id)finish(scores)};
 send('search',{id,text:query});setTimeout(()=>finish([]),port?6000:1200)
}
function noResult(){
 navigate('miss',bar('검색 결과')+'<h1 class="clipTitle">“'+esc(query)+'”</h1><div class="empty">'+icon('search')+'<h2>아직 딱 맞는 장면이 없어요</h2><p class="sub">말하고 싶은 핵심 상황을 짧게 바꿔 보세요.</p>'+btn('mentor','이 문장으로 AI와 대화','primary')+btn('edit','다시 입력하기','soft')+'</div><div class="between heading"><h2>이런 상황은 어때요?</h2>'+btn('all','전체 보기','shuf')+'</div>'+['long','wait','help'].filter(k=>map[k]).map(k=>row(map[k])).join(''));
}
function all(){
 const arr=db.filter(s=>cat==='전체'||s.category===cat);
 navigate('all','<header class="bar"><div class="big">장면 모아보기</div><span class="sub">'+arr.length+'개</span></header><div class="pills" style="margin-top:0;margin-bottom:10px">'+['전체',...cats].map(c=>btn('cat:'+c,c,'pill '+(cat===c?'on':''))).join('')+'</div>'+arr.map(row).join(''));
 app.querySelector('.pill.on')?.scrollIntoView({block:'nearest',inline:'nearest'})
}
function saved(){navigate('saved','<header class="bar"><div class="big">보관함</div><span class="sub">'+stars.size+'개</span></header>'+([...stars].reverse().map(k=>row(map[k])).join('')||empty('저장한 장면이 없어요','다시 연습할 장면의 책갈피를 눌러 보세요.')))}
function favorite(id){
 if(stars.has(id)){stars.delete(id);toast('보관함에서 뺐어요')}else{stars.add(id);toast('보관함에 저장했어요')}
 persist('saved',[...stars]);if(page==='saved')saved();else app.querySelectorAll('[data-do="star:'+id+'"]').forEach(b=>b.outerHTML=mark(map[id]))
}
function openScene(s,fromSearch=false,related=false){
 if(!s)return;
 if(page!=='player'){from=page;ret=window.scrollY;if(!fromSearch)result=[]}
 active=s;count=0;show=false;done=false;loop=false;rate=1;
 let extra=[...result.filter(a=>a!==s && (a.category===s.category||a===result[0]))];for(const a of db.filter(x=>x.category===s.category&&x!==s))if(!extra.includes(a)&&extra.length<3)extra.push(a);
 navigate('player',bar(result.length?'검색 결과':'장면 연습',mark(s))+
 (result.length?'<p class="sub" style="margin-bottom:8px">검색한 말 · '+esc(query)+'</p>':'')+
 '<h1 class="clipTitle">'+esc(s.title)+'</h1><div class="mini">'+esc(s.channel)+' · '+esc(s.kind)+' · '+duration(s)+'</div>'+
 '<section class="video" aria-label="선택한 유튜브 영상"><div id="yt">장면을 불러오는 중…</div></section>'+
 '<div id="fail" role="status"></div><div class="tools">'+btn('replay',icon('replay')+'다시 듣기')+btn('loop',icon('repeat')+'반복','','aria-pressed="false"')+btn('rate','1.0×','','aria-label="재생 속도 변경"')+'</div>'+
 '<div class="between"><span class="mini">'+clock(s.start)+' – '+clock(s.end)+'</span>'+btn('source','YouTube 원본 보기','shuf')+'</div>'+
 '<div id="coach" class="coach"></div>'+aiEntry()+'<div class="between heading"><h2>'+(result.length>1?'함께 볼 장면':'같은 주제의 장면')+'</h2>'+btn('edit','다시 검색','shuf')+'</div>'+extra.map(row).join(''));
 coach();preparePlayer();
}
function coach(){
 const s=active;
 $('coach').innerHTML= !show ? '<div class="category">'+icon('voice')+'내가 먼저 말해 보기</div><h2>'+esc(s.before)+'</h2>'+btn('reveal','연습 표현 보기','soft') :
 '<div class="category">'+icon('voice')+'영어 연습 예문</div><div class="en" lang="en">'+esc(s.en)+'</div><p class="note">영상에서 들은 표현과 비교해 보세요.</p>'+
 '<div class="step">'+Array.from({length:5},(_,i)=>'<i class="'+(i<count?'hit':'')+'"></i>').join('')+'</div>'+
 (count<5?btn('say','말했어요 &nbsp; '+count+' / 5','primary'):'<div class="category">다섯 번 완료</div>')+
 (done||count===5?'<h3>그럼 이 말은요?</h3><p class="note">'+esc(s.after)+'</p>'+btn('more','다른 상황으로 연습하기','soft'):btn('follow','다음 질문 보기','soft'))+btn('chat','ChatGPT로 이어서 연습','soft');
}
let player=null,api=false,loaded=false,timer=null,watchdog=null,token=0,ended=false,adjusted=false;
function stopVideo(){token++;clearInterval(timer);clearTimeout(watchdog);if(player){try{player.destroy()}catch{}player=null}}
function stopNow(){try{player?.pauseVideo()}catch{}}
window.pauseNow=stopNow;
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopNow()});
function fail(reason){
 if(page!=='player')return;
 clearTimeout(watchdog);
 $('fail').innerHTML='<div class="warn">'+esc(reason)+' 다른 장면을 선택하거나 원본에서 확인하세요.'+btn('source','원본에서 이 구간 열기','soft')+btn('retry','재시도','soft')+'</div>';
}
function preparePlayer(){
 const own=++token;adjusted=false;
 watchdog=setTimeout(()=>{if(own===token)fail('재생이 지연돼요. 인터넷 연결을 확인하세요.')},14000);
 function start(){
  if(own!==token||page!=='player')return;
  const s=active;
  try{
   player=new YT.Player('yt',{width:'100%',height:'100%',videoId:s.video,playerVars:{origin:location.origin,playsinline:1,rel:0,controls:1,fs:0,autoplay:0,start:Math.floor(s.start),end:Math.ceil(s.end)},
    events:{onReady:e=>{if(own!==token)return;loaded=true;clearTimeout(watchdog);$('fail').innerHTML='';if(document.hidden||!auto)e.target.cueVideoById(clip());else replay()},
    onStateChange:e=>{
     if(own!==token)return;
     clearInterval(timer);
     if(e.data===1){
      clearTimeout(watchdog);$('fail').innerHTML='';ended=false;
      if(rate!==1)e.target.setPlaybackRate(rate);
      let last=-1,changed=Date.now();
      timer=setInterval(()=>{
       if(own!==token||!player)return;
       const pos=player.getCurrentTime();
       if(pos>=s.end-.025){finishClip();return}
       if(pos>0&&pos<s.start-.38&&!adjusted){adjusted=true;player.seekTo(s.start,true)}
       if(last!==pos){last=pos;changed=Date.now()}
       else if(Date.now()-changed>12000){clearInterval(timer);fail('영상이 멈췄어요.')}
      },90)
     }else if(e.data===0)finishClip();
     else if(e.data===3)waitForPlayback();
     else if(e.data===2||e.data===5)clearTimeout(watchdog)
    },
    onError:e=>{if(own===token){clearInterval(timer);fail('이 영상은 현재 앱에서 재생할 수 없어요. ('+e.data+')')}},
    onAutoplayBlocked:()=>{if(own===token){clearTimeout(watchdog);toast('영상의 재생 버튼을 눌러 주세요.')}}
   }});
  }catch{fail('플레이어를 열 수 없어요.')}
 }
 loaded=false;
 if(window.YT?.Player){start();return}
 window.onYouTubeIframeAPIReady=start;
 if(!api){api=true;const tag=document.createElement('script');tag.src='https://www.youtube.com/iframe_api';tag.onerror=()=>{api=false;if(page==='player')fail('영상을 불러올 수 없어요.')};document.head.appendChild(tag)}
}
function clip(){return {videoId:active.video,startSeconds:active.start,endSeconds:active.end}}
function waitForPlayback(){
 clearTimeout(watchdog);const own=token;
 watchdog=setTimeout(()=>{if(token===own&&!document.hidden)fail('재생이 지연돼요. 연결 상태를 확인하세요.')},15000)
}
function replay(){
 if(!player||!loaded){toast('플레이어를 준비하고 있어요.');return}
 ended=false;adjusted=false;clearInterval(timer);waitForPlayback();
 player.loadVideoById(clip());if(rate!==1)player.setPlaybackRate(rate);
}
function finishClip(){
 if(ended||!player)return;ended=true;clearInterval(timer);clearTimeout(watchdog);
 if(loop&&!document.hidden)replay();else stopNow()
}
function toggle(act,label,on){return btn(act,'<span>'+label+'</span><span class="check '+(on?'on':'')+'"><i></i></span>','option','aria-pressed="'+on+'"')}
function settings(){
 if(page!=='settings')settingsOrigin=page;
 navigate('settings',bar('설정')+'<div id="pairPanel">'+pairingPanel()+'</div>'+toggle('auto','검색한 장면 바로 재생',auto)+toggle('updates','자동 업데이트 확인',updateOn)+
 '<h3>중얼 1.3.0 · 영상 목록 v'+version+'</h3><div class="sub" id="uptext"></div><div id="upbuttons" class="line"></div>'+
 '<p class="detail">앱을 열 때 마지막 확인으로부터 6시간이 지나면 새 목록과 앱을 자동으로 내려받습니다. 데이터 요금이 발생할 수 있어요. APK 설치는 직접 승인해 주세요.</p><h3>영어 기록과 개인정보</h3><p class="detail">영어 기록과 답변은 이 기기에 저장돼요. 앱 데이터나 앱을 삭제하면 사라집니다. 기기 AI는 Gemini Nano로 글을 다듬고 질문에 답해요. 처음에는 모델 다운로드가 필요할 수 있습니다. ChatGPT로 전환하면 원문, 질문과 관련 답변 최대 3개가 OpenAI로 전송돼요. 직접 이어가기에서는 복사할 내용을 먼저 확인할 수 있어요.</p><h3>검색과 개인정보</h3><p class="detail">장면 검색은 기기에서 처리합니다. AI 대화를 시작하면 상황과 장면 제목, 최근 대화가 선택한 코치로 전송됩니다. 휴대폰에서 바로 연결하면 OpenAI로 보내며 ChatGPT 요금제 사용량이 차감됩니다. PC 연결 시 Codex CLI는 OpenAI로 전송하고, Ollama는 PC에서 처리합니다. 영상 '+new Set(db.map(s=>s.video)).size+'개에서 고른 '+db.length+'개 장면을 검색할 수 있어요. 최근 검색어와 보관함은 이 기기에 저장됩니다. 음성 입력은 휴대폰의 음성 인식 서비스를 사용합니다.</p>'+
 '<p class="detail">YouTube 동영상은 인터넷에 연결되어야 재생됩니다. 원본 보기에서는 선택한 구간 이후에도 계속 재생됩니다. 연습 예문은 영상 자막과 다를 수 있어요. 별도의 ‘ChatGPT로 이어서 연습’은 장면 요청을 복사하고 외부 ChatGPT를 엽니다.</p>'+
 '<div class="line">'+btn('terms','YouTube 약관','soft')+btn('privacy','Google 개인정보처리방침','soft')+'</div>'+
 '<details><summary>모델과 오픈소스</summary><p class="note">KoEn-E5-Tiny-ONNX · exp-models / dragonkue · Apache 2.0 (기기용 어휘 변환)<br>ONNX Runtime · Microsoft · MIT</p>'+btn('licenses','라이선스 보기','soft')+'</details>');
 renderUpdate()
}
function renderUpdate(){
 if(page!=='settings')return;
 $('uptext').textContent=updateText||'앱을 열면 새 버전과 장면 목록을 확인합니다. 앱 설치는 휴대폰에서 확인해 주세요.';
 $('upbuttons').innerHTML=btn('check','지금 확인','soft')+(upAction?btn('updateAction',upAction,'soft'):'')
}
function goBack(){if(page==='mentor'){leaveMentor();return}if(page==='journal'){send('close');return}if(page==='home'||page==='notes'||(page==='settings'&&settingsOrigin==='journal')){journal();return}if(page==='player'){if(from==='all')all();else if(from==='saved')saved();else if(from==='miss')noResult();else home();window.scrollTo(0,ret||0)}else home()}
window.appBack=goBack;
function edit(){home();$('query').focus();$('query').select()}
const actions={...dialogueActions,...noteActions,
 home,all,saved,settings,back:goBack,edit,star:favorite,open:k=>openScene(map[k]),
 ask:k=>run(document.querySelector('[data-do="ask:'+k+'"]').textContent),recent:i=>run(rec[i]),mic:()=>send('mic'),
 cat:c=>{cat=c;all()},remove:()=>{rec=[];persist('recent',[]);home()},
 shuffle:()=>{day=(day+1+Math.floor(Math.random()*(db.length-1)))%db.length;$('feature').innerHTML=feature()},
 source:()=>{stopNow();send('source',{id:active.id})},retry:()=>{if(!window.YT?.Player)api=false;openScene(active)},replay,
 loop:()=>{loop=!loop;let el=document.querySelector('[data-do="loop"]');el.classList.toggle('on',loop);el.setAttribute('aria-pressed',loop);toast(loop?'이 구간을 반복합니다':'반복을 껐어요');if(loop&&ended)replay()},
 rate:()=>{if(!loaded)return;const avail=player.getAvailablePlaybackRates();const choices=[1,.75,.5,1.25].filter(x=>avail.includes(x));if(choices.length<2){toast('속도 변경이 지원되지 않아요');return}rate=choices[(choices.indexOf(rate)+1)%choices.length];player.setPlaybackRate(rate);document.querySelector('[data-do="rate"]').textContent=rate+'×'},
 reveal:()=>{show=true;coach()},say:()=>{count=Math.min(5,count+1);coach()},follow:()=>{done=true;coach()},more:()=>openScene(db[(db.indexOf(active)+1)%db.length]),
 auto:()=>{auto=!auto;persist('auto',auto);settings()},
 updates:()=>{updateOn=!updateOn;send('toggle',{on:updateOn});settings()},
 check:()=>{updateText='업데이트 확인 중…';upAction='';renderUpdate();send('check')},updateAction:()=>send('updateAction'),
 chat:()=>{stopNow();send('chat',{id:active.id})},
 terms:()=>send('terms'),privacy:()=>send('privacy'),licenses:()=>send('licenses')
};
document.addEventListener('click',e=>{const b=e.target.closest('[data-do]');if(!b)return;const [act,param]=b.dataset.do.split(':');actions[act]?.(param)});
window.addEventListener('message',e=>{
 if(e.data!=='jungeol-local'||e.ports.length!==1||port||e.source!==null&&e.source!==window)return;
 port=e.ports[0];port.onmessage=ev=>{
   const m=JSON.parse(ev.data);mentorMessage(m);journalMessage(m);
   if(m.kind==='result')window.finishSearch?.(m.id,m.scores);
   if(m.kind==='voice'&&page==='home')run(m.text);
   if(m.kind==='toast')toast(m.text);
   if(m.kind==='update'){updateText=m.text;upAction=m.action;updateOn=m.auto;renderUpdate()}
 };
 send('ready')
});
journal();
