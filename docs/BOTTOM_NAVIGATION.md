# Bottom navigation and personal News

The integration branch adds an optional floating navigation bar. Configure it under **Settings → Themes and Colors → Bottom navigation**, or long-press a tab and choose **Customize navigation**.

- Enable or disable the bar and its glass background independently.
- Choose two to six destinations, replace a shortcut, move it earlier/later, remove it, or restore defaults. Selecting an existing destination when replacing swaps the two slots instead of creating duplicates.
- Available destinations: News, Chats, Contacts, Settings, Profile, Calls, Saved Messages, Archive, Stars, and TON wallet.
- Default order: News, Chats, Contacts, Settings, Profile. Chats remains the initial screen. The original navigation, drawer, folders and forum container are retained. Detail screens, search, selection and the keyboard hide the bar; Back returns to the existing Chats controller.
- Long-press Profile to access account switching. Menus and the bar use blurred translucent backgrounds when glass is enabled; a solid background remains available.

The bar follows Telegram Android's 56 dp capsule, 8 dp outer margins, 48 dp tab area, 12 dp labels and selected tint. The original Chats, Contacts, Settings and News artwork is decoded by TGX's existing Lottie engine, with outline/filled states. TGX uses a sampled native bitmap blur and highlights; Telegram's full glass/refraction renderer and its complete animation pipeline are not ported, so this is not a claim of pixel-identical rendering on every device.

## News sources

Open **News → News sources** (also available in the navigation settings). Sources are stored separately for each Telegram user account.

- Include or exclude all followed channels, including archived ones.
- Add a public Telegram channel by `@username` or `https://t.me/username`. This reads its history; it does not join the channel.
- Add a personal RSS 2.0, Atom or RSS/RDF feed by URL.
- Enable/disable, rename, change or remove a source; up to 20 explicit sources.
- News merges the selected sources in chronological order and removes duplicate messages/article URLs. Channel history paginates; RSS refresh retrieves up to 100 entries per source. Histories are requested in batches of at most 20 channels so opening News does not request every channel's history at once.
- A source failure is named without hiding successful sources. Refresh retries; opening a post goes to the original Telegram message or article URL. RSS sources are requested directly from their websites, without browser cookies or Telegram credentials. HTTPS was tested; plain HTTP is subject to Android's cleartext network policy.

Telegram's recommended/interest-based News API (`TL_feed`) is not exposed by this checkout's TDLib. This screen is a personal following/RSS feed and does not pretend to provide those recommendations. An empty global `SearchMessages` query also returns an empty result in this TDLib; channel posts therefore come from `GetChatHistory` after chat-list discovery.

RSS/Atom downloads run off the UI thread with three workers, 10 s connection/read timeouts, a 2 MiB decompressed response limit and a bounded redirect chain. The parser rejects document declarations, incomplete/non-feed XML and unsafe article-link schemes, handles CDATA/HTML summaries, relative links and common publication dates. No article is marked read on Telegram until its normal message screen is opened.

## Original artwork

The following unmodified JSON assets come from [Telegram Android](https://github.com/DrKLO/Telegram/tree/f816ca5b092c3c0a6dd91532685c43e1c621f4be/TMessagesProj/src/main/res/raw), distributed under that project's GPL license and copyright notices:

| TGX resource | Telegram source |
| --- | --- |
| `tgx_nav_chats.json` | `tab_chats.json` |
| `tgx_nav_contacts.json` | `tab_contacts.json` |
| `tgx_nav_settings.json` | `tab_settings.json` |
| `tgx_nav_news.json` | `tab_news.json` |

Layout references: [`MainTabsActivity`](https://github.com/DrKLO/Telegram/blob/f816ca5b092c3c0a6dd91532685c43e1c621f4be/TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java), [`GlassTabView`](https://github.com/DrKLO/Telegram/blob/f816ca5b092c3c0a6dd91532685c43e1c621f4be/TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabView.java), and [`DialogsActivity`](https://github.com/DrKLO/Telegram/blob/f816ca5b092c3c0a6dd91532685c43e1c621f4be/TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java).

## Compatibility fixes in beta.419

The PR #1122 fixes are backported while retaining the integration branch's ten
destinations, default enabled state and forum-aware `replaceCurrent` path.
Tabs expose button roles and selection. API 17+ uses native layout direction;
API 16 retains manual mirroring, and API 16–17 uses software rounded clipping.
Drawing reuses geometry, highlight shaders and snapshot canvases. Explicitly
disabled channels stay excluded when followed-channel sources are enabled.

## Local verification

Validation artifacts and reproducible scripts are kept outside the upstream PR in `D:/Descargas/tgx update/bottom-navigation/`. The handoff records the final results and local commit. This feature is separate from the folder-icon-colors PR #1117.
