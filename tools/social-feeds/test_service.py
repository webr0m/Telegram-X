import asyncio
from datetime import datetime, timezone, timedelta
import json
import threading
import tempfile
from pathlib import Path
import unittest
from urllib.request import Request, urlopen
from urllib.error import HTTPError
import social_feeds as feeds
from session_store import SessionStore, SessionError, filtered_state, has_session

KEY = 'fixture-only-key-not-for-a-live-server-173'
def posts(network='x', count=30):
    result=[]
    for i in range(count):
        url = f'https://x.com/nasa/status/{100+i}' if network=='x' else f'https://www.instagram.com/p/POST_{i}/' if network=='instagram' else f'https://www.facebook.com/nasa/posts/{100+i}'
        result.append({'url':url,'text':f'Fixture post {i}','published':(datetime(2026,12,3,tzinfo=timezone.utc)-timedelta(minutes=i)).isoformat()})
    return result

class FakeReader:
    def __init__(self): self.calls=0
    async def read(self, network, user):
        self.calls+=1
        await asyncio.sleep(.01)
        if user=='needs_login': raise feeds.FeedError('session_required',409)
        return posts(network)

class ModelTests(unittest.TestCase):
    def test_sources(self):
        for network in feeds.NETWORKS:
            self.assertEqual(feeds.username(network,'NASA'),'nasa')
            for value in ['../private','a/b','https://x.com/nasa','x?y','a..b','', 'a)b{']:
                with self.assertRaises(feeds.FeedError): feeds.username(network,value)
        with self.assertRaises(feeds.FeedError): feeds.username('unknown','nasa')
    def test_real_post_identity_and_dates_required(self):
        data=posts()
        data += [{'url':'https://x.com/nasa','text':'profile','published':data[0]['published']},{'url':'https://x.com/nasa/status/999','text':'undated','published':''}]
        self.assertEqual(len(feeds.normalize('x',data)),30)
        self.assertFalse(feeds.post_url('instagram','https://www.instagram.com@evil.invalid/p/abc/'))
        self.assertFalse(feeds.post_url('facebook','https://www.facebook.com/permalink.php'))
        self.assertTrue(feeds.post_url('facebook','https://www.facebook.com/permalink.php?story_fbid=123&id=456'))
    def test_errors_are_not_empty_feeds(self):
        for text,code in [('Log in to X','session_required'),('These posts are protected','access_denied'),("This account doesn't exist",'not_found'),('Too many requests','rate_limited'),('Unexpected markup','unsupported_response')]:
            self.assertEqual(feeds.state_error({'text':text}).code,code)
        self.assertIsNone(feeds.state_error({'text':'No posts yet'}))

class ServiceTests(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self): self.reader=FakeReader();self.service=feeds.Service(KEY,self.reader)
    async def test_cache_coalescing_and_cursor(self):
        results=await asyncio.gather(*(self.service.feed('x','NASA') for _ in range(5)))
        self.assertEqual(self.reader.calls,1)
        self.assertEqual(len(results[0]['items']),25)
        end=await self.service.feed('x','nasa',results[0]['next_cursor'])
        self.assertEqual(len(end['items']),5);self.assertFalse(end['next_cursor'])
        for network,user,token in [('instagram','nasa',results[0]['next_cursor']),('x','someone',results[0]['next_cursor']),('x','nasa',results[0]['next_cursor']+'0')]:
            with self.assertRaises(feeds.FeedError): await self.service.feed(network,user,token)
    async def test_login_error_cache(self):
        for _ in range(2):
            with self.assertRaises(feeds.FeedError) as caught: await self.service.feed('x','needs_login')
            self.assertEqual(caught.exception.code,'session_required')
        self.assertEqual(self.reader.calls,1)
    async def test_cursor_expiry(self):
        page=await self.service.feed('x','nasa')
        self.service.cache.clear()
        with self.assertRaises(feeds.FeedError) as caught: await self.service.feed('x','nasa',page['next_cursor'])
        self.assertEqual(caught.exception.status,410)
    async def test_bounded_cache(self):
        for i in range(132): await self.service.feed('x','user'+str(i))
        self.assertLessEqual(len(self.service.cache),128);self.assertLessEqual(len(self.service.locks),128)
    async def test_http_authentication_and_response(self):
        server=feeds.ThreadingHTTPServer(('127.0.0.1',0),feeds.Handler)
        server.api_key=KEY;server.loop=asyncio.get_running_loop();server.service=self.service;server.capacity=threading.BoundedSemaphore(6)
        thread=threading.Thread(target=server.serve_forever,daemon=True);thread.start()
        def request(path,token):
            req=Request(f'http://127.0.0.1:{server.server_port}'+path,headers={'Authorization':'Bearer '+token})
            try:
                with urlopen(req,timeout=5) as response: return response.status,json.load(response)
            except HTTPError as error: return error.code,json.load(error)
        try:
            self.assertEqual((await asyncio.to_thread(request,'/v1/feeds/x/nasa','wrong'))[0],401)
            status,body=await asyncio.to_thread(request,'/v1/feeds/instagram/nasa',KEY)
            self.assertEqual(status,200);self.assertEqual(len(body['items']),25)
            self.assertEqual((await asyncio.to_thread(request,'/v1/feeds/x/needs_login',KEY))[0],409)
            self.assertEqual((await asyncio.to_thread(request,'/v1/feeds/x/nasa?url=http://localhost',KEY))[0],400)
        finally: await asyncio.to_thread(server.shutdown);server.server_close();thread.join()

