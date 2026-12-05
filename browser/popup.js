'use strict';
const el=id=>document.getElementById(id);
const toggle=el('enabled'),status=el('status');
let revision=0;
function show(s,on=false){status.textContent=s;status.classList.toggle('on',on);}
async function refresh(){
  const rev=++revision;
  try{
    const {enabled=true,total=0}=await chrome.storage.local.get({enabled:true,total:0});
    if(rev!==revision)return;
    toggle.checked=enabled!==false;toggle.disabled=false;
    el('total').textContent=Number.isSafeInteger(total)&&total>=0?total.toLocaleString('ru-RU'):'0';
    const [tab]=await chrome.tabs.query({active:true,currentWindow:true});
    let page=null;
    try{if(tab?.id!==undefined)page=await chrome.tabs.sendMessage(tab.id,{type:'ozonclean:getPage'});}catch{}
    if(rev!==revision)return;
    el('current').textContent=page?.initialized?String(page.current):'–';
    if(!toggle.checked)show('Фильтр выключен. Карточка снова видна.');
    else if(page?.initialized)show('Фильтр включен и работает на этой странице.',true);
    else show('Фильтр включен. Откройте или обновите страницу Ozon.');
  }catch{show('Не удалось получить состояние. Откройте панель снова.');toggle.disabled=true;}
}
toggle.addEventListener('change',async()=>{
  toggle.disabled=true;
  try{await chrome.storage.local.set({enabled:toggle.checked});}finally{await refresh();}
});
el('reset').addEventListener('click',async()=>{if(confirm('Обнулить общий счетчик скрытых карточек?')){await chrome.runtime.sendMessage({type:'ozonclean:resetTotal'});await refresh();}});
chrome.storage.onChanged.addListener((changes,area)=>{if(area==='local'&&(changes.enabled||changes.total))refresh();});
el('version').textContent='Версия '+chrome.runtime.getManifest().version;
refresh();setInterval(refresh,1000);
