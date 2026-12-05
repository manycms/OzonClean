'use strict';
// Store only a global integer and the on/off preference. Never store URLs or page content.
let queue = Promise.resolve();
const isOzon = value => { try { const u=new URL(value);return u.protocol==='https:'&&(u.hostname==='ozon.ru'||u.hostname.endsWith('.ozon.ru')); } catch {return false;} };
chrome.runtime.onMessage.addListener((m,sender,reply)=>{
  if (m?.type==='ozonclean:state' && Number.isInteger(sender.tab?.id) && sender.frameId===0 && isOzon(sender.url)) {
    const current=Number.isSafeInteger(m.current)?Math.max(0,Math.min(999,m.current)):0;
    const added=Number.isSafeInteger(m.added)?Math.max(0,Math.min(999,m.added)):0;
    const enabled=m.enabled===true;
    queue=queue.catch(()=>{}).then(async()=>{
      if (added && enabled) {
        const {total=0}=await chrome.storage.local.get({total:0});
        const old=Number.isSafeInteger(total)&&total>=0?total:0;
        await chrome.storage.local.set({total:Math.min(Number.MAX_SAFE_INTEGER,old+added)});
      }
      const tabId=sender.tab.id;
      await chrome.action.setBadgeBackgroundColor({tabId,color:enabled?'#1656E8':'#687582'}).catch(()=>{});
      await chrome.action.setBadgeText({tabId,text:enabled?(current?String(current):''):'OFF'}).catch(()=>{});
    });
    queue.then(()=>reply({ok:true}),()=>reply({ok:false}));return true;
  }
  if (m?.type==='ozonclean:resetTotal' && !sender.tab && sender.id===chrome.runtime.id ||
      m?.type==='ozonclean:resetTotal' && sender.id===chrome.runtime.id && sender.url===chrome.runtime.getURL('popup.html')) {
    queue=queue.catch(()=>{}).then(()=>chrome.storage.local.set({total:0}));
    queue.then(()=>reply({ok:true}),()=>reply({ok:false}));return true;
  }
});
