import { test } from 'node:test';
import assert from 'node:assert/strict';
import { deflateRawSync } from 'node:zlib';
import { handle, archive } from './worker.mjs';

const root = 'https://plugins.voidwake.fr/minerite-companion/api/addons';
const token = 'test-only-administrator-token-with-more-than-32-characters';
const auth = { Authorization: `Bearer ${token}` };
function crc32(data) {
  let crc = -1;
  for (const byte of data) { crc ^= byte; for (let i = 0; i < 8; i++) crc = (crc >>> 1) ^ (0xedb88320 & -(crc & 1)); }
  return (crc ^ -1) >>> 0;
}
export function zip(files, compress = false) {
  const local = [], central = []; let offset = 0;
  for (const [name, value] of Object.entries(files)) {
    const filename = Buffer.from(name), raw = Buffer.from(value), data = compress ? deflateRawSync(raw) : raw;
    const header = Buffer.alloc(30); header.writeUInt32LE(0x04034b50); header.writeUInt16LE(compress ? 8 : 0, 8); header.writeUInt32LE(crc32(raw), 14); header.writeUInt32LE(data.length, 18); header.writeUInt32LE(raw.length, 22); header.writeUInt16LE(filename.length, 26);
    const index = Buffer.alloc(46); index.writeUInt32LE(0x02014b50); index.writeUInt16LE(compress ? 8 : 0, 10); index.writeUInt32LE(crc32(raw), 16); index.writeUInt32LE(data.length, 20); index.writeUInt32LE(raw.length, 24); index.writeUInt16LE(filename.length, 28); index.writeUInt32LE(offset, 42);
    local.push(header, filename, data); central.push(index, filename); offset += header.length + filename.length + data.length;
  }
  const index = Buffer.concat(central), end = Buffer.alloc(22); end.writeUInt32LE(0x06054b50); end.writeUInt16LE(Object.keys(files).length, 8); end.writeUInt16LE(Object.keys(files).length, 10); end.writeUInt32LE(index.length, 12); end.writeUInt32LE(offset, 16);
  return Buffer.concat([...local, index, end]);
}
export const sourceZip = zip({ 'src/example/Module.java': 'package example; public class Module {}', 'build.gradle': 'plugins {}' }, true);
export const addonJar = zip({ 'fabric.mod.json': JSON.stringify({ schemaVersion: 1, id: 'test_addon', version: '1.0.0', entrypoints: { 'minerite-companion': ['example.Module'] }, depends: { minerite_companion: '>=1.46.0-major-beta.3' } }), 'example/Module.class': '\xca\xfe\xba\xbe' }, true);
class Bucket {
  data = new Map();
  async put(key, value) { this.data.set(key, typeof value === 'string' ? new TextEncoder().encode(value) : Uint8Array.from(value)); }
  async get(key) { const data = this.data.get(key); return data ? { size: data.length, body: new Blob([data]).stream(), json: async () => JSON.parse(new TextDecoder().decode(data)) } : null; }
  async delete(keys) { for (const key of Array.isArray(keys) ? keys : [keys]) this.data.delete(key); }
  async list({ prefix, limit, cursor }) { const keys = [...this.data.keys()].filter(key => key.startsWith(prefix) && (!cursor || key > cursor)).sort(); const page = keys.slice(0, limit); return { objects: page.map(key => ({ key })), truncated: keys.length > limit, cursor: page.at(-1) }; }
}
function environment() { return { SITE_ORIGIN: 'https://plugins.voidwake.fr', SUBMISSIONS: new Bucket(), SUBMIT_LIMIT: { limit: async () => ({ success: true }) }, ADMIN_TOKEN: token }; }
export function formData(overrides = {}) {
  const form = new FormData();
  for (const [key, value] of Object.entries({ name: 'Carnet de test', author: 'Testeur', description: 'Cette extension affiche les blocs minés dans un panneau du HUD et permet de consulter un carnet avec F8. Les réglages permettent de masquer le panneau.', category: 'module', contact: 'test-contact-private', consent: 'yes', minecraft: '26.3' })) form.append(key, value);
  form.append('source', new File([sourceZip], 'sources.zip'));
  form.append('jar', new File([addonJar], 'test.jar'));
  for (const [key, value] of Object.entries(overrides)) value === null ? form.delete(key) : form.set(key, value);
  return form;
}
function request(form = formData(), headers = {}) { return new Request(root + '/submissions', { method: 'POST', headers: { Origin: 'https://plugins.voidwake.fr', ...headers }, body: form }); }
async function submit(env) { const response = await handle(request(), env); assert.equal(response.status, 201, await response.clone().text()); return (await response.json()).id; }
async function review(env, id, status, reviewed = true) { return handle(new Request(root + '/admin/submissions/' + id, { method: 'PATCH', headers: { ...auth, 'Content-Type': 'application/json' }, body: JSON.stringify({ status, reviewed }) }), env); }

