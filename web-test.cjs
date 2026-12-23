const vm=require('node:vm'),assert=require('node:assert/strict'),fs=require('fs');
const code=fs.readFileSync(__dirname+'/web/guide-ads.js','utf8');
let now=1e10,data={},tags=[];
function visit(path='/',gpc=false,origin='https://flowsave-web-gilt.vercel.app'){
 const ids={},win={addEventListener(){}};
 const document={getElementById:id=>ids[id]??={},visibilityState:'visible',createElement:()=>({dataset:{}}),head:{appendChild(s){tags.push(s.dataset.zone);s.onload()}},addEventListener(){}};
 vm.runInNewContext(code,{Date:{now:()=>now},document,location:{pathname:path,origin},navigator:{globalPrivacyControl:gpc},window:win,localStorage:{getItem:k=>data[k]||null,setItem:(k,v)=>data[k]=v}});
 return ids;
}
let ui=visit();assert.equal(tags.length,0);ui.accept.onclick();ui.accept.onclick();visit('/saved.html');
assert.deepEqual(tags,['12531434']);now+=1800000;visit('/index.html');assert.deepEqual(tags,['12531434','12531435']);
now+=1800000;visit('/',true);visit('/tool');visit('/',false,'https://other.example');assert.equal(tags.length,2);
visit();assert.equal(tags[2],'12531434');visit().deny.onclick();now+=1800000;visit();assert.equal(tags.length,3);
console.log('PASS consent, duplicate, cooldown, rotation, origin, GPC, path, withdrawal');
