from pathlib import Path
import os
from playwright.sync_api import sync_playwright
base = Path(__file__).resolve().parents[1]
js = (base/'browser/hide.js').read_text(encoding='utf-8')
css = (base/'browser/hide.css').read_text(encoding='utf-8')
title = 'Поблагодарите продавца'
def card(id, prefix='rpProduct_', label=title):
    return f'<div id="{id}" class="{prefix}outer"><div class="{prefix}head"><div><span>{label}</span></div><button><svg></svg></button></div><div class="{prefix}body">Важно ваше мнение' + '<svg></svg>'*5 + '</div></div>'
with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'), headless=True, args=['--no-sandbox','--disable-dev-shm-usage','--disable-background-networking'])
    page = browser.new_page()
    page.set_content('<meta charset="utf-8"><main>'+card('original')+card('other',label='Оставьте отзыв')+'<article><h2>'+title+'</h2></article><div id="dynamic"></div></main>')
    page.add_style_tag(content=css)
    page.add_script_tag(content=js)
    assert not page.locator('#original').is_visible()
    assert page.locator('#other').is_visible()
    assert page.locator('article').is_visible()
    page.locator('#dynamic').evaluate('(el, html) => el.innerHTML=html',card('renamed','rpProduct_new')+card('fallback','random')+card('reused')+card('different','random','Оцените покупку'))
    for id in ['renamed','fallback','reused']:
        page.locator('#'+id).wait_for(state='hidden')
    assert page.locator('#different').is_visible()
    page.locator('#reused span').evaluate("(el) => el.textContent='Оцените покупку'")
    page.locator('#reused').wait_for(state='visible')
    page.locator('main').evaluate('(el, html) => el.insertAdjacentHTML("beforeend",html)','<div id="progressive" class="rpProduct_q"><div class="rpProduct_h"><div><span>'+title+'</span></div><button></button></div></div>')
    assert page.locator('#progressive').is_visible()
    page.locator('#progressive').evaluate('(el) => el.insertAdjacentHTML("beforeend",\'<div class="rpProduct_content">Product</div>\')')
    page.locator('#progressive').wait_for(state='hidden')
    print('PASS: original, normal review, heading, changed suffix, changed prefix, other rating, reuse, partial markup')
    browser.close()
