import { test } from 'node:test';
import assert from 'node:assert/strict';
import { zip, sourceZip } from './worker.test.mjs';

const root = process.env.COMMUNITY_TEST_URL || 'http://127.0.0.1:8787/minerite-companion/api/addons';
const origin = 'http://127.0.0.1:8790';
const ownerToken = 'local-test-token-at-least-thirty-two-characters';
const suffix = () => crypto.randomUUID().slice(0, 8);
function client() {
  let cookie = ''; const address = suffix();
  return async (route, body, method = body ? 'POST' : 'GET', extra = {}) => {
    const response = await fetch(root + route, { method, headers: { Origin: origin, 'CF-Connecting-IP': route === '/submissions' ? suffix() : address, ...(cookie ? { Cookie: cookie } : {}), ...(body && !(body instanceof FormData) ? { 'Content-Type': 'application/json' } : {}), ...extra }, body: body ? body instanceof FormData ? body : JSON.stringify(body) : undefined });
    if (response.headers.has('Set-Cookie')) cookie = response.headers.get('Set-Cookie').split(';')[0];
    const type = response.headers.get('Content-Type') || '';
    const data = type.includes('json') ? await response.json() : new Uint8Array(await response.arrayBuffer());
    return { status: response.status, data, headers: response.headers };
  };
}
async function creator() { const call = client(), username = 'qa_' + suffix(), password = 'QA creator password ' + suffix(); const result = await call('/auth/register', { username, password }); assert.equal(result.status, 200, JSON.stringify(result.data)); return { call, username, password, recoveryCode: result.data.recoveryCode }; }
function submission(id, version = '1.0.0', targets = ['26.3']) {
  const form = new FormData();
  for (const [key, value] of Object.entries({ name: 'Carnet QA', author: 'spoofed author', description: 'Cette extension affiche les blocs minés sur le HUD et ouvre un carnet consultable avec F8. Le joueur peut modifier sa position et masquer le panneau depuis ses réglages.', category: 'hud', contact: 'private-contact', consent: 'yes', changelog: 'Première version du carnet avec compteur de blocs et réglages.', installation: 'Ouvrez le carnet avec F8.' })) form.append(key, value);
  for (const target of targets) form.append('minecraft', target);
  const jar = zip({ 'fabric.mod.json': JSON.stringify({ schemaVersion: 1, id, version, entrypoints: { 'minerite-companion': ['example.Module'] }, depends: { minerite_companion: '>=1.46.0-major-beta.3', minecraft: targets.length > 1 ? targets : targets[0] } }), 'example/Module.class': '\xca\xfe\xba\xbe' }, true);
  form.append('source', new File([sourceZip], 'sources.zip')); form.append('jar', new File([jar], 'module.jar'));
  return form;
}
const admin = client();
const adminHeaders = { Authorization: `Bearer ${ownerToken}` };
async function decision(id, status, reason = '') { return admin('/admin/submissions/' + id, { status, reason, reviewed: true }, 'PATCH', adminHeaders); }

