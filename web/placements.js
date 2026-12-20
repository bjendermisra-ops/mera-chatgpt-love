(() => {
  'use strict';
  const choice = document.querySelector('#choice');
  const key = 'fs-ad-consent-v1';
  const live = location.origin === 'https://flowsave-web-gilt.vercel.app' && window.top === window.self;
  const zones = {
    '/': ['12531434', 'https://nap5k.com/tag.min.js'],
    '/index.html': ['12531434', 'https://nap5k.com/tag.min.js'],
    '/saved.html': ['12531435', 'https://n6wxm.com/vignette.min.js']
  };
  const zone = zones[location.pathname];
  let loaded = false;
  function read() {
    try { return localStorage.getItem(key); } catch (_) { return null; }
  }
  function load() {
    if (!live || !zone || loaded || document.visibilityState !== 'visible' || navigator.globalPrivacyControl === true) return;
    if (document.querySelector('script[data-zone="'+zone[0]+'"]')) return;
    loaded = true;
    const tag = document.createElement('script');
    tag.dataset.zone = zone[0];
    tag.src = zone[1];
    tag.async = true;
    document.head.appendChild(tag);
  }
  let allowed = read() === 'yes';
  function choose(value) {
    allowed = value === 'yes';
    try { localStorage.setItem(key, value); } catch (_) {}
    choice.hidden = true;
    if (allowed) load();
    else if (loaded) location.reload();
  }
  if (!live || !zone || navigator.globalPrivacyControl === true) return;
  const settings = document.querySelector('#settings');
  settings.hidden = false;
  settings.onclick = () => {choice.hidden=false;choice.scrollIntoView({block:'center'});document.querySelector('#deny').focus({preventScroll:true});};
  document.querySelector('#accept').onclick = () => choose('yes');
  document.querySelector('#deny').onclick = () => choose('no');
  choice.hidden = ['yes','no'].includes(read());
  document.addEventListener('visibilitychange', () => { if (allowed) load(); });
  window.addEventListener('storage', e => { if (e.key === key && e.newValue !== 'yes') {allowed=false;if(loaded)location.reload();} });
  window.addEventListener('pageshow', e => {if(e.persisted && loaded && read() !== 'yes')location.reload();});
  if (allowed) load();
})();
