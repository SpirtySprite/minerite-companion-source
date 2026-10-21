import test from 'node:test';
import assert from 'node:assert/strict';
import { handleDownload } from './worker.mjs';
const base = 'https://plugins.voidwake.fr/minerite-companion/downloads/minerite-companion-1.44.0+26.2.jar';
async function simulate({ url = base, method = 'GET', headers = {}, status = 200, broken = false } = {}) {
  const writes = [], pending = [];
  const original = new Response(method === 'HEAD' || status === 304 ? null : 'jar-bytes', { status, headers: { 'Content-Type': 'application/java-archive' } });
  const env = { DOWNLOAD_STATS: { prepare(sql) { if (broken) throw Error('Unavailable'); return { bind(...args) { return { async run() { writes.push({ sql, args }); } }; } }; } } };
  const response = await handleDownload(new Request(url, { method, headers }), env, { waitUntil(p) { pending.push(p); } }, async () => original);
  assert.equal(response, original);
  await Promise.all(pending);
  return { writes, response };
}
test('counts served JARs by date and version with an atomic increment', async () => {
  const { writes, response } = await simulate();
  assert.equal(writes.length, 1);
  assert.match(writes[0].args[0], /^\d{4}-\d{2}-\d{2}$/);
  assert.equal(writes[0].args[1], '1.44.0');
  assert.match(writes[0].sql, /ON CONFLICT.*downloads = downloads \+ 1/);
  assert.equal(await response.text(), 'jar-bytes');
});
test('accepts encoded filenames and beta versions', async () => {
  assert.equal((await simulate({ url: base.replace('+', '%2B') })).writes.length, 1);
  assert.equal((await simulate({ url: base.replace('+26.2', '+26.3') })).writes.length, 1);
  assert.equal((await simulate({ url: base.replace('1.44.0+', '1.44.0-beta.1+') })).writes[0].args[1], '1.44.0-beta.1');
});
test('ignores probes, partial transfers, failures, other hosts and unrelated files', async () => {
  for (const options of [{ method: 'HEAD' }, { status: 404 }, { status: 304 }, { status: 206 }, { headers: { Range: 'bytes=0-' } }, { url: base.replace('plugins.voidwake.fr', 'example.com') }, { url: base.replace('.jar', '.json') }, { url: base.replace('+26.2', '+26.4') }, { url: base + '%XX' }]) {
    assert.equal((await simulate(options)).writes.length, 0, JSON.stringify(options));
  }
});
test('a counter outage does not prevent the download', async () => {
  const { response } = await simulate({ broken: true });
  assert.equal(response.status, 200);
  assert.equal(await response.text(), 'jar-bytes');
});
