// The native connector keeps all pairing secrets out of the document.
let device={linked:false,host:'',provider:''}, pairing=false,pairError='',session=null,sequence=0;
const modeName=()=>device.provider==='ollama'?'Ollama · 로컬':'Codex CLI';
const aiEntry=()=>btn('mentor','<span class="orb">'+icon('chat')+'</span><span class="aiCopy"><strong>AI 코치와 대화</strong><span id="aiCaption">'+
 (device.linked?modeName()+'로 한 문장씩 연습해요':'먼저 말해 보고, 자연스러운 표현을 배워요')+'</span></span><span class="forward">'+icon('back')+'</span>','mentor');
function pairingPanel(){
 return '<div class="connect"><div class="between"><strong>'+(device.linked?esc(modeName()):'내 PC 연결')+'</strong>'+
 (device.linked?'<span class="badge">'+esc(device.host)+'</span>':'')+'</div>'+
 (device.linked?'<p>'+(device.provider==='ollama'?'PC의 Ollama에서 답을 만들어요.':'AI 연습 대화와 관련 장면 제목이 PC를 통해 OpenAI로 전송돼요.')+'</p>':
 '<p>PC에서 중얼 코치를 실행하고, 같은 Wi-Fi에서 PC 주소와 연결 번호를 입력하세요.</p>'+
 '<details><summary>PC에서 시작하는 법</summary><p>중얼 코치 압축을 푼 다음 Windows는 시작.cmd, Mac은 터미널에서 bash start.sh를 실행하세요. Codex CLI는 OpenAI에 대화를 전송해요. PC에서만 처리하려면 Ollama를 선택하세요.</p></details>')+
 '<div class="line">'+btn('pair',pairing?'연결 중…':device.linked?'다시 연결':'PC 연결','soft',pairing?'disabled':'')+
 (device.linked?btn('unpair','연결 해제','shuf'):'')+'</div>'+(pairError?'<p class="warn">'+esc(pairError)+'</p>':'')+'</div>';
}
function refreshDevice(){
 const panel=$('pairPanel');if(panel)panel.innerHTML=pairingPanel();
 if($('aiCaption'))$('aiCaption').textContent=device.linked?modeName()+'로 한 문장씩 연습해요':'먼저 말해 보고, 자연스러운 표현을 배워요';
 if(page==='mentor'&&session&&!session.history.length&&!session.waiting)drawMentor()
}
function enterMentor(){
 const playing=page==='player';
 const prompt=playing&&!result.length?active.title:query;
 session={situation:prompt,origin:page,scene:playing?active:null,fromPlayer:playing?{count,show,done,from,ret,result,active}:null,
   history:[],messages:[],waiting:false,error:'',last:'',draft:'',reveal:false,practice:0};
 navigate('mentor','');drawMentor()
}
function leaveMentor(){
 if(!session)return home();
 const saved=session.fromPlayer,origin=session.origin;
 if(session.waiting)send('cancelCoach');
 sequence++;session=null;
 if(saved){
    result=saved.result;openScene(saved.active,result.length>0);from=saved.from;ret=saved.ret;
    count=saved.count;show=saved.show;done=saved.done;coach()
 }else if(origin==='miss')noResult();else home()
}
function beginMentor(){
 const input=$('situation');
 if(!session||session.waiting)return;
 session.situation=(input?input.value:session.situation).trim().slice(0,220);
 if(!session.situation){toast('먼저 어떤 상황인지 적어 주세요.');input?.focus();return}
 if(!device.linked){toast('먼저 PC를 연결해 주세요.');return}
 submitTurn('')
}
function sendTurn(){
 const message=($('answer')?.value||'').trim().slice(0,600);
 if(!message||!session||session.waiting)return;
 session.draft='';submitTurn(message)
}
function submitTurn(message){
 const s=session;if(!s||s.waiting)return;
 s.waiting=true;s.error='';s.last=message;s.reveal=false;s.practice=0;s.hint=false;
 const id=++sequence;
 send('askCoach',{id,situation:s.situation,scene:s.scene?.title||'',message,history:s.history.slice(-9)});
 drawMentor();
 setTimeout(()=>{if(s===session&&id===sequence&&s.waiting){send('cancelCoach');mentorMessage({kind:'coachError',id,error:'PC 응답을 기다리다 시간이 지났어요.'})}},120000)
}
function mentorMessage(m){
 if(m.kind==='coachState'){device={linked:m.linked,host:m.host,provider:m.provider};refreshDevice();return}
 if(m.kind==='pairProgress'){
   pairing=m.busy;pairError=m.error||'';if(m.connected)toast('내 PC를 연결했어요.');refreshDevice();return
 }
 if(m.kind==='voiceEn'&&page==='mentor'&&$('answer')){
   session.draft=m.text.slice(0,600);$('answer').value=session.draft;$('answer').focus();return
 }
 if(!session||page!=='mentor'||m.id!==sequence||!session.waiting)return;
 const s=session;
 if(m.kind==='coachError'){s.waiting=false;s.error=m.error;s.draft=s.last;drawMentor();return}
 if(m.kind!=='coachAnswer')return;
 const a=m.reply;
 if(s.last)s.history.push({role:'learner',text:s.last});
 s.history.push({role:'partner',text:a.line});s.messages.push({user:s.last,...a});
 s.waiting=false;s.draft='';s.last='';drawMentor()
}
function practiceBlock(a){
 const s=session;
 if(!s.reveal)return '<div class="line speakActions">'+btn('hint',s.hint?'힌트 닫기':'힌트','soft')+btn('solution','표현 보기','soft')+'</div>'+
    (s.hint?'<p class="clue">'+esc(a.hint)+'</p>':'');
 return '<section class="practice"><div class="category">이렇게 말해 보세요</div><h2 lang="en">'+esc(a.expression)+'</h2><p>'+esc(a.meaning)+'</p>'+
  '<p lang="en">'+esc(a.alternate)+'</p><div class="step">'+Array.from({length:5},(_,i)=>'<i class="'+(i<s.practice?'hit':'')+'"></i>').join('')+'</div>'+
  (s.practice===5?'<strong>다섯 번 완료</strong>':btn('repeatAi','말했어요 &nbsp; '+s.practice+' / 5','primary'))+btn('solution','표현 가리기','shuf')+'</section>'
}
function drawMentor(){
 const s=session;if(!s||page!=='mentor')return;
 let html=bar('AI 코치',s.history.length?btn('restart','새 대화','shuf'):'');
 if(!s.messages.length&&!s.waiting){
   html+='<section class="intro"><div class="orb">'+icon('chat')+'</div><h1>어떤 상황을<br>연습하고 싶어요?</h1><p>영어로 한마디씩 주고받아요.<br>막히면 힌트부터 확인해 보세요.</p></section>'+
    '<textarea id="situation" class="situation" maxlength="220" aria-label="연습할 상황" placeholder="예) 카페에서 디카페인으로 바꿔 달라고 하고 싶어">'+esc(s.situation)+'</textarea>'+
    (s.error?'<div class="warn">'+esc(s.error)+'</div>':'')+
    (device.linked?btn('begin','대화 시작하기','primary startAi'):'')+
    '<div id="pairPanel">'+pairingPanel()+'</div>'+
    (s.scene?btn('chat','ChatGPT에서 열기','soft'):'');
 }else{
   html+='<div class="topic"><div class="category">'+esc(modeName())+'</div><strong>'+esc(s.situation)+'</strong></div><div class="bubbles">';
   for(const [index,a] of s.messages.entries()){
      if(a.user)html+='<p class="mine">'+esc(a.user)+'</p>';
      if(a.feedback)html+='<p class="feedback"><b>코치</b> '+esc(a.feedback)+'</p>';
      html+='<p lang="en" class="partner">'+esc(a.line)+'</p>';
      if(index===s.messages.length-1&&!s.waiting&&!s.error)html+=practiceBlock(a)
   }
   if(s.waiting){
      if(s.last)html+='<p class="mine">'+esc(s.last)+'</p>';
      html+='<p class="partner waiting" role="status">답변을 만들고 있어요…</p>'+btn('abortTurn','그만 기다리기','shuf')
   }else{
      if(s.error)html+='<div class="warn">'+esc(s.error)+'</div><div id="pairPanel">'+pairingPanel()+'</div>';
      html+='<form id="response"><textarea aria-label="영어로 답하거나 한국어로 질문하기" id="answer" maxlength="600" rows="2" placeholder="영어로 답하거나 한국어로 물어보세요">'+esc(s.draft)+'</textarea><div class="row mainact">'+square('listenEn','mic','영어로 답변 입력')+'<button type="submit" class="primary">보내기</button></div></form>';
   }
   html+='</div>'
 }
 app.innerHTML=html;
 if($('situation'))$('situation').oninput=e=>{s.situation=e.target.value};
 if($('response')){
   $('response').onsubmit=e=>{e.preventDefault();sendTurn()};
   $('answer').oninput=e=>{s.draft=e.target.value};
   $('answer').onkeydown=e=>{if(e.key==='Enter'&&!e.shiftKey&&!e.isComposing){e.preventDefault();sendTurn()}}
 }
 if(s.messages.length||s.waiting)window.scrollTo(0,document.body.scrollHeight);else window.scrollTo(0,0)
}
function abortTurn(){
 if(!session)return;
 sequence++;send('cancelCoach');session.draft=session.last;session.waiting=false;session.error='답변 표시를 중단했어요. PC의 진행 중인 요청은 끝날 수 있어요.';drawMentor()
}
const dialogueActions={
 mentor:enterMentor,begin:beginMentor,pair:()=>{if(!pairing)send('pair')},
 unpair:()=>{pairError='';send('unpair')},listenEn:()=>send('micEn'),abortTurn,
 hint:()=>{session.hint=!session.hint;drawMentor()},
 solution:()=>{session.reveal=!session.reveal;drawMentor()},
 repeatAi:()=>{session.practice=Math.min(5,session.practice+1);drawMentor()},
 restart:()=>{if(session.waiting)send('cancelCoach');sequence++;Object.assign(session,{history:[],messages:[],situation:'',draft:'',waiting:false,error:'',last:'',reveal:false,hint:false,practice:0,scene:null});drawMentor()}
};
