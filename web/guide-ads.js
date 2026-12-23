(() => {
  'use strict';
  const el = id => document.getElementById(id);
  const ads = {
    '/': ['12531434','https://nap5k.com/tag.min.js'],
    '/index.html': ['12531434','https://nap5k.com/tag.min.js'],
    '/saved.html': ['12531435','https://n6wxm.com/vignette.min.js']
  };
  const zone = ads[location.pathname];
  if (!zone || location.origin !== 'https://flowsave-web-gilt.vercel.app' || window.top !== window.self || navigator.globalPrivacyControl === true) return;
  const consent = 'fs-guide-ads-48';
  const stamp = 'fs-last-' + zone[0];
  const read = key => {try {return localStorage.getItem(key);} catch (_) {return null;}};
  const write = (key,value) => {try {localStorage.setItem(key,value);} catch (_) {}};
  let loaded = false;
  function show() {
    if (loaded || read(consent)!=='yes' || document.visibilityState!=='visible' || Date.now()-Number(read(stamp)) < 1800000) return;
    loaded = true;
    const script = document.createElement('script');
    script.dataset.zone = zone[0];
    script.src = zone[1];
    script.async = true;
    script.onload = () => write(stamp, String(Date.now()));
    document.head.appendChild(script);
  }
  el('settings').hidden = false;
  el('choice').hidden = ['yes','no'].includes(read(consent));
  el('settings').onclick = () => { el('choice').hidden=false; el('choice').scrollIntoView({block:'center'}); };
  el('deny').onclick = () => { write(consent,'no'); el('choice').hidden=true; if(loaded)location.reload(); };
  el('accept').onclick = () => { write(consent,'yes'); el('choice').hidden=true; show(); };
  window.addEventListener('storage',event=>{if(loaded && (!event.key || event.key===consent) && read(consent)!=='yes')location.reload();});
  window.addEventListener('pageshow',event=>{if(event.persisted && loaded && read(consent)!=='yes')location.reload();});
  document.addEventListener('visibilitychange',show);
  show();
})();
