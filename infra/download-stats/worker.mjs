export async function handleDownload(request, env, ctx, originFetch = fetch) {
  const response = await originFetch(request);
  const url = new URL(request.url);
  let pathname;
  try { pathname = decodeURIComponent(url.pathname); } catch { return response; }
  const match = /^\/minerite-companion\/downloads\/minerite-companion-((?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)(?:-[0-9A-Za-z]+(?:[.-][0-9A-Za-z]+)*)?)\+26\.[23]\.jar$/.exec(pathname);
  if (url.hostname === 'plugins.voidwake.fr' && match && request.method === 'GET' && response.status === 200 && !request.headers.has('Range')) {
    const day = new Date().toISOString().slice(0, 10);
    ctx.waitUntil(Promise.resolve().then(() => env.DOWNLOAD_STATS.prepare(
      'INSERT INTO download_counts (day, version, downloads) VALUES (?, ?, 1) ON CONFLICT(day, version) DO UPDATE SET downloads = downloads + 1'
    ).bind(day, match[1]).run()).catch(() => console.error('Download counter write failed')));
  }
  return response;
}
export default { fetch: handleDownload };
