'use strict';
const el=id=>document.getElementById(id), input=el('link'), msg=s=>el('msg').textContent=s;
const links=()=>[...new Set((input.value.match(/https:\/\/[^\s<>"“”]+/gi)||[]).map(v=>v.replace(/[.,;]+$/,'')))];
function checked(){
 const list=links();
 if(!list.length||list.length>10)throw Error('Enter 1 to 10 public HTTPS links.');
 for(const item of list){
  let u;try{u=new URL(item)}catch{throw Error('Check your link and try again.')}
  if(u.protocol!=='https:'||u.username||u.password||item.length>8192)throw Error('Use public HTTPS links without login details.');
 }
 return list;
}
function refresh(){el('count').textContent=links().length+' / 10 links';msg('One direct file at a time. Share up to 10 links together.')}
input.oninput=refresh;
el('clear').onclick=()=>{input.value='';input.focus();refresh()};
el('paste').onclick=async()=>{try{input.value=await navigator.clipboard.readText();refresh()}catch{input.focus();msg('Paste directly into the field.')}};
el('copy').onclick=async()=>{try{let text=checked().join('\n');if(!navigator.clipboard)throw Error('Select the text and copy it manually.');await navigator.clipboard.writeText(text);msg('Links copied.')}catch(e){msg(e.message)}};
el('share').onclick=async()=>{try{let text=checked().join('\n');if(!navigator.share)return msg('Sharing is unavailable in this browser. Use Copy links.');await navigator.share({text});msg('Links passed to the share menu.')}catch(e){msg(e.name==='AbortError'?'Sharing cancelled.':e.message)}};
function save(blob,name){
 const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=name;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),30000);
 msg('Sent to your browser. Check Downloads.');
}
el('save').onclick=async()=>{
 const button=el('save'),controller=new AbortController(),timer=setTimeout(()=>controller.abort(),60000);
 try{
 const list=checked();if(list.length!==1)return msg('For multiple links, use Share links.');
 const u=new URL(list[0]);if(/(^|\.)(youtube\.com|youtu\.be|instagram\.com|facebook\.com)$/i.test(u.hostname))return msg('This is a page link. Use Share links and select FlowSave on Android.');
 button.disabled=true;msg('Connecting to file host…');
 const res=await fetch(u,{credentials:'omit',signal:controller.signal,referrerPolicy:'no-referrer'});
 const type=(res.headers.get('content-type')||'').split(';')[0].toLowerCase();
 if(!res.ok||!res.body||!/^(audio|video)\//.test(type))return msg('No accessible audio or video file found. Check the direct link.');
 const reader=res.body.getReader(),chunks=[];let size=0;
 while(true){const {done,value}=await reader.read();if(done)break;size+=value.length;if(size>67108864)return msg('This file exceeds the 64 MB browser limit.');chunks.push(value);msg('Receiving '+(size/1048576).toFixed(1)+' MB');}
 if(!size)return msg('The file was empty.');
 const ext=({'audio/mpeg':'mp3','audio/mp4':'m4a','video/mp4':'mp4','audio/ogg':'ogg','video/webm':'webm','audio/wav':'wav','audio/webm':'webm','video/quicktime':'mov','audio/flac':'flac'})[type]||'bin';
 save(new Blob(chunks,{type}),'FlowSave-'+Date.now()+'.'+ext);
 }catch(e){msg(e.name==='AbortError'?'Transfer timed out.':e instanceof TypeError?'The host blocked browser access or the network failed. Try Share links.':e.message)}
 finally{clearTimeout(timer);controller.abort();button.disabled=false}
};
el('demo').onclick=()=>{
 const rate=22050,n=rate*2,a=new DataView(new ArrayBuffer(44+n*2));
 function word(i,s){[...s].forEach((v,j)=>a.setUint8(i+j,v.charCodeAt(0)))}
 word(0,'RIFF');word(8,'WAVEfmt ');word(36,'data');
 for(const [i,v] of [[4,36+n*2],[16,16],[24,rate],[28,rate*2],[40,n*2]])a.setUint32(i,v,true);
 for(const [i,v] of [[20,1],[22,1],[32,2],[34,16]])a.setUint16(i,v,true);
 for(let i=0;i<n;i++){let t=i/rate,v=0;[440,554.37,659.25,880].forEach((f,j)=>{let x=t-.2*j;if(x>0)v+=Math.sin(2*Math.PI*f*x)*Math.exp(-5*x)*Math.min(1,100*x)});a.setInt16(44+2*i,v*9500*Math.min(1,(2-t)*10),true)}
 save(new Blob([a],{type:'audio/wav'}),'FlowSave-chime.wav')
};
const ctx=document.querySelector('canvas').getContext('2d');
for(let i=0;i<112;i++){
 const t=i*Math.PI/56;ctx.beginPath();
 for(let j=0;j<=64;j++){
 const a=j*Math.PI/32,r=166+67*Math.cos(a)+25*Math.sin(3*t),x=r*Math.cos(t),y=r*Math.sin(t),z=70*Math.sin(a)+55*Math.cos(3*t);
 ctx.lineTo(310+x*.88+y*.46,240-x*.4+y*.63+z*.8)
 }
 ctx.strokeStyle='hsla('+(147+23*Math.cos(t))+',100%,67%,'+(.56+.34*Math.cos(t))+')';ctx.lineWidth=1.6;ctx.stroke()
}