class BrowserExtractionTests(unittest.IsolatedAsyncioTestCase):
    async def test_visible_posts_and_metadata_in_chromium(self):
        from playwright.async_api import async_playwright
        async with async_playwright() as pw:
            browser=await pw.chromium.launch(headless=True)
            page=await browser.new_page()
            try:
                for network,html in [
                    ('x','<article data-testid="tweet"><a href="https://x.com/nasa/status/123"><time datetime="2026-12-03T12:00:00Z"></time></a><div data-testid="tweetText">Real DOM fixture text</div></article>'),
                    ('facebook','<div role="article"><a href="https://www.facebook.com/permalink.php?story_fbid=123&amp;id=456&amp;tracking=ignore"><abbr data-utime="1796299200"></abbr></a><div data-ad-preview="message">Page text</div></div>'),
                    ('instagram','<link rel="canonical" href="https://www.instagram.com/p/ABCD/"><script type="application/ld+json">{"datePublished":"2026-12-03T12:00:00Z","caption":"Photo caption"}</script>')]:
                    await page.set_content(html)
                    snapshot=await page.evaluate(feeds.EXTRACT)
                    normalized=feeds.normalize(network,snapshot['posts'])
                    self.assertEqual(len(normalized),1,network)
                    self.assertTrue(normalized[0]['text'],network)
                    if network=='facebook': self.assertIn('story_fbid=123',normalized[0]['url']);self.assertNotIn('tracking',normalized[0]['url'])
                await page.set_content('<a href="https://www.instagram.com/nasa/">Profile</a><p>Log in</p>')
                self.assertFalse((await page.evaluate(feeds.EXTRACT))['posts'])
            finally: await browser.close()

