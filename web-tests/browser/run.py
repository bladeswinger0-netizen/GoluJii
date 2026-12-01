"""Browser integration and Shorts Zero regression tests.

    python3 web-tests/browser/run.py          (needs Python Playwright with Chromium)

The bundled web app is served at the same address the Android app uses, so its Content Security
Policy applies. YouTube's API, player and player script are stand-ins: nothing here proves
behaviour against the real YouTube.
"""
import json, mimetypes, os, pathlib
from urllib.parse import urlparse, parse_qs
from playwright.sync_api import sync_playwright

mimetypes.add_type('font/woff', '.woff')
WWW = pathlib.Path(__file__).resolve().parents[2] / 'app/src/main/assets/www'
APP_ORIGIN = os.environ.get('APP_ORIGIN', 'https://com.yadavjii.vidplus').rstrip('/')
BASE = APP_ORIGIN + '/assets/www/index.html'
fails, total = [], 0
def check(name, ok):
    global total; total += 1
    print(('PASS ' if ok else 'FAIL ') + name)
    if not ok: fails.append(name)

def vid(n): return ('video' + str(n)).ljust(11, 'x')
def item(n, dur='PT10M', w=640, h=360, title=None, date='2026-01-01T00:00:00Z'):
    return {'id': vid(n), 'snippet': {'title': title or f'<img src=x onerror="window.hacked=1"> Video {n}', 'channelTitle': 'Mock', 'channelId': 'UCmock', 'publishedAt': date, 'thumbnails': {}},
            'contentDetails': {'duration': dur}, 'statistics': {'viewCount': '1500'}, 'player': {'embedWidth': str(w), 'embedHeight': str(h)}}
NORMAL = [item(1), item(2, 'PT30S', title='Tiny normal clip')]
SHORTS = [item(3, 'PT45S', 203, 360, 'VERTICAL SHORT'), item(4, 'PT2M', 360, 360, 'SQUARE SHORT')]
ALL = [NORMAL[0], SHORTS[0], NORMAL[1], SHORTS[1]]
requests = []

def api(route):
    u = urlparse(route.request.url); q = parse_qs(u.query); name = u.path.rsplit('/', 1)[1]
    requests.append((name, q))
    if q.get('key') == ['bad']:
        return route.fulfill(status=403, json={'error': {'errors': [{'reason': 'quotaExceeded'}], 'message': 'q'}})
    comment = lambda t: {'snippet': {'authorDisplayName': 'A', 'textDisplay': t, 'publishedAt': '2026-01-01T00:00:00Z'}}
    if name == 'videos':
        if q.get('videoCategoryId') == ['27']:
            return route.fulfill(status=404, json={'error': {'errors': [{'reason': 'videoChartNotFound'}], 'message': 'n'}})
        ids = q.get('id', [None])[0]
        body = {'items': [v for v in ALL if not ids or v['id'] in ids.split(',')]}
    elif name == 'search': body = {'items': [{'id': {'videoId': v['id']}} for v in ALL]}
    elif name == 'channels': body = {'items': [{'snippet': {'title': 'Mock', 'thumbnails': {}}, 'statistics': {'subscriberCount': '10'}, 'contentDetails': {'relatedPlaylists': {'uploads': 'UUmock'}}}]}
    elif name == 'playlistItems': body = {'items': [{'contentDetails': {'videoId': v['id']}} for v in ALL]}
    elif name == 'playlists': body = {'items': [{'id': i, 'snippet': {'title': t, 'channelTitle': 'Mock', 'thumbnails': {}}, 'contentDetails': {'itemCount': 4}} for i, t in [('PLnormal000001', 'Recipes'), ('PLshorts000001', 'Shorts')]]}
    elif name == 'comments': body = {'items': [comment('Reply one'), comment('Reply two')]}
    elif q.get('pageToken'): body = {'items': [{'id': 't2', 'snippet': {'topLevelComment': comment('Second page comment'), 'totalReplyCount': 0}}]}
    else: body = {'nextPageToken': 'p2', 'items': [{'id': 't1', 'snippet': {'topLevelComment': comment('I love #shorts youtube.com/shorts/abcdefghijk'), 'totalReplyCount': 2}}]}
    route.fulfill(json=body)

def asset(route):
    rel = urlparse(route.request.url).path.removeprefix('/assets/www/')
    f = (WWW / rel).resolve()
    if not f.is_relative_to(WWW) or not f.is_file(): return route.fulfill(status=404, body='')
    route.fulfill(body=f.read_bytes(), content_type=mimetypes.guess_type(f.name)[0] or 'application/octet-stream')