test('pending uploads stay private; approval exposes only the JAR and public details; revocation stops access', async () => {
  const env = environment(), id = await submit(env);
  assert.equal(env.SUBMISSIONS.data.size, 3);
  assert.equal((await handle(new Request(`${root}/files/${id}/addon.jar`), env)).status, 404);
  assert.deepEqual((await (await handle(new Request(root + '/catalogue'), env)).json()).addons, []);
  assert.equal((await handle(new Request(root + '/admin/submissions'), env)).status, 401);
  const queue = await (await handle(new Request(root + '/admin/submissions', { headers: auth }), env)).json();
  assert.equal(queue.submissions[0].contact, 'test-contact-private');
  const sources = await handle(new Request(`${root}/admin/files/${id}/source.zip`, { headers: auth }), env);
  assert.deepEqual(new Uint8Array(await sources.arrayBuffer()), new Uint8Array(sourceZip));
  assert.equal((await review(env, id, 'approved', false)).status, 400);
  assert.equal((await review(env, id, 'approved')).status, 200);
  const catalogue = await (await handle(new Request(root + '/catalogue'), env)).json();
  assert.equal(catalogue.addons.length, 1); assert.equal(catalogue.addons[0].modId, 'test_addon');
  assert.ok(!JSON.stringify(catalogue).includes('test-contact-private')); assert.ok(!JSON.stringify(catalogue).includes('sourceSha256'));
  const jar = await handle(new Request(`${root}/files/${id}/addon.jar`), env);
  assert.equal(jar.status, 200); assert.match(jar.headers.get('Content-Disposition'), /attachment/);
  assert.deepEqual(new Uint8Array(await jar.arrayBuffer()), new Uint8Array(addonJar));
  assert.equal((await handle(new Request(`${root}/files/${id}/source.zip`), env)).status, 404);
  assert.equal((await review(env, id, 'rejected')).status, 200);
  assert.equal((await handle(new Request(`${root}/files/${id}/addon.jar`), env)).status, 404);
  assert.equal((await (await handle(new Request(root + '/catalogue'), env)).json()).addons.length, 0);
  assert.equal((await handle(new Request(`${root}/admin/submissions/${id}`, { method: 'DELETE', headers: auth }), env)).status, 200);
  assert.equal(env.SUBMISSIONS.data.size, 0);
});
test('server rejects missing or vague fields, missing consent and incompatible versions', async () => {
  for (const changes of [{ name: '' }, { description: 'cool mod' }, { source: null }, { jar: null }, { consent: null }, { minecraft: '1.21' }, { category: '<script>' }, { website: 'bot.example' }]) {
    const env = environment(), result = await handle(request(formData(changes)), env);
    assert.equal(result.status, 400, JSON.stringify(changes)); assert.equal(env.SUBMISSIONS.data.size, 0);
  }
});
test('cross-site requests, oversized streaming requests and rate limits cannot store files', async () => {
  const env = environment();
  assert.equal((await handle(request(formData(), { Origin: 'https://unrelated.example' }), env)).status, 403);
  assert.equal((await handle(request(formData(), { 'Content-Length': String(26 * 1024 * 1024) }), env)).status, 413);
  env.SUBMIT_LIMIT.limit = async () => ({ success: false });
  assert.equal((await handle(request(), env)).status, 429); assert.equal(env.SUBMISSIONS.data.size, 0);
});
test('rejects traversal, truncated archives, ZIP bombs, invalid JARs and executable icons', async () => {
  const bomb = zip({ 'src/Module.java': 'x' }); const central = bomb.indexOf(Buffer.from([0x50, 0x4b, 0x01, 0x02])); bomb.writeUInt32LE(65 * 1024 * 1024, central + 24);
  for (const source of [Buffer.from('invalid'), sourceZip.subarray(0, 100), zip({ '../Escape.java': 'x' }), bomb]) {
    const result = await handle(request(formData({ source: new File([source], 'sources.zip') })), environment()); assert.equal(result.status, source === bomb ? 413 : 400);
  }
  assert.equal((await handle(request(formData({ jar: new File([sourceZip], 'mod.jar') })), environment())).status, 400);
  assert.equal((await handle(request(formData({ icon: new File(['<svg onload="alert(1)">'], 'icon.png') })), environment())).status, 400);
});
test('failed storage rolls back uploaded files and never confirms a submission', async () => {
  const env = environment(), put = env.SUBMISSIONS.put.bind(env.SUBMISSIONS);
  env.SUBMISSIONS.put = async (key, value) => { if (key.startsWith('submissions/')) throw Error('Storage unavailable'); return put(key, value); };
  const result = await handle(request(), env); assert.equal(result.status, 503); assert.equal(env.SUBMISSIONS.data.size, 0);
});
test('moderation secret is required and unknown routes are never served', async () => {
  const env = environment();
  assert.equal((await handle(new Request(root + '/admin/submissions', { headers: { Authorization: 'Bearer wrong' } }), env)).status, 401);
  delete env.ADMIN_TOKEN;
  assert.equal((await handle(new Request(root + '/admin/submissions', { headers: auth }), env)).status, 401);
  assert.equal((await handle(new Request(root + '/health'), env)).status, 200);
  assert.equal((await handle(new Request(root + '/admin/submissions', { method: 'POST' }), env)).status, 401);
  assert.equal((await handle(new Request('https://plugins.voidwake.fr/elsewhere'), env)).status, 404);
});
test('approved catalogue paginates without leaking private records', async () => {
  const env = environment();
  for (let i = 0; i < 42; i++) await env.SUBMISSIONS.put(`approved/${String(i).padStart(3, '0')}.json`, JSON.stringify({ name: `Module ${i}` }));
  const first = await (await handle(new Request(root + '/catalogue'), env)).json(); assert.equal(first.addons.length, 40); assert.ok(first.cursor);
  const second = await (await handle(new Request(root + '/catalogue?cursor=' + first.cursor), env)).json(); assert.equal(second.addons.length, 2); assert.equal(second.cursor, null);
});
test('archive validation reads valid compressed source files', () => { assert.ok(archive(sourceZip).has('src/example/Module.java')); });
test('a stale storage listing cannot break the moderation queue after deletion', async () => {
  const env = environment();
  env.SUBMISSIONS.list = async () => ({ objects: [{ key: 'submissions/deleted.json' }], truncated: false });
  const response = await handle(new Request(root + '/admin/submissions', { headers: auth }), env);
  assert.equal(response.status, 200); assert.deepEqual((await response.json()).submissions, []);
});

test('optional text fields may be omitted without blocking a valid submission', async () => {
  const env = environment(), form = request();
  const payload = await form.formData(); payload.delete('contact');
  const response = await handle(new Request(root + '/submissions', { method: 'POST', headers: { Origin: 'https://plugins.voidwake.fr' }, body: payload }), env);
  assert.equal(response.status, 201, await response.text());
});
