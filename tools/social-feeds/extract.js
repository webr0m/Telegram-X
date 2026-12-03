() => {
  const absolute = href => { try {
    const u = new URL(href, location.href); u.hash = '';
    const identity = new URLSearchParams();
    if (u.hostname.endsWith('facebook.com')) for (const key of ['story_fbid','id','fbid','v']) if (u.searchParams.has(key)) identity.set(key,u.searchParams.get(key));
    u.search = identity.toString(); return u.href;
  } catch { return ''; } };
  const date = node => node.querySelector('time[datetime]')?.getAttribute('datetime') ||
    (node.querySelector('[data-utime]')?.getAttribute('data-utime') ? new Date(Number(node.querySelector('[data-utime]').getAttribute('data-utime')) * 1000).toISOString() : '');
  const posts = [];
  for (const card of document.querySelectorAll('article[data-testid="tweet"], [role="article"], [data-ad-rendering-role="story"], article')) {
    const links = Array.from(card.querySelectorAll('a[href]'));
    const link = links.find(a => /\/(status\/\d+|posts\/|videos\/|permalink\.php|photo\.php|reel\/|p\/|tv\/)/.test(a.getAttribute('href')));
    if (!link) continue;
    posts.push({url: absolute(link.href), text: (card.querySelector('[data-testid="tweetText"], [data-ad-preview="message"], [data-ad-rendering-role="story_message"]') || card).innerText.slice(0,16000), published: date(card)});
  }
  // Instagram profile grids expose permalinks; captions and dates are read from each post page.
  for (const link of document.querySelectorAll('main a[href*="/p/"], main a[href*="/reel/"], main a[href*="/tv/"]')) {
    posts.push({url: absolute(link.href), text: '', published: ''});
  }
  const canonical = document.querySelector('link[rel="canonical"]')?.href || location.href;
  const published = document.querySelector('meta[property="article:published_time"], meta[itemprop="datePublished"]')?.content || date(document);
  const description = document.querySelector('meta[property="og:description"],meta[name="description"]')?.content || '';
  if (published) posts.push({url:absolute(canonical),text:description.slice(0,16000),published});
  const structured = value => {
    if (!value || typeof value !== 'object') return;
    if (value.datePublished) posts.push({url:absolute(value.url || value.mainEntityOfPage?.['@id'] || canonical),text:String(value.articleBody || value.caption || value.description || value.headline || description).slice(0,16000),published:value.datePublished});
    for (const child of Object.values(value)) if (Array.isArray(child)) child.forEach(structured); else if (child && typeof child === 'object') structured(child);
  };
  for (const node of document.querySelectorAll('script[type="application/ld+json"]')) { try { structured(JSON.parse(node.textContent)); } catch {} }
  return {posts, url:location.href, text:document.body?.innerText.slice(0,30000) || '', password:!!Array.from(document.querySelectorAll('input[type="password"]')).find(node=>node.getClientRects().length)};
}
