# Own social feed service for Telegram X

This service turns an X, Facebook or Instagram username into dated post entries for the News screen. It runs on your own computer/server, uses Chromium to read rendered posts and public metadata, and keeps any required browser sessions locally. It does not require RSS.app or developer API subscriptions. Hosting and network availability remain your responsibility.

## Setup

Python 3.10+ is required. In this directory:

```powershell
python -m venv .venv
.venv/Scripts/python -m pip install -r requirements.txt
.venv/Scripts/python -m playwright install chromium
.venv/Scripts/python social_feeds.py init
```

`init` creates `.state/access-key.txt`. Keep this file private. Do not commit `.state`, browser profiles or cookies; it is ignored by Git. On Windows, restrict the state directory to your operating system account if other people use the server. `TGX_SOCIAL_STATE` can point to a private directory outside the checkout.

When a network requires authentication, stop the service and run:

```powershell
.venv/Scripts/python social_feeds.py login x
.venv/Scripts/python social_feeds.py login facebook
.venv/Scripts/python social_feeds.py login instagram
```

Sign in **directly on the network's own site**, in the browser opened by the command. Handle consent or account verification yourself. Keep the window open until its **TGX** tab says **Sesión guardada**. Finish any verification on the site, then close that window. A window closed before a checkpoint was saved exits with an error instead of advancing to another network. The program never asks for passwords, imports another browser's cookies or bypasses an access challenge. Each network uses an independent profile. A saved session may expire or be denied by the network; login is a prerequisite, not a guarantee of access.

`social_feeds.py login-all` opens these three isolated browsers sequentially; close each completed sign-in window to continue to the next network.

Session-only cookies may disappear when Chromium exits. The service therefore checkpoints the selected network's cookies and Local Storage explicitly, encrypts them with Fernet and restores them before reading posts. It excludes other domains and IndexedDB caches. On Windows, the independent encryption key is protected with the current OS user's DPAPI; on other systems the key is a private mode-0600 file. These keys are separate from the API access key and are never sent to the phone. Keep the entire state directory private and out of backups shared with other people. Moving the Windows state to a different machine or OS account requires signing in again. Login and the reader both use the full `chromium` channel, including its supported new headless mode, rather than mixing full Chromium and the separate headless shell.

Start the service:

```powershell
.venv/Scripts/python social_feeds.py serve
```

It listens on `127.0.0.1:8769` by default. To serve another device, put it behind an HTTPS reverse proxy and keep the bearer-key requirement enabled; control access with the host firewall. Do not expose the browser profile directory. The Android app requires HTTPS except for three local development hosts in debug builds (`localhost`, `127.0.0.1`, `10.0.2.2`). An Android emulator reaches a service on the host at `http://10.0.2.2:8769`. An arbitrary LAN HTTP address is not accepted.

In TGX: **News → News sources → Add X / Facebook / Instagram**, select the network and type `username` or `@username`. Adding the source is local and does not require signing in, an API token or a running server. It remains saved if reading posts is unavailable.

To load posts, use **Social feed connections**, enter the service address and the contents of `access-key.txt`. A network may require signing in on the server for reading; these sessions are saved as described above. API tokens below the service settings are an optional alternative; they are not needed for this service. The server must remain running when TGX refreshes.

## Contract and behavior

Authenticated read endpoint:

```http
GET /v1/feeds/instagram/nasa
Authorization: Bearer YOUR_SERVICE_KEY
```

```json
{
  "network": "instagram",
  "username": "nasa",
  "items": [{"url": "https://www.instagram.com/p/POST_ID/", "text": "Post text", "published": "2026-12-03T12:00:00.000Z"}],
  "next_cursor": ""
}
```

The example is a schema, not a claim of a real Instagram post. Original post links and an actual publication date are required. Profiles and login pages are not posts. X and Facebook cards are read from rendered articles; Instagram grid permalinks are followed to their post pages to obtain captions/dates. No date is invented when markup is missing.

Snapshots are cached for five minutes, paginated in groups of 25, with at most 100 posts per snapshot. Browser extraction scans a bounded number of visible cards and up to eight detail pages per refresh; this is a recent-post reader, **not a complete account-history archive**. Cursors are signed, tied to source and snapshot, and expire with the snapshot. TGX must refresh after HTTP 410. Errors are cached for one minute. At most six HTTP requests are admitted concurrently and 128 source states retained. Invalid sources cannot select arbitrary destination URLs.

Errors: `409 session_required`, `403 access_denied`, `404 not_found`, `429 rate_limited`, `410 cursor_expired`, `502 unsupported_response`, `503 network_error`. A confirmed empty account returns an empty array; unknown markup returns an error. Website changes, consent pages, CAPTCHA, expired sessions and network restrictions can require manual attention. No automatic challenge solving is implemented.

## Validation

```powershell
.venv/Scripts/python -m unittest -v test_service
```

Tests cover source validation, dated post identities, cache coalescing and bounds, cursor tampering/expiry, HTTP authentication and browser extraction against explicit HTML fixtures in Chromium. These tests do not establish that live Facebook, X or Instagram accounts can be read. Record live checks separately, including authentication requirements and failures. Never publish passwords, keys, browser profiles or private account content as evidence.