class SessionTests(unittest.TestCase):
    def setUp(self):
        self.temporary=tempfile.TemporaryDirectory(prefix='tgx-session-test-')
        self.root=Path(self.temporary.name); self.store=SessionStore(self.root)
        self.state={'cookies':[{'name':'auth_token','value':'synthetic-session-credential','domain':'.x.com','path':'/','expires':-1,'httpOnly':True,'secure':True,'sameSite':'Lax'}],'origins':[{'origin':'https://x.com','localStorage':[{'name':'fixture','value':'synthetic-origin-secret'}]}]}
    def tearDown(self): self.temporary.cleanup()
    def test_encrypted_roundtrip_without_api_key(self):
        self.assertTrue(self.store.save('x',self.state))
        data=(self.root/'x/session-state.enc').read_bytes()
        self.assertNotIn(b'synthetic-session-credential',data);self.assertNotIn(b'synthetic-origin-secret',data)
        self.assertEqual(self.store.load('x'),self.state)
        self.assertFalse((self.root/'access-key.txt').exists())
    def test_only_the_selected_network_is_exported(self):
        self.state['cookies'] += [{'name':'other','value':'not-exported','domain':'.google.com'},{'name':'auth_token','value':'not-exported','domain':'.evilx.com'}]
        self.state['origins'] += [{'origin':'https://accounts.google.com','localStorage':[]}]
        self.store.save('x',self.state)
        state=self.store.load('x')
        self.assertEqual(len(state['cookies']),1);self.assertEqual(len(state['origins']),1)
    def test_tampered_and_cross_network_checkpoints_rejected(self):
        self.store.save('x',self.state);data=(self.root/'x/session-state.enc').read_bytes()
        (self.root/'facebook').mkdir();(self.root/'facebook/session-state.enc').write_bytes(data)
        with self.assertRaises(SessionError): self.store.load('facebook')
        (self.root/'x/session-state.enc').write_bytes(data[:20]+b'X'+data[21:])
        with self.assertRaises(SessionError): self.store.load('x')
    def test_logged_out_snapshot_does_not_erase_last_checkpoint(self):
        self.store.save('x',self.state)
        self.assertFalse(self.store.save('x',{'cookies':[],'origins':[]}))
        self.assertEqual(self.store.load('x'),self.state)
    def test_each_network_has_its_own_restorable_marker(self):
        for network,marker in {'x':'auth_token','facebook':'c_user','instagram':'sessionid'}.items():
            domain={'x':'.x.com','facebook':'.facebook.com','instagram':'.instagram.com'}[network]
            state={'cookies':[{'name':marker,'value':'synthetic-'+network,'domain':domain,'path':'/','expires':-1}],'origins':[]}
            self.assertTrue(self.store.save(network,state));self.assertEqual(self.store.load(network),state)
    def test_checkpoint_excludes_unneeded_browser_databases(self):
        self.state['origins'][0]['indexedDB']=[{'name':'unrelated-cached-content','stores':[]}]
        self.store.save('x',self.state)
        self.assertNotIn('indexedDB',self.store.load('x')['origins'][0])

class BrowserSessionTests(unittest.IsolatedAsyncioTestCase):
    async def test_checkpoint_recovers_from_sign_in_navigation(self):
        saved=asyncio.Event()
        class Context:
            calls=0
            async def storage_state(self,**kwargs):
                self.calls+=1
                if self.calls<3: raise RuntimeError('Navigation invalidated a frame')
                return {'cookies':[{'name':'auth_token','value':'synthetic-transient-session','domain':'.x.com','path':'/','expires':-1}],'origins':[]}
        class Status:
            def is_closed(self): return False
            async def evaluate(self,script): saved.set()
        with tempfile.TemporaryDirectory(prefix='tgx-checkpoint-test-') as raw:
            context=Context();store=SessionStore(raw);progress={'saved':False}
            task=asyncio.create_task(feeds.checkpoint_session(context,'x',store,progress,Status()))
            try:
                await asyncio.wait_for(saved.wait(),3)
                self.assertTrue(progress['saved']);self.assertTrue(has_session('x',store.load('x')))
            finally:
                task.cancel()
                with self.assertRaises(asyncio.CancelledError): await task
    async def test_session_only_cookies_and_origin_storage_survive_restart(self):
        from playwright.async_api import async_playwright
        with tempfile.TemporaryDirectory(prefix='tgx-browser-session-') as raw:
            root=Path(raw);store=SessionStore(root)
            async with async_playwright() as pw:
                context=await pw.chromium.launch_persistent_context(str(root/'browser'),channel='chromium',headless=True)
                try:
                    await context.add_cookies([{'name':'auth_token','value':'synthetic-browser-session','domain':'.x.com','path':'/','httpOnly':True,'secure':True,'sameSite':'Lax'}])
                    await context.route('https://x.com/**',lambda route:route.fulfill(body='<html>Session fixture</html>',content_type='text/html'))
                    page=await context.new_page();await page.goto('https://x.com/fixture')
                    await page.evaluate("localStorage.setItem('fixture','synthetic-local-state')")
                    self.assertTrue(await store.capture(context,'x'))
                finally: await context.close()
                context=await pw.chromium.launch_persistent_context(str(root/'browser'),channel='chromium',headless=True)
                try:
                    state=store.load('x');await context.set_storage_state(state)
                    self.assertTrue(has_session('x',await context.storage_state()))
                    await context.route('https://x.com/**',lambda route:route.fulfill(body='<html>Restored fixture</html>',content_type='text/html'))
                    page=await context.new_page();await page.goto('https://x.com/fixture')
                    self.assertEqual(await page.evaluate("localStorage.getItem('fixture')"),'synthetic-local-state')
                finally: await context.close()

if __name__=='__main__': unittest.main(verbosity=2)
