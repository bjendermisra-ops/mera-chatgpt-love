const assert=require('node:assert/strict');
const config=require('./web/api/home-config'), placement=require('./web/api/home-placement');
const host='flowsave-web-gilt.vercel.app';
function run(handler,country,format,domain=host){
 let body;
 handler({headers:{host:domain,'x-vercel-ip-country':country},method:'GET',query:{format}}, {setHeader(){},end(t){body=t}});
 return body;
}
process.env.FLOWSAVE_HOME_ADS='off';
process.env.VERCEL_ENV='production';
assert.equal(run(config,'IN'),'off');assert.equal(run(placement,'IN','push'),'');
process.env.FLOWSAVE_HOME_ADS='approved';
process.env.HOME_ADS_REVIEWED_AUTO_REGIONS='IN,FR';
assert.equal(run(config,'IN'),'auto');assert.equal(run(config,'FR'),'ask');assert.equal(run(config,''),'ask');
assert.equal(run(config,'IN',null,'example.org'),'off');
assert.match(run(placement,'IN','push'),/12531434/);
assert.match(run(placement,'IN','vignette'),/12531435/);
assert.equal(run(placement,'IN','bad'),'');
process.env.VERCEL_ENV='preview';assert.equal(run(placement,'IN','push'),'');
console.log('10 assertions passed, no live ad requests');
