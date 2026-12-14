// Only Telegram Web's binary WebSocket transport. Never accept a client-supplied host.
export default {
  async fetch(request) {
    const url = new URL(request.url);
    const match = /^\/v1\/([1-5]|203)(-1)?$/.exec(url.pathname);
    if (!match || url.search || request.method !== 'GET') return new Response(null,{status:404});
    if (request.headers.get('Upgrade')?.toLowerCase() !== 'websocket' ||
        request.headers.get('Sec-WebSocket-Protocol') !== 'binary' ||
        request.headers.has('Origin')) return new Response(null,{status:403});
    const host = 'kws' + match[1] + (match[2] || '') + '.web.telegram.org';
    try {
      const result = await fetch('https://' + host + '/apiws', {
        headers:{Upgrade:'websocket','Sec-WebSocket-Protocol':'binary',Origin:'https://web.telegram.org'},
        redirect:'manual'
      });
      if (result.status === 101 && result.webSocket) return result;
    } catch {}
    return new Response(null,{status:502});
  }
};