# Stand-in for the IFrame Player API: records calls and lets a test fire player events.
FAKE_PLAYER = '''window.fake={calls:[],state:1,time:200,url:null};
window.YT={Player:function(el,o){const id=new URL(el.src).pathname.split('/').pop();fake.url='https://www.youtube.com/watch?v='+id;fake.events=o.events;
return{getPlayerState:()=>fake.state,getCurrentTime:()=>fake.time,getDuration:()=>600,getVideoUrl:()=>fake.url,
pauseVideo:()=>fake.calls.push('pause'),stopVideo:()=>fake.calls.push('stop'),cueVideoById:v=>fake.calls.push('cue:'+v)}}};window.onYouTubeIframeAPIReady&&window.onYouTubeIframeAPIReady();'''

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH') or None)
    errors, blocked = [], []
    def open_page(width, height):
        context = browser.new_context(viewport={'width': width, 'height': height})
        context.route('**/*', lambda r: r.abort())      # nothing reaches the real network
        context.route(APP_ORIGIN + '/**', asset)
        context.route('https://www.googleapis.com/youtube/v3/**', api)
        context.route('https://www.youtube.com/embed/**', lambda r: r.fulfill(body='player', content_type='text/html'))
        context.route('https://www.youtube.com/iframe_api', lambda r: r.fulfill(body=FAKE_PLAYER, content_type='text/javascript'))
        page = context.new_page()
        page.on('pageerror', lambda e: errors.append(str(e)))
        page.on('console', lambda m: blocked.append(m.text) if 'Content Security Policy' in m.text else None)
        return page

    for label, size in [('phone', (390, 800)), ('desktop', (1366, 850))]:
        print(f'--- {label}')
        requests.clear()
        page = open_page(*size)
        def at(h, wait=350):
            page.goto(BASE + '#' + h); page.wait_for_timeout(wait)
        def text(): return page.inner_text('#view')
        def clean_of_shorts(): return 'VERTICAL SHORT' not in text() and 'SQUARE SHORT' not in text()
        fits = lambda: page.evaluate('document.documentElement.scrollWidth <= innerWidth')
        stored = lambda k: page.evaluate(f"JSON.parse(localStorage.getItem('yadavjiivid.v1')).{k}")
        count = lambda s: page.locator(s).count()

        # Privacy notice comes first
        at('home'); check('privacy notice shown before anything', 'Privacy notice' in text() and count('.card') == 0 and not page.locator('#nav').is_visible() and not page.locator('#q').is_visible())
        check('nothing requested before agreeing', not requests and fits())
        at('openshort-wwwwwwwwwww'); check('shared link waits for agreement', count('.player') == 0)
        page.click('[data-act=accept]'); page.wait_for_timeout(400)
        check('shared link opens after agreeing', count('.player iframe') == 1 and page.url.endswith('#watch-wwwwwwwwwww'))
        page.evaluate("Store.set('history', [])")

        # Visual design
        at('home'); check('bundled font loads', page.evaluate("document.fonts.ready.then(() => [...document.fonts].some(f => f.family.includes('DM Sans') && f.status === 'loaded'))"))
        check('home has a feature video with artwork', count('#feed.feature > .card:first-child .art svg') == 1)
        page.set_viewport_size({'width': 320, 'height': 640})
        for h in ['home', 'search-demo', 'watch-d1', 'channel-c1', 'subs', 'library', 'prefs']:
            at(h); check('no sideways scroll at 320 px: ' + h, fits())
        at('home'); check('every dock label fits at 320 px', page.evaluate("[...document.querySelectorAll('#nav span')].every(s => s.getBoundingClientRect().width <= s.parentElement.getBoundingClientRect().width)"))
        page.set_viewport_size({'width': size[0], 'height': size[1]})
        page.emulate_media(reduced_motion='reduce'); at('home'); check('reduced motion stops animation', page.evaluate("getComputedStyle(document.querySelector('#view > *')).animationName") == 'none'); page.emulate_media(reduced_motion='no-preference')

        # Demo mode (no key)
        at('home'); check('demo home lists samples', count('.card') == 12)
        check('no Shorts switch, tab or shelf', count('#shortsSwitch, #nav a[href="#shorts"], .shelf') == 0)
        for h in ['home', 'explore', 'library', 'prefs', 'subs', 'watch-d1', 'channel-c1', 'search-demo']:
            at(h); check('no sideways scroll: ' + h, fits())
        at('shorts'); check('Shorts feed route goes Home', page.url.endswith('#home') and count('.card') == 12)
        at('shorts-dQw4w9WgXcQ'); check('Shorts video route becomes a watch page', page.url.endswith('#watch-dQw4w9WgXcQ') and count('.player iframe') == 1)
        page.fill('#q', 'see https://youtube.com/shorts/zzzzzzzzzzz?feature=share'); page.press('#q', 'Enter'); page.wait_for_timeout(300)
        check('pasted Shorts link opens as a normal watch page', page.url.endswith('#watch-zzzzzzzzzzz') and 'embed/zzzzzzzzzzz' in page.get_attribute('.player iframe', 'src'))
        box = page.locator('.player').bounding_box(); check('player keeps 16:9 and 200 px minimum', abs(box['width'] / box['height'] - 16 / 9) < .03 and box['height'] >= 200)
        fs = page.locator('[data-act=fullscreen]').bounding_box(); check('nothing of ours sits on the player', fs['y'] >= box['y'] + box['height'])
        at('home'); page.locator('#q').focus(); page.fill('#q', 'tech'); page.locator('#searchSuggestions .suggestion').first.click(); page.wait_for_timeout(300)
        check('topic suggestion filters Home', page.locator('.chip[aria-pressed=true]').get_attribute('data-id') == 'Tech')
        at('search-demo'); page.select_option('[data-filter=length]', 'long'); page.wait_for_timeout(300); check('length filter', count('#results .card') == 4)
        page.select_option('[data-filter=length]', 'any'); page.wait_for_timeout(300); page.select_option('[data-filter=order]', 'viewCount'); page.wait_for_timeout(300)
        check('explicit sort beats personal ranking', 'Lo-fi' in page.locator('#results .title').first.inner_text())
        at('watch-d1'); page.click('[data-act=picker]'); page.fill('#listName', '<b>Mine</b>'); page.click('[data-act=newList]'); page.click('.actions [data-act=liked]'); page.click('.channel [data-act=sub]')
        at('library'); chip = page.locator('a.chip[href^="#playlist-"]'); check('playlist saved and escaped', chip.count() == 1 and '<b>Mine</b>' in chip.inner_text())
        chip.click(); page.wait_for_timeout(300); check('playlist page', count('.list .card') == 1 and fits())
        page.click('[data-act=unlist]'); page.wait_for_timeout(200); check('remove from playlist', count('.list .card') == 0)
        page.click('[data-act=dropList]'); page.click('[data-act=dropList]'); page.wait_for_timeout(300); check('delete playlist', count('a.chip[href^="#playlist-"]') == 0)
        at('subs'); check('followed channel feed', count('.card') >= 1)
        page.evaluate("Store.setPosition('d1', 120, 742)"); at('library'); at('watch-d1'); check('resume offered', '2:00' in page.inner_text('.resume'))
        page.click('[data-act=restart]'); page.wait_for_timeout(200); check('start over', count('.resume') == 0)
        page.evaluate("AppHost.pause()"); check('host can pause playback', page.get_attribute('.demo button', 'aria-label') == 'Play')

        at('library'); check('saved videos keep no view counts', all('views' not in v for v in stored('history') + stored('liked')))

        # Saved details older than 30 days
        page.evaluate("Store.set('later', [{id:'staleid0001', title:'STALE TITLE', at:1}])"); page.reload(); page.wait_for_timeout(500)
        at('library'); check('old saved details are deleted on launch', 'STALE TITLE' not in text() and 'Saved video' in text())

        # Review regressions
        at('home'); page.fill('#q', 'youtube.com/shorts/yyyyyyyyyyy'); page.press('#q', 'Enter'); page.wait_for_timeout(300)
        check('keyless Shorts link plays but is not saved', count('.player iframe') == 1 and 'yyyyyyyyyyy' not in json.dumps(stored('history')))
        page.wait_for_timeout(400); page.evaluate("window.fake && (fake.calls.length = 0); Object.defineProperty(document, 'hidden', {configurable:true, get:()=>true}); fake.events.onStateChange({data:1})")
        check('playback that starts while hidden is paused', 'pause' in page.evaluate('fake.calls'))
        page.evaluate("delete document.hidden")

        # Old saved data containing Shorts
        page.evaluate("""Store.set('history', [{id:'oldshort001', title:'OLD SHORT', isShort:true}, {id:'oldshort002', title:'TAGGED #shorts', seconds:30}, {id:'oldnormal01', title:'Old normal', seconds:20}])""")
        at('library'); check('saved Shorts hidden, saved short-duration video kept', 'OLD SHORT' not in text() and 'TAGGED' not in text() and 'Old normal' in text())
        at('watch-oldshort001'); check('saved Short cannot be reopened from a route', count('.player') == 0 and 'Shorts Zero' in text())

        # DOM guard
        page.evaluate("""() => { const v = document.querySelector('#view'); const d = document.createElement('div'); d.id = 'inject';
          d.innerHTML = '<div data-short="true" id="flag">x</div><a id="a" href="https://youtube.com/shorts/dQw4w9WgXcQ">a</a><a id="b" href="https://youtube.com/shorts">b</a><a id="c" href="#shorts">c</a><a id="d" href="https://youtube.com/watch?v=dQw4w9WgXcQ">d</a><div id="comments-more">More comments</div>'; v.append(d); }""")
        page.wait_for_timeout(200)
        check('guard removes flagged nodes and Shorts routes', count('#flag, #c') == 0)
        check('guard rewrites Shorts links', page.get_attribute('#a', 'href') == 'https://www.youtube.com/watch?v=dQw4w9WgXcQ' and page.get_attribute('#b', 'href') is None)
        check('guard leaves other content alone', count('#d, #comments-more') == 2 and page.get_attribute('#d', 'href').endswith('watch?v=dQw4w9WgXcQ'))
        page.evaluate("document.querySelector('#d').setAttribute('href','https://m.youtube.com/shorts/dQw4w9WgXcQ')"); page.wait_for_timeout(200)
        check('guard sees later attribute changes', '/watch?v=' in page.get_attribute('#d', 'href'))
        n = page.evaluate("""() => new Promise(done => { let n = 0; const o = new MutationObserver(r => n += r.length); o.observe(document.querySelector('#view'), {subtree:true, childList:true, attributes:true}); ShortsZero.sweep(document.querySelector('#view')); setTimeout(() => { o.disconnect(); done(n); }, 200); })""")
        check('second sweep changes nothing', n == 0)

        # Live mode
        at('prefs'); page.fill('#apiKey', 'good'); page.click('[data-act=saveKey]'); page.wait_for_timeout(600)
        check('live home: Shorts out, tiny normal clip kept', clean_of_shorts() and count('.card') == 2 and 'Tiny normal clip' in text())
        check('titles are escaped', page.evaluate('!window.hacked') and count('.title img') == 0)
        at('explore', 600); check('live explore', clean_of_shorts() and count('.card') >= 2)
        at('search-mock'); check('live search', clean_of_shorts() and count('#results .card') == 2)
        page.select_option('[data-filter=length]', 'medium'); page.wait_for_timeout(400)
        check('filter sent to API', any(n == 'search' and q.get('videoDuration') == ['medium'] for n, q in requests))
        at('channel-UCmock', 500); check('live channel videos', clean_of_shorts() and count('.card') == 2)
        page.click('[data-act=channelTab][data-id=playlists]'); page.wait_for_timeout(500)
        check('channel playlists without a Shorts section', count('#feed .card') == 1 and 'Recipes' in page.inner_text('#feed'))
        page.click('#feed .title'); page.wait_for_timeout(500); check('YouTube playlist page filtered', clean_of_shorts() and count('#results .card') == 2)
        at('watch-' + vid(1)); page.evaluate("Store.set('subs', [{id:'UCmock', name:'Mock'}])")
        page.wait_for_timeout(500)
        check('watch page recommendations filtered', clean_of_shorts() and count('#related .card') == 1)
        page.click('[data-act=comments]'); page.wait_for_timeout(300); check('comments mentioning Shorts are kept as text', '#shorts youtube.com/shorts/' in page.inner_text('#comments') and count('#comments a') == 0)
        page.click('[data-act=moreComments]'); page.wait_for_timeout(300); check('comment continuation', 'Second page comment' in page.inner_text('#comments') and count('[data-act=moreComments]') == 0)
        page.click('[data-act=replies]'); page.wait_for_timeout(300); check('all replies load', 'Reply two' in page.inner_text('#comments'))
        page.wait_for_timeout(5300); check('position saved while playing', page.evaluate(f"Store.position('{vid(1)}')?.at") == 200)
        page.evaluate('AppHost.pause()'); check('host pauses real player', 'pause' in page.evaluate('fake.calls'))
        page.evaluate('fake.events.onStateChange({data: 0})'); check('ended video returns to thumbnail', 'cue:' + vid(1) in page.evaluate('fake.calls'))
        page.evaluate('fake.events.onError({data: 150})'); check('player error explained', 'does not allow' in page.inner_text('#playerProblem'))
        page.evaluate(f"fake.url='https://www.youtube.com/watch?v={vid(3)}'; fake.events.onStateChange({{data: 1}})"); page.wait_for_timeout(600)
        check('Short chosen inside the player is stopped and hidden', count('.player') == 0 and 'Shorts Zero' in text())
        at('watch-' + vid(2)); check('ordinary short-duration video plays', count('.player iframe') == 1)
        page.wait_for_timeout(300); page.evaluate(f"fake.url='https://www.youtube.com/watch?v={vid(1)}'; fake.events.onStateChange({{data: 1}})"); page.wait_for_timeout(500)
        check('normal suggestion inside the player opens its page', page.url.endswith('#watch-' + vid(1)) and count('.player iframe') == 1)
        at('watch-' + vid(4)); check('direct route to a Short is blocked', count('.player') == 0)
        at('open-' + vid(4)); check('shared link opens it as a normal video', count('.player iframe') == 1 and page.url.endswith('#watch-' + vid(4)))
        check('shared Short is not written to history', vid(4) not in json.dumps(stored('history')))
        at('subs', 600); check('live subscriptions filtered', clean_of_shorts() and count('.card') == 2)
        at('home'); page.click('[data-act=chip][data-id=Education]'); page.wait_for_timeout(400)
        check('missing category chart explained, chips still usable', 'no popular chart' in text() and count('[data-act=chip]') > 5)
        at('prefs'); page.click('[data-act=incognito]'); page.wait_for_timeout(200)
        check('incognito clears history and API cache', stored('history') == [] and page.evaluate("localStorage.getItem('yadavjiivid.public-cache.v1')") is None)
        at('search-secret', 400)                      # Incognito is on here
        at('prefs'); page.click('[data-act=incognito]'); page.wait_for_timeout(200); at('search-visible', 400)
        cache = page.evaluate("localStorage.getItem('yadavjiivid.public-cache.v1') || ''")
        check('cache from Incognito is dropped before saving resumes', cache.count('"at"') == 2)
        at('prefs'); page.click('[data-act=reset]'); page.click('[data-act=reset]'); page.wait_for_timeout(300)
        check('erase everything also clears the cache', page.evaluate("localStorage.getItem('yadavjiivid.public-cache.v1')") is None)
        check('erasing asks for agreement again', 'Privacy notice' in text()); page.click('[data-act=accept]'); page.wait_for_timeout(300); at('prefs')
        page.fill('#apiKey', 'good'); page.click('[data-act=saveKey]'); page.wait_for_timeout(400)
        page.evaluate("Store.set('subs', Array.from({length:25}, (_, i) => ({id:'UCmany'+i, name:'C'+i, at:Date.now()})))")
        at('subs', 900); before = count('#feed .card'); page.get_by_role('button', name='Load more').click(); page.wait_for_timeout(700)
        check('channels beyond 20 can be loaded', before > 0 and count('#feed .card') > before and page.get_by_role('button', name='Load more').count() == 0)
        at('privacy'); check('privacy notice reachable from settings', 'Privacy notice' in text() and count('[data-act=accept]') == 0)
        at('prefs')
        page.click('[data-act=oled]'); page.select_option('#accent', 'violet'); check('appearance settings', page.get_attribute('html', 'data-oled') == 'true' and page.get_attribute('html', 'data-accent') == 'violet')
        check('required legal links', count('a[href="https://www.youtube.com/t/terms"]') == 1 and count('a[href="https://policies.google.com/privacy"]') == 1)
        page.fill('#backup', '[1]'); page.click('[data-act=import]'); check('bad backup refused', 'not valid' in page.inner_text('#toast'))
        page.fill('#apiKey', 'bad'); page.click('[data-act=saveKey]'); page.wait_for_timeout(500); check('quota error explained', 'quota' in text())
        page.context.close()

    check('no script errors', not errors); check('no Content Security Policy violations', not blocked)
    for line in errors + blocked: print('   ', line)
    browser.close()
print(f'{total - len(fails)} passed, {len(fails)} failed'); raise SystemExit(bool(fails))
