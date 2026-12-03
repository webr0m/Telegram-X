"""Self-hosted read-only social feed service. Browser sessions stay on the owner's server."""
import argparse
import asyncio
import base64
import hashlib
import hmac
import json
import os
from pathlib import Path
import re
import secrets
import threading
import time
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlsplit, parse_qs
from session_store import SessionStore, SessionError

HERE = Path(__file__).resolve().parent
STATE = Path(os.environ.get('TGX_SOCIAL_STATE', str(HERE / '.state'))).resolve()
NETWORKS = {'x': 'https://x.com/{user}', 'facebook': 'https://www.facebook.com/{user}', 'instagram': 'https://www.instagram.com/{user}/'}
EXTRACT = (HERE / 'extract.js').read_text(encoding='utf-8')

class FeedError(Exception):
    def __init__(self, code, status=502):
        self.code, self.status = code, status
        super().__init__(code)

def username(network, value):
    pattern = r'[A-Za-z0-9_]{1,15}' if network == 'x' else r'[A-Za-z0-9_](?:[A-Za-z0-9_.]{0,28}[A-Za-z0-9_])?' if network == 'instagram' else r'[A-Za-z0-9][A-Za-z0-9.]{0,49}'
    if network not in NETWORKS or not re.fullmatch(pattern, value) or '..' in value:
        raise FeedError('invalid_source', 400)
    return value.lower()

def post_url(network, address):
    try:
        u = urlsplit(address)
        if u.scheme != 'https' or u.username or u.password or u.port or u.fragment: return False
        if network == 'x': return u.hostname in ('x.com', 'www.x.com', 'twitter.com', 'www.twitter.com') and bool(re.fullmatch(r'/[A-Za-z0-9_]+/status/[0-9]+/?', u.path))
        if network == 'instagram': return u.hostname in ('instagram.com', 'www.instagram.com') and bool(re.fullmatch(r'/(p|reel|tv)/[A-Za-z0-9_-]+/?', u.path))
        query = parse_qs(u.query)
        return u.hostname in ('facebook.com', 'www.facebook.com', 'm.facebook.com') and ('/posts/' in u.path or '/videos/' in u.path or u.path.startswith('/reel/') or u.path == '/permalink.php' and bool(query.get('story_fbid')) and bool(query.get('id')) or u.path == '/photo.php' and bool(query.get('fbid')))
    except ValueError: return False

def normalize(network, rows):
    result = {}
    for row in rows:
        if not post_url(network, row.get('url', '')): continue
        try:
            date = datetime.fromisoformat(str(row.get('published', '')).replace('Z', '+00:00'))
            if date.tzinfo is None: continue
            stamp = date.astimezone(timezone.utc).isoformat(timespec='milliseconds').replace('+00:00', 'Z')
        except (ValueError, TypeError): continue
        result[row['url']] = {'url': row['url'], 'text': str(row.get('text', ''))[:16000], 'published': stamp}
    return sorted(result.values(), key=lambda item: (item['published'], item['url']), reverse=True)[:100]

def state_error(snapshot):
    text, address = snapshot.get('text', '').lower(), snapshot.get('url', '').lower()
    if any(s in address for s in ('/login', '/checkpoint', '/challenge')) or snapshot.get('password'):
        return FeedError('session_required', 409)
    if any(s in text for s in ('these posts are protected', 'this account is private', 'only approved followers')):
        return FeedError('access_denied', 403)
    if any(s in text for s in ("this account doesn’t exist", "this account doesn't exist", "sorry, this page", "page isn’t available", "page isn't available")):
        return FeedError('not_found', 404)
    if any(s in text for s in ('rate limit', 'too many requests', 'try again later', 'temporarily blocked')):
        return FeedError('rate_limited', 429)
    if any(s in text for s in ('no posts yet', 'hasn’t posted', "hasn't posted")): return None
    if any(s in text for s in ('log in', 'sign in', 'create an account')): return FeedError('session_required', 409)
    return FeedError('unsupported_response', 502)

