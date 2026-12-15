const repo = 'kirovo389-creator/Telega';
export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (url.pathname !== '/v1/latest' || request.method !== 'GET') return new Response('Not found',{status:404});
    const key = new Request(url.origin + url.pathname + '?schema=2');
    const cached = await caches.default.match(key);
    if (cached) return cached;
    try {
      const response = await fetch('https://api.github.com/repos/'+repo+'/releases/latest', {
        headers:{'User-Agent':'Telega-Updates','Accept':'application/vnd.github+json'},
        cf:{cacheEverything:true,cacheTtl:120}
      });
      if (!response.ok) throw Error();
      const release = await response.json();
      const tag = release.tag_name;
      const body = release.body || '';
      const code = Number(body.match(/^versionCode=(\d+)\s*$/m)?.[1]);
      if (!/^telega-build-\d+$/.test(tag) || release.draft || release.prerelease ||
          !release.assets.some(a=>a.name==='Telega.apk' && a.state==='uploaded') ||
          !Number.isSafeInteger(code) || code <= 0) return new Response(null,{status:204});
      const apk = release.assets.find(a=>a.name==='Telega.apk' && a.state==='uploaded');
      if (!/^sha256:[a-f0-9]{64}$/.test(apk.digest) || !Number.isSafeInteger(apk.size) || apk.size <= 0)
        return new Response(null,{status:503});
      const notes = body.split(/\r?\n/).filter(s=>s.startsWith('• ')).join('\n').slice(0,480);
      const result = Response.json({code,tag,notes,size:apk.size,sha256:apk.digest.slice(7)},{headers:{'Cache-Control':'public, max-age=180'}});
      ctx.waitUntil(caches.default.put(key,result.clone()));
      return result;
    } catch { return new Response('Unavailable',{status:503}); }
  }
};
