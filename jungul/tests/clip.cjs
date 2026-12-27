const assert=require('node:assert/strict')
const fs=require('node:fs')
const vm=require('node:vm')
const db=JSON.parse(fs.readFileSync('tests/catalog.json'))
const src=fs.readFileSync('web/app.js','utf8')
const call=src.slice(src.indexOf('let player='),src.indexOf('function toggle('))
let ticks,events,ops=[],pos=0
const ctx={
 document:{addEventListener(){},hidden:false},window:{YT:{Player:true}},location:{origin:"https://app.jungeol.moment"},
 setTimeout:()=>0,clearTimeout(){}, setInterval:(fn)=>(ticks=fn),clearInterval:()=>{ticks=null},
 $:()=>({innerHTML:''}),toast(){}, page:'player',auto:true,rate:1,loop:false,active:null,
 YT:{Player:class{
 constructor(name,conf){events=conf.events}
 pauseVideo(){ops.push("stop")}
 loadVideoById(data){ops.push(JSON.stringify(data))}
 seekTo(t){ops.push(t)}
 getCurrentTime(){return pos}
 destroy(){}
 }}
}
vm.createContext(ctx)
vm.runInContext(call,ctx)
for (const s of db){
  ctx.active=s
  ctx.loop=false
  ops=[]
  ctx.preparePlayer()
  events.onReady({})
  const req=JSON.stringify({videoId:s.video,startSeconds:s.start,endSeconds:s.end})
  assert.equal(ops[0],req)
  events.onStateChange({data:1})
  if (s.start>3){
     pos=s.start-2
     ticks();ticks()
     assert.deepEqual(ops,[req,s.start])
  }
  pos=s.start+.5;ticks()
  assert.notEqual(ops.at(-1),'stop')
  pos=s.end+.01;ticks()
  assert.equal(ops.at(-1),'stop')
  ctx.loop=true
  ctx.replay()
  events.onStateChange({data:1})
  pos=s.end;ticks()
  assert.deepEqual(ops.slice(-2),[req,req])
  ctx.stopVideo()
}
console.log(db.length+' start/end, early keyframe handling, repeat, teardown OK (mock player)')