class BrowserReader:
    def __init__(self):
        self.playwright = None
        self.contexts = {}
        self.locks = {network: asyncio.Lock() for network in NETWORKS}
        self.sessions = SessionStore(STATE)

    async def context(self, network):
        if self.playwright is None:
            from playwright.async_api import async_playwright
            self.playwright = await async_playwright().start()
        if network not in self.contexts:
            context = await self.playwright.chromium.launch_persistent_context(str(STATE / network), channel='chromium', headless=True, locale='en-US', viewport={'width': 1280, 'height': 1000})
            try:
                state = self.sessions.load(network)
                if state: await context.set_storage_state(state)
            except Exception:
                await context.close()
                raise FeedError('session_required', 409)
            self.contexts[network] = context
        return self.contexts[network]

    async def read(self, network, user):
        async with self.locks[network]:
            context = await self.context(network)
            page = await context.new_page()
            try:
                response = await page.goto(NETWORKS[network].format(user=user), wait_until='domcontentloaded', timeout=20000)
                if response and response.status == 429: raise FeedError('rate_limited', 429)
                if response and response.status == 404: raise FeedError('not_found', 404)
                rows = []
                for _ in range(4):
                    await page.wait_for_timeout(1000)
                    snapshot = await page.evaluate(EXTRACT)
                    rows.extend(snapshot['posts'])
                    await page.mouse.wheel(0, 1300)
                # Read actual post pages when profile cards omit the publication date.
                pending = list(dict.fromkeys(row['url'] for row in rows if not row.get('published') and post_url(network, row.get('url', ''))))[:8]
                for address in pending:
                    detail = await context.new_page()
                    try:
                        await detail.goto(address, wait_until='domcontentloaded', timeout=8000)
                        await detail.wait_for_timeout(500)
                        rows.extend((await detail.evaluate(EXTRACT))['posts'])
                    except Exception: pass
                    finally: await detail.close()
                posts = normalize(network, rows)
                if not posts:
                    failure = state_error(snapshot)
                    if failure: raise failure
                await self.sessions.capture(context, network)
                return posts
            finally: await page.close()

    async def close(self):
        for context in self.contexts.values(): await context.close()
        if self.playwright: await self.playwright.stop()

class Service:
    def __init__(self, key, reader):
        self.key, self.reader = key.encode(), reader
        self.cache, self.errors, self.locks = {}, {}, {}

    def cursor(self, network, user, stamp, offset):
        raw = json.dumps([network, user, stamp, offset], separators=(',', ':')).encode()
        return base64.urlsafe_b64encode(raw + hmac.digest(self.key, raw, 'sha256')).decode().rstrip('=')

    def decode(self, value, network, user):
        try:
            if len(value) > 1024: raise ValueError()
            payload = base64.b64decode(value + '=' * (-len(value) % 4), altchars=b'-_', validate=True)
            raw, signature = payload[:-32], payload[-32:]
            if not hmac.compare_digest(signature, hmac.digest(self.key, raw, 'sha256')): raise ValueError()
            n, u, stamp, offset = json.loads(raw)
            if n != network or u != user or not isinstance(offset, int) or offset < 0 or offset > 100: raise ValueError()
            return stamp, offset
        except (ValueError, TypeError, UnicodeDecodeError): raise FeedError('invalid_cursor', 400)

    async def feed(self, network, raw_user, cursor=''):
        user = username(network, raw_user)
        identity = (network, user)
        if identity not in self.locks and len(self.locks) >= 128:
            # Bound memory even when a valid key requests many different usernames.
            victim = next((key for key, lock in self.locks.items() if not lock.locked()), None)
            if victim is None: raise FeedError('rate_limited', 429)
            self.cache.pop(victim, None); self.errors.pop(victim, None); self.locks.pop(victim)
        lock = self.locks.setdefault(identity, asyncio.Lock())
        async with lock:
            if cursor:
                stamp, offset = self.decode(cursor, network, user)
                cached = self.cache.get(identity)
                if not cached or cached[0] != stamp or time.time() - stamp > 300: raise FeedError('cursor_expired', 410)
            else:
                offset = 0
                error = self.errors.get(identity)
                if error and time.time() - error[0] < 60: raise error[1]
                cached = self.cache.get(identity)
                if not cached or time.time() - cached[0] > 300:
                    try: posts = await asyncio.wait_for(self.reader.read(network, user), timeout=75)
                    except FeedError as error:
                        self.errors[identity] = (time.time(), error)
                        raise
                    except Exception: raise FeedError('network_error', 503)
                    cached = (int(time.time()), posts)
                    self.cache[identity] = cached
                    self.errors.pop(identity, None)
                stamp = cached[0]
            posts = cached[1]
            end = offset + 25
            return {'network': network, 'username': user, 'items': posts[offset:end], 'next_cursor': self.cursor(network,user,stamp,end) if end < len(posts) else ''}

class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args): pass  # Never log Authorization or source/user query strings.
    def do_GET(self):
        if not hmac.compare_digest(self.headers.get('Authorization', ''), 'Bearer ' + self.server.api_key):
            self.respond(401, {'error':'authorization_required'}); return
        if len(self.path) > 2048:
            self.respond(400, {'error':'invalid_request'}); return
        path = urlsplit(self.path)
        match = re.fullmatch(r'/v1/feeds/(x|facebook|instagram)/([A-Za-z0-9_.]+)', path.path)
        if not match:
            self.respond(404, {'error':'not_found'}); return
        if not self.server.capacity.acquire(blocking=False):
            self.respond(429, {'error':'rate_limited'}); return
        task = None
        try:
            try: query = parse_qs(path.query, max_num_fields=2)
            except ValueError: raise FeedError('invalid_request',400)
            if set(query) - {'cursor'} or any(len(value) != 1 for value in query.values()): raise FeedError('invalid_request',400)
            task = asyncio.run_coroutine_threadsafe(self.server.service.feed(*match.groups(),query.get('cursor',[''])[0]),self.server.loop)
            self.respond(200, task.result(timeout=80))
        except FeedError as error: self.respond(error.status, {'error':error.code})
        except Exception:
            if task: task.cancel()
            self.respond(503, {'error':'network_error'})
        finally: self.server.capacity.release()
    def respond(self, status, value):
        data = json.dumps(value, ensure_ascii=False).encode()
        self.send_response(status); self.send_header('Content-Type','application/json; charset=utf-8')
        self.send_header('Content-Length',str(len(data))); self.send_header('Cache-Control','no-store')
        if status == 429: self.send_header('Retry-After','60')
        self.end_headers()
        try: self.wfile.write(data)
        except (BrokenPipeError,ConnectionResetError): pass

