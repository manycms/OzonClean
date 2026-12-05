from pathlib import Path
import os
from playwright.sync_api import sync_playwright
base=Path(__file__).resolve().parents[1]
js=(base/'browser/hide.js').read_text(encoding='utf-8')
css=(base/'browser/hide.css').read_text(encoding='utf-8')
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'), headless=True, args=['--no-sandbox','--disable-dev-shm-usage','--disable-background-networking'], timeout=10000)
    page=browser.new_page()
    page.set_content('''<!doctype html><meta charset="utf-8"><style>
    body{margin:0}.shell{box-sizing:border-box;min-height:208px;border:1px solid #ddd;border-radius:24px;padding:20px;background:white}.item{height:40px}.layout{display:flex;flex-direction:column;gap:12px}.inner{min-height:160px}
    </style><div id="app"><main id="main" class="layout"><div id="before" class="item">Before</div><div id="shell" class="shell"><div class="inner" data-widget="reviewPrompt"><!-- vue --><div aria-hidden="true"></div><div id="card" class="rpProduct_a7k"><div class="rpProduct_k7a"><div><span>Поблагодарите продавца</span></div><button><svg></svg></button></div><div class="rpProduct_ka7">Product</div></div></div></div><div id="after" class="item">After</div></main></div>''')
    page.add_style_tag(content=css)
    page.add_script_tag(content=js)
    def run(code): return page.evaluate(code)
    def wait(code): page.wait_for_function(code,timeout=3000)
    mark='data-ozon-clean-thanks'
    wait(f"document.querySelector('#shell').getAttribute('{mark}') === '1'")
    assert run("document.querySelector('#shell').getBoundingClientRect().height") == 0
    assert run("document.querySelector('#after').getBoundingClientRect().top - document.querySelector('#before').getBoundingClientRect().bottom") == 12
    assert run("getComputedStyle(document.querySelector('#app')).display") != 'none'
    print('PASS: outer shell and fixed min-height removed')
    run("document.querySelector('#shell').insertAdjacentHTML('beforeend','<div id=neighbor data-widget=orders>Orders</div>')")
    wait(f"!document.querySelector('#shell').hasAttribute('{mark}') && document.querySelector('.inner').hasAttribute('{mark}')")
    assert page.locator('#neighbor').is_visible()
    print('PASS: unrelated late sibling restores outer shell')
    run("document.querySelector('#neighbor').remove()")
    wait(f"document.querySelector('#shell').hasAttribute('{mark}')")
    print('PASS: shell collapses again')
    run("document.querySelector('#card span').textContent='Оцените покупку'")
    wait(f"!document.querySelector('#shell').hasAttribute('{mark}')")
    assert page.locator('#card').is_visible()
    print('PASS: reused shell restored')
    run("document.querySelector('#card span').textContent='Поблагодарите продавца'")
    wait(f"document.querySelector('#shell').hasAttribute('{mark}')")
    run("document.querySelector('#main').insertAdjacentHTML('beforeend','<section id=shared><div id=sharedInner class=shell></div><div id=orders2 hidden>Other orders</div></section>');document.querySelector('#sharedInner').append(document.querySelector('#card').cloneNode(true));document.querySelector('#sharedInner > div').id='card2'")
    wait(f"document.querySelector('#sharedInner').hasAttribute('{mark}')")
    assert not run(f"document.querySelector('#shared').hasAttribute('{mark}')")
    run("document.querySelector('#orders2').hidden=false")
    assert page.locator('#orders2').is_visible()
    print('PASS: unrelated hidden widget preserved')
    run("document.querySelector('#main').innerHTML='<div id=last class=shell><div class=rpProduct_a><div class=rpProduct_b><div><span>Поблагодарите продавца</span></div><button></button></div><div class=rpProduct_c>Product</div></div></div>'")
    wait(f"document.querySelector('#last').hasAttribute('{mark}')")
    assert not run(f"document.querySelector('#main').hasAttribute('{mark}')")
    assert not run(f"document.querySelector('#app').hasAttribute('{mark}')")
    print('PASS: page landmark and application root preserved')
    browser.close()