test('accounts issue HttpOnly sessions; passwords, recovery hashes and other accounts remain private', async () => {
  const member = await creator(), other = client();
  assert.match(member.recoveryCode, /^[a-f0-9]{48}$/);
  const session = await member.call('/auth/session'); assert.equal(session.data.user.username, member.username); assert.equal(session.data.user.role, 'creator'); assert.ok(!('password_hash' in session.data.user));
  assert.equal((await member.call('/admin/submissions')).status, 403);
  assert.equal((await other('/auth/login', { username: member.username, password: 'wrong' })).status, 401);
  assert.equal((await other('/auth/login', { username: member.username, password: member.password })).status, 200);
  assert.equal((await member.call('/auth/logout', {})).status, 200); assert.equal((await member.call('/creator/projects')).status, 401);
  const recovery = await member.call('/auth/recover', { username: member.username, recoveryCode: member.recoveryCode, password: 'A replacement password 1234' }); assert.equal(recovery.status, 200); assert.notEqual(recovery.data.recoveryCode, member.recoveryCode);
  assert.equal((await other('/creator/projects')).status, 401);
  assert.equal((await member.call('/auth/recover', { username: member.username, recoveryCode: member.recoveryCode, password: 'Another replacement password' })).status, 401);
});
test('reserved owner cannot be registered and owner login links are single use', async () => {
  const guest = client(); assert.equal((await guest('/auth/register', { username: 'KiruGoldzZz', password: 'not a valid owner account' })).status, 409);
  const result = await admin('/admin/login-links', {}, 'POST', adminHeaders); assert.equal(result.status, 200);
  const token = new URLSearchParams(new URL(result.data.url).hash.slice(1)).get('login');
  const owner = client(); assert.equal((await owner('/auth/owner-link', { token })).data.user.role, 'admin'); assert.equal((await guest('/auth/owner-link', { token })).status, 401);
  assert.equal((await owner('/admin/submissions')).status, 200);
});
test('project ownership, immutable approved versions, isolated updates, withdrawal and private files', async () => {
  const member = await creator(), other = await creator(), modId = 'qa_module_' + suffix();
  assert.equal((await client()('/submissions', submission(modId))).status, 401);
  const payload = submission(modId); payload.append('screenshots', new File([Buffer.from('RIFF1234WEBPtest')], 'capture.webp'));
  const first = await member.call('/submissions', payload); assert.equal(first.status, 201, JSON.stringify(first.data)); const id = first.data.id;
  const projects = await member.call('/creator/projects'); assert.equal(projects.data.projects[0].author, member.username); assert.equal(projects.data.projects[0].status, 'pending');
  assert.equal((await other.call('/creator/projects/' + modId)).status, 404);
  assert.equal((await other.call('/creator/files/' + id + '/source.zip')).status, 404);
  assert.equal((await other.call('/submissions', submission(modId, '2.0.0'))).status, 409);
  assert.equal((await member.call('/files/' + id + '/addon.jar')).status, 404);
  assert.equal((await member.call('/projects/' + modId)).status, 404);
  assert.equal((await decision(id, 'approved')).status, 200);
  const page = await member.call('/projects/' + modId); assert.equal(page.status, 200); assert.equal(page.data.project.version, '1.0.0'); assert.equal(page.data.project.screenshots.length, 1); assert.ok(!JSON.stringify(page.data).includes('private-contact'));
  assert.equal((await member.call('/files/' + id + '/addon.jar')).status, 200);
  assert.equal((await member.call('/files/' + id + '/source.zip')).status, 404);
  assert.equal((await member.call('/submissions', submission(modId))).status, 409);
  const update = submission(modId, '1.1.0'); update.append('project', modId); update.append('mediaBase', id); update.append('inheritMedia', 'yes');
  const second = await member.call('/submissions', update); assert.equal(second.status, 201, JSON.stringify(second.data));
  assert.equal((await member.call('/projects/' + modId)).data.project.version, '1.0.0');
  assert.equal((await decision(second.data.id, 'rejected', 'La description ne correspond pas au comportement constaté.')).status, 200);
  assert.equal((await member.call('/projects/' + modId)).data.project.version, '1.0.0');
  assert.equal((await decision(id, 'withdrawn', 'Version retirée pour corriger un problème de compatibilité.')).status, 200);
  assert.equal((await member.call('/releases/' + id)).status, 404); assert.equal((await member.call('/files/' + id + '/addon.jar')).status, 404);
  await admin('/admin/submissions/' + id, null, 'DELETE', adminHeaders); await admin('/admin/submissions/' + second.data.id, null, 'DELETE', adminHeaders);
});
test('the same release version can target different Minecraft versions without overlapping artifacts', async () => {
  const member = await creator(), modId = 'qa_targets_' + suffix();
  const first = await member.call('/submissions', submission(modId, '1.0.0', ['26.2'])); assert.equal(first.status, 201);
  const second = await member.call('/submissions', submission(modId, '1.0.0', ['26.3'])); assert.equal(second.status, 201, JSON.stringify(second.data));
  const overlap = await member.call('/submissions', submission(modId, '1.0.0', ['26.2', '26.3'])); assert.equal(overlap.status, 409);
  for (const item of [first, second]) await admin('/admin/submissions/' + item.data.id, null, 'DELETE', adminHeaders);
});