async def checkpoint_session(context, network, sessions, progress, status_page):
    while True:
        try:
            if await sessions.capture(context, network) and not progress['saved']:
                progress['saved'] = True
                print(f'{network}: encrypted session checkpoint saved. Finish any verification on the site before closing.',flush=True)
                if not status_page.is_closed():
                    await status_page.evaluate("document.title='TGX: sesión guardada';document.querySelector('#status').textContent='Sesión guardada y cifrada. Termina cualquier verificación pendiente en la red y cierra esta ventana para continuar.'")
        except SessionError:
            print(f'{network}: could not save session; do not close the browser yet.',flush=True)
            if not status_page.is_closed():
                await status_page.evaluate("document.title='TGX: error al guardar';document.querySelector('#status').textContent='No se pudo cifrar o guardar la sesión. No cierres esta ventana todavía.'")
            return
        except Exception:
            # Sign-in redirects can invalidate a frame's execution context; keep trying.
            pass
        await asyncio.sleep(.5)

async def login(network):
    from playwright.async_api import async_playwright
    async with async_playwright() as pw:
        context = await pw.chromium.launch_persistent_context(str(STATE / network), channel='chromium', headless=False, locale='en-US')
        sessions = SessionStore(STATE)
        try:
            state = sessions.load(network)
            if state: await context.set_storage_state(state)
        except SessionError:
            print(f'{network}: previous checkpoint cannot be restored; sign in again.',flush=True)
        status_page = await context.new_page()
        await status_page.set_content('<html><title>TGX: sesión pendiente</title><h2>TGX — '+network+'</h2><p id="status">Inicia sesión en la pestaña de la red. Espera a que esta pestaña indique Sesión guardada antes de cerrar la ventana.</p></html>')
        progress = {'saved': False}
        saving = asyncio.create_task(checkpoint_session(context, network, sessions, progress, status_page))
        page = await context.new_page()
        try: await page.goto(NETWORKS[network].format(user=''), wait_until='domcontentloaded', timeout=20000)
        except Exception: print('Finish opening the official site in this browser if it has not loaded.',flush=True)
        print(f'{network}: sign in directly in the browser. No passwords or cookies are requested by this tool. Close the browser when finished.',flush=True)
        try: await page.wait_for_event('close', timeout=0)
        finally:
            saving.cancel()
            try: await saving
            except asyncio.CancelledError: pass
            try: await context.close()
            except Exception: pass
        if not progress['saved']:
            print(f'{network}: no authenticated checkpoint was saved. Sign-in is not complete; the next network was not opened.',flush=True)
        return progress['saved']

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command',choices=['init','login','login-all','serve'])
    parser.add_argument('network',nargs='?',choices=list(NETWORKS))
    parser.add_argument('--host',default='127.0.0.1');parser.add_argument('--port',type=int,default=8769)
    args=parser.parse_args(); STATE.mkdir(parents=True,exist_ok=True)
    secret=STATE/'access-key.txt'
    if args.command=='init':
        if not secret.exists():
            descriptor=os.open(secret,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
            with os.fdopen(descriptor,'w',encoding='utf-8') as output: output.write(secrets.token_urlsafe(32))
        print('Access key file:',secret);return
    if args.command=='login':
        if not args.network: parser.error('login requires a network')
        if not asyncio.run(login(args.network)): raise SystemExit(2)
        return
    if args.command=='login-all':
        for network in NETWORKS:
            if not asyncio.run(login(network)): raise SystemExit(2)
        return
    if not secret.exists(): parser.error('Run init first; no unauthenticated service will be started')
    key=secret.read_text(encoding='utf-8').strip()
    if len(key)<32: parser.error('Invalid access key')
    reader=BrowserReader();loop=asyncio.new_event_loop()
    worker=threading.Thread(target=loop.run_forever,daemon=True);worker.start()
    server=ThreadingHTTPServer((args.host,args.port),Handler);server.daemon_threads=True
    server.api_key=key;server.loop=loop;server.service=Service(key,reader);server.capacity=threading.BoundedSemaphore(6)
    print(f'Social feeds listening on {args.host}:{args.port}; use HTTPS when exposing it outside this computer.')
    try: server.serve_forever()
    except KeyboardInterrupt: pass
    finally:
        server.server_close()
        asyncio.run_coroutine_threadsafe(reader.close(),loop).result(timeout=15)
        loop.call_soon_threadsafe(loop.stop);worker.join(timeout=5)

if __name__=='__main__': main()
