from pathlib import Path
import tempfile
from playwright.sync_api import sync_playwright
base=Path(__file__).resolve().parents[1]
extension=str(base/'browser')
html="""<!doctype html><meta charset="utf-8"><main><div id="shell" style="min-height:180px"><div class="rpProduct_a"><div class="rpProduct_h"><div><span>Поблагодарите продавца</span></div><button></button></div><div class="rpProduct_b">Товар</div></div></div><div id="other">Другой блок</div></main>"""
with tempfile.TemporaryDirectory() as profile, sync_playwright() as pw:
    ctx=pw.chromium.launch_persistent_context(profile,channel='chromium',headless=True,args=['--disable-extensions-except='+extension,'--load-extension='+extension,'--no-sandbox'])
    try:
        worker=ctx.service_workers[0] if ctx.service_workers else ctx.wait_for_event('serviceworker',timeout=20000)
        ext_id=worker.url.split('/')[2]
        ctx.route('https://www.ozon.ru/**',lambda route:route.fulfill(status=200,content_type='text/html; charset=utf-8',body=html))
        page=ctx.new_page()
        page.goto('https://www.ozon.ru/test-ozonclean')
        page.locator('#shell').wait_for(state='hidden')
        assert page.locator('#other').is_visible()
        popup=ctx.new_page()
        popup.goto('chrome-extension://'+ext_id+'/popup.html')
        popup.wait_for_function("document.querySelector('#enabled').checked && !document.querySelector('#enabled').disabled")
        popup.wait_for_function("document.querySelector('#total').textContent==='1'")
        popup.locator('#enabled').uncheck()
        page.locator('#shell').wait_for(state='visible')
        assert page.locator('#other').is_visible()
        popup.locator('#enabled').check()
        page.locator('#shell').wait_for(state='hidden')
        popup.wait_for_function("document.querySelector('#total').textContent==='1'")
        page.reload()
        page.locator('#shell').wait_for(state='hidden')
        popup.wait_for_function("document.querySelector('#total').textContent==='2'")
        popup.on('dialog',lambda dialog:dialog.accept())
        popup.locator('#reset').click()
        popup.wait_for_function("document.querySelector('#total').textContent==='0'")
        popup.locator('#enabled').uncheck()
        page.reload()
        page.locator('#shell').wait_for(state='visible')
        assert page.locator('#other').is_visible()
        print('PASS: real extension, popup toggle, no duplicate count, reload persistence, reset, disabled reload')
    finally:
        ctx.close()
