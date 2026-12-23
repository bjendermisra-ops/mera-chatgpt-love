// Set these only after confirming commercial hosting and mobile traffic approval.
module.exports = function config(req,res) {
  res.setHeader('Cache-Control','private, no-store');
  res.setHeader('Content-Type','text/plain; charset=utf-8');
  if(process.env.FLOWSAVE_HOME_ADS!=='approved'||process.env.VERCEL_ENV!=='production'||
     req.headers.host!=='flowsave-web-gilt.vercel.app'||req.method!=='GET')return res.end('off');
  const country = req.headers['x-vercel-ip-country'] || '';
  const allow=(process.env.HOME_ADS_REVIEWED_AUTO_REGIONS||'').split(',').map(v=>v.trim());
  const restricted='AT BE BG HR CY CZ DK EE FI FR DE GR HU IE IT LV LT LU MT NL PL PT RO SK SI ES SE NO IS LI GB CH'.split(' ');
  const auto=/^[A-Z]{2}$/.test(country)&&!restricted.includes(country)&&allow.includes(country);
  res.end(auto?'auto':'ask');
};
