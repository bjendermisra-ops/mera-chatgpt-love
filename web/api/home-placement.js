// The app only requests this endpoint after a Home-specific choice.
module.exports = function home(req,res) {
  res.setHeader('Cache-Control','private, no-store');
  res.setHeader('Referrer-Policy','no-referrer');
  res.setHeader('Content-Type','text/html; charset=utf-8');
  res.setHeader('X-Content-Type-Options','nosniff');
  res.setHeader('X-Frame-Options','DENY');
  const live = process.env.FLOWSAVE_HOME_ADS === 'approved' &&
    process.env.VERCEL_ENV === 'production' &&
    req.headers.host === 'flowsave-web-gilt.vercel.app';
  const vignette = req.query.format === 'vignette';
  if (!live || req.method !== 'GET' || (!vignette && req.query.format !== 'push')) {
    res.statusCode=404; return res.end('');
  }
  const id = vignette ? '12531435' : '12531434';
  const url = vignette ? 'https://n6wxm.com/vignette.min.js' : 'https://nap5k.com/tag.min.js';
  res.end(`<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
<style>:root{color-scheme:light dark}body{font:15px system-ui;margin:18px;line-height:1.45}</style>
<script>
if (window.self===window.top && navigator.globalPrivacyControl!==true) {
 const tag=document.createElement('script');
 tag.dataset.zone='${id}';tag.src='${url}';tag.async=true;
 tag.onerror=()=>{document.title='Unavailable'};
 document.head.appendChild(tag);
}
</script></head><body><strong>FlowSave tip</strong><p>Use Share from another app and select FlowSave to skip copying a link.</p></body></html>`);
};
