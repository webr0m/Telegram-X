"""Encrypted checkpoints for this service's own, explicitly authorized browser sessions."""
import ctypes
import json
import os
from pathlib import Path
import tempfile
from urllib.parse import urlsplit
from cryptography.fernet import Fernet

DOMAINS = {'x': ('x.com', 'twitter.com'), 'facebook': ('facebook.com',), 'instagram': ('instagram.com',)}
MARKERS = {'x': 'auth_token', 'facebook': 'c_user', 'instagram': 'sessionid'}

class SessionError(Exception):
    pass

def allowed_host(network, host):
    host = host.lower().lstrip('.')
    return any(host == domain or host.endswith('.' + domain) for domain in DOMAINS[network])

def filtered_state(network, state):
    return {
        'cookies': [cookie for cookie in state.get('cookies', []) if allowed_host(network, cookie.get('domain', ''))],
        'origins': [{'origin': origin['origin'], 'localStorage': origin.get('localStorage', [])} for origin in state.get('origins', []) if allowed_host(network, urlsplit(origin.get('origin', '')).hostname or '')],
    }

def has_session(network, state):
    return any(cookie.get('name') == MARKERS[network] and cookie.get('value') and allowed_host(network, cookie.get('domain', '')) for cookie in state.get('cookies', []))

def dpapi(data, decrypt=False):
    from ctypes import wintypes
    class Blob(ctypes.Structure):
        _fields_ = [('size', wintypes.DWORD), ('data', ctypes.POINTER(ctypes.c_ubyte))]
    buffer = (ctypes.c_ubyte * len(data)).from_buffer_copy(data)
    source = Blob(len(data), buffer); target = Blob()
    crypt = ctypes.WinDLL('crypt32', use_last_error=True)
    kernel = ctypes.WinDLL('kernel32', use_last_error=True)
    method = crypt.CryptUnprotectData if decrypt else crypt.CryptProtectData
    method.argtypes = [ctypes.POINTER(Blob), ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p, wintypes.DWORD, ctypes.POINTER(Blob)]
    method.restype = wintypes.BOOL
    if not method(ctypes.byref(source), None, None, None, None, 1, ctypes.byref(target)):
        raise SessionError('OS session-key protection failed')
    try: return ctypes.string_at(target.data, target.size)
    finally:
        kernel.LocalFree.argtypes = [ctypes.c_void_p]
        kernel.LocalFree(ctypes.cast(target.data, ctypes.c_void_p))

def atomic_write(path, data):
    path = Path(path); path.parent.mkdir(parents=True, exist_ok=True)
    descriptor, temporary = tempfile.mkstemp(prefix='.checkpoint-', dir=path.parent)
    try:
        with os.fdopen(descriptor, 'wb') as output:
            output.write(data); output.flush(); os.fsync(output.fileno())
        os.replace(temporary, path)
    finally:
        if os.path.exists(temporary): os.unlink(temporary)

class SessionStore:
    def __init__(self, root): self.root = Path(root)

    def _cipher(self):
        self.root.mkdir(parents=True, exist_ok=True)
        path = self.root / ('session-key.dpapi' if os.name == 'nt' else 'session-key.bin')
        if not path.exists():
            key = Fernet.generate_key()
            protected = dpapi(key) if os.name == 'nt' else key
            try:
                descriptor = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
                with os.fdopen(descriptor, 'wb') as output: output.write(protected)
            except FileExistsError: pass
        data = path.read_bytes()
        return Fernet(dpapi(data, decrypt=True) if os.name == 'nt' else data)

    def save(self, network, state):
        if network not in DOMAINS: raise SessionError('Unknown network')
        state = filtered_state(network, state)
        if not has_session(network, state): return False
        try:
            data = json.dumps({'network': network, 'state': state}, separators=(',', ':')).encode('utf-8')
            atomic_write(self.root / network / 'session-state.enc', self._cipher().encrypt(data))
            return True
        except Exception as error: raise SessionError('Could not save encrypted session') from error

    def load(self, network):
        if network not in DOMAINS: raise SessionError('Unknown network')
        path = self.root / network / 'session-state.enc'
        if not path.exists(): return None
        try:
            decoded = json.loads(self._cipher().decrypt(path.read_bytes()))
            if decoded['network'] != network or not has_session(network, decoded['state']): raise ValueError()
            return filtered_state(network, decoded['state'])
        except Exception as error: raise SessionError('Could not restore encrypted session') from error

    async def capture(self, context, network):
        # The three adapters authenticate with cookies. Do not duplicate browser IndexedDB caches.
        return self.save(network, await context.storage_state())
