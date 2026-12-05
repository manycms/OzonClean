(() => {
  'use strict';
  const TITLE = '\u041f\u043e\u0431\u043b\u0430\u0433\u043e\u0434\u0430\u0440\u0438\u0442\u0435 \u043f\u0440\u043e\u0434\u0430\u0432\u0446\u0430';
  const BADGE = '\u0412\u0430\u0436\u043d\u043e \u0432\u0430\u0448\u0435 \u043c\u043d\u0435\u043d\u0438\u0435';
  const MARK = 'data-ozon-clean-thanks';
  const KNOWN = 'div[class*="rpProduct_"]';
  const HEADINGS = 'span,h1,h2,h3,h4,h5,h6,[role="heading"],div[class*="Headline"]';
  const BUTTONS = 'button,[role="button"]';
  const cards = new Set();
  const counted = new WeakSet();
  const api = typeof chrome !== 'undefined' && chrome.runtime?.id && chrome.storage?.local ? chrome : null;
  let enabled = !api, initialized = !api, lastReported = -1, lastEnabled;
  let pageTotal = 0;
  function report(added=0) {
    if (!api || !initialized) return;
    const current = enabled ? cards.size : 0;
    if (!added && current === lastReported && enabled === lastEnabled) return;
    lastReported = current; lastEnabled = enabled;
    api.runtime.sendMessage({type:'ozonclean:state',current,added,enabled}).catch(()=>{});
  }
  const hiddenTargets = new Set();
  const BOUNDARY = 'html,body,main,header,footer,nav,aside,[role="main"],[role="navigation"],[role="banner"],[role="contentinfo"],#app,#root,#__nuxt,#__next,#__app,#layout';
  const INERT = 'script,style,template,link,meta,noscript';
  const INTERACTIVE = 'a,button,input,textarea,select,iframe,video,audio,[role="button"],[tabindex],[contenteditable],[data-widget]';
  const normalize = s => String(s || '').replace(/\s+/gu, ' ').trim();
  const isExactTitle = el => normalize(el.textContent) === TITLE;
  const isPrefixed = el => [...el.classList].some(c => c.startsWith('rpProduct_'));
  function findCard(title) {
    if (!isExactTitle(title)) return null;
    // The supplied markup has title -> label div -> header row -> card.
    // The class suffixes are intentionally not hard-coded.
    let row = title;
    for (let depth = 0; row && depth < 5; depth++, row = row.parentElement) {
      if (!row.matches('div,header,section')) continue;
      if (!row.querySelector(BUTTONS)) continue;
      // A header must have the title and a separate control, not the entire card.
      if (!isExactTitle(row)) {
        const stripped = normalize(row.textContent);
        if (!new RegExp('^' + TITLE + '\\s*(?:[xX\\u00d7\\u2715\\u2716]|\\u0417\\u0430\\u043a\\u0440\\u044b\\u0442\\u044c)?$','u').test(stripped)) continue;
      }
      const button = [...row.querySelectorAll(BUTTONS)].find(b => !b.contains(title));
      if (!button) continue;
      const card = row.parentElement;
      if (!card || !card.matches('div,section,article') || card.children.length < 2) continue;
      const bodies = [...card.children].filter(c => c !== row);
      // Prefer the known widget family; if classes are renamed, require both the
      // exact badge and the rating icon pattern inside its sibling content.
      const knownStructure = isPrefixed(card) && isPrefixed(row)
        && bodies.some(isPrefixed);
      const fallbackStructure = bodies.some(body => normalize(body.textContent).includes(BADGE)
        && body.querySelectorAll('svg').length >= 5);
      if (knownStructure || fallbackStructure) return card;
    }
    return null;
  }
  // Only climb a chain of exclusive wrappers. Do not hide a shared list,
  // page landmark, or an adjacent widget, even if it is currently invisible.
  function isInertSibling(node) {
    if (node.nodeType === 8) return true;
    if (node.nodeType === 3) return !normalize(node.textContent);
    if (node.nodeType !== 1) return false;
    if (node.matches(INERT)) return true;
    // Explicitly decorative, empty siblings may be framework placeholders.
    return node.getAttribute('aria-hidden') === 'true'
      && !normalize(node.textContent) && !node.id
      && !node.matches(INTERACTIVE) && !node.querySelector(INTERACTIVE);
  }
  function findShell(card) {
    let target = card;
    for (let depth = 0; depth < 10; depth++) {
      const parent = target.parentElement;
      if (!parent || !parent.matches('div,section,article,li,span,dialog')
          || parent.matches(BOUNDARY)) break;
      if ([...parent.childNodes].some(node => node !== target && !isInertSibling(node))) break;
      target = parent;
    }
    return target;
  }
  function mark(title) {
    const card = findCard(title);
    if (card) cards.add(card);
  }
  function reconcile() {
    if (!enabled) return;
    let added=0;
    const targets = new Set();
    for (const card of cards) {
      if (!card.isConnected || ![...card.querySelectorAll(HEADINGS)].some(t => findCard(t) === card)) {
        cards.delete(card);
        continue;
      }
      targets.add(findShell(card));
      if (!counted.has(card)) { counted.add(card); added++; pageTotal++; }
    }
    // Restore a former shell if a neighboring element is inserted into it,
    // or if the SPA reuses it for other content. Mark only the new target.
    for (const target of hiddenTargets) {
      if (!targets.has(target)) {
        target.removeAttribute(MARK);
        hiddenTargets.delete(target);
      }
    }
    for (const target of targets) {
      if (!hiddenTargets.has(target)) {
        target.setAttribute(MARK, '1');
        hiddenTargets.add(target);
      }
    }
    report(added);
  }
  function scan(root) {
    if (!root || !root.querySelectorAll) return;
    if (root.nodeType === 1 && root.matches(HEADINGS)) mark(root);
    for (const title of root.querySelectorAll(HEADINGS)) mark(title);
  }
  const pending = new Set();
  let scheduled = false;
  function queue(node) {
    if (node && node.nodeType === 3) node = node.parentElement;
    if (!node || !node.querySelectorAll) return;
    // Rescan the widget, even when title or its siblings are loaded separately.
    const card = node.closest?.(KNOWN);
    let root = card || node;
    if (card) {
      for (let i = 0; i < 3 && root.parentElement?.matches(KNOWN); i++) root = root.parentElement;
    } else {
      for (let i = 0; i < 3 && root.parentElement && !root.parentElement.matches('body,html'); i++) root = root.parentElement;
    }
    pending.add(root);
  }
  function flush() {
    scheduled = false;
    if (!enabled) { pending.clear(); return; }
    const roots = [...pending]; pending.clear();
    for (const root of roots) {
      if (root !== document && !root.isConnected) continue;
      if (roots.some(other => other !== root && other.contains(root))) continue;
      scan(root);
    }
    reconcile();
  }
  const observer = new MutationObserver(records => {
    if (!enabled) return;
    for (const record of records) {
      if (record.type === 'childList') {
        queue(record.target);
        for (const node of record.addedNodes) queue(node);
      } else queue(record.target);
    }
    if (!scheduled) { scheduled = true; queueMicrotask(flush); }
  });
  observer.observe(document, {subtree:true, childList:true, characterData:true, attributes:true,
    attributeFilter:['class','role','aria-label','title','id','aria-hidden','data-widget','tabindex','contenteditable']});
  function setEnabled(value) {
    const next = value !== false;
    if (initialized && next === enabled) return;
    initialized = true; enabled = next;
    if (enabled) { scan(document); reconcile(); }
    else {
      for (const target of hiddenTargets) target.removeAttribute(MARK);
      hiddenTargets.clear(); cards.clear(); pending.clear(); report();
    }
  }
  if (api) {
    let changed = false;
    api.storage.onChanged.addListener((changes,area)=>{
      if (area==='local' && changes.enabled) { changed=true; setEnabled(changes.enabled.newValue); }
    });
    api.runtime.onMessage.addListener((message,sender,reply)=>{
      if (message?.type==='ozonclean:getPage') reply({enabled,initialized,current:enabled?cards.size:0,pageTotal});
    });
    api.storage.local.get({enabled:true}).then(data=>{if(!changed)setEnabled(data.enabled);})
      .catch(()=>{if(!changed)setEnabled(true);});
  } else { scan(document); reconcile(); }
})();
