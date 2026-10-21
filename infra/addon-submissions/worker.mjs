import { communityService } from './community-service.mjs';

const ROOT = '/minerite-companion/api/addons';
const LIMIT = 25 * 1024 * 1024;
const TYPES = new Set(['module', 'hud', 'theme', 'layout']);
const ID = /^[a-f0-9-]{36}$/;
const encoder = new TextEncoder();

export class UploadStore {
  constructor(namespace) { this.namespace = namespace; }
  async put(key, value) {
    const data = typeof value === 'string' ? encoder.encode(value) : value;
    const buffer = data.byteOffset === 0 && data.byteLength === data.buffer.byteLength ? data.buffer : data.buffer.slice(data.byteOffset, data.byteOffset + data.byteLength);
    await this.namespace.put(key, buffer, { metadata: { size: data.byteLength } });
  }
  async get(key) {
    const { value, metadata } = await this.namespace.getWithMetadata(key, { type: 'stream', cacheTtl: 60 });
    return value === null ? null : { body: value, size: metadata.size, json: () => new Response(value).json() };
  }
  async delete(keys) { await Promise.all((Array.isArray(keys) ? keys : [keys]).map(key => this.namespace.delete(key))); }
  async list(options) {
    const result = await this.namespace.list(options);
    return { objects: result.keys.map(key => ({ key: key.name })), truncated: !result.list_complete, cursor: result.cursor };
  }
}

class Rejection extends Error {
  constructor(message, status = 400) { super(message); this.status = status; }
}

function json(value, status = 200, headers = {}) {
  return Response.json(value, { status, headers: { 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff', ...headers } });
}

async function bytes(stream, max) {
  const reader = stream.getReader(), parts = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.length;
      if (total > max) throw new Rejection('Le fichier dépasse la taille autorisée.', 413);
      parts.push(value);
    }
  } catch (error) { await reader.cancel().catch(() => {}); throw error; }
  const result = new Uint8Array(total);
  let offset = 0;
  for (const part of parts) { result.set(part, offset); offset += part.length; }
  return result;
}

export function archive(data) {
  const view = new DataView(data.buffer, data.byteOffset, data.byteLength);
  if (data.length < 22 || view.getUint32(0, true) !== 0x04034b50) throw new Rejection('Archive ZIP ou JAR invalide.');
  let end = data.length - 22;
  while (end >= Math.max(0, data.length - 65557) && view.getUint32(end, true) !== 0x06054b50) end--;
  if (end < Math.max(0, data.length - 65557)) throw new Rejection('Archive incomplète.');
  const count = view.getUint16(end + 10, true), size = view.getUint32(end + 12, true), start = view.getUint32(end + 16, true);
  if (view.getUint16(end + 4, true) || view.getUint16(end + 6, true) || count !== view.getUint16(end + 8, true) || !count || count > 5000 || start + size !== end || end + 22 + view.getUint16(end + 20, true) !== data.length) throw new Rejection('Format d’archive non pris en charge.');
  const entries = new Map();
  let position = start, expanded = 0;
  for (let i = 0; i < count; i++) {
    if (position + 46 > end || view.getUint32(position, true) !== 0x02014b50) throw new Rejection('Index de l’archive invalide.');
    const flags = view.getUint16(position + 8, true), method = view.getUint16(position + 10, true);
    const compressed = view.getUint32(position + 20, true), uncompressed = view.getUint32(position + 24, true);
    const length = view.getUint16(position + 28, true), extra = view.getUint16(position + 30, true), comment = view.getUint16(position + 32, true);
    const local = view.getUint32(position + 42, true), next = position + 46 + length + extra + comment;
    if (next > end || flags & 1 || ![0, 8].includes(method) || local + 30 > start || view.getUint32(local, true) !== 0x04034b50) throw new Rejection('Archive chiffrée ou structure invalide.');
    const name = new TextDecoder('utf-8', { fatal: true }).decode(data.subarray(position + 46, position + 46 + length));
    if (!name || /[\x00-\x1f\\:]/.test(name) || name.startsWith('/') || name.split('/').includes('..') || entries.has(name)) throw new Rejection('Chemin invalide ou fichier en double dans l’archive.');
    expanded += uncompressed;
    if (expanded > 64 * 1024 * 1024) throw new Rejection('L’archive décompressée dépasse 64 Mio.', 413);
    const localNameLength = view.getUint16(local + 26, true), offset = local + 30 + localNameLength + view.getUint16(local + 28, true);
    const localName = new TextDecoder().decode(data.subarray(local + 30, local + 30 + localNameLength));
    if (localName !== name || view.getUint16(local + 8, true) !== method || offset + compressed > start) throw new Rejection('Structure de fichier invalide.');
    entries.set(name, { method, compressed, uncompressed, offset });
    position = next;
  }
  if (position !== end) throw new Rejection('Index de l’archive incohérent.');
  return entries;
}

async function manifest(data, entries) {
  const entry = entries.get('fabric.mod.json');
  if (!entry || entry.uncompressed > 65536 || ![...entries.keys()].some(name => name.endsWith('.class'))) throw new Rejection('Le JAR doit contenir un mod Fabric compilé et fabric.mod.json.');
  let raw = data.subarray(entry.offset, entry.offset + entry.compressed);
  if (entry.method === 8) raw = await bytes(new Blob([raw]).stream().pipeThrough(new DecompressionStream('deflate-raw')), 65536);
  let value;
  try { value = JSON.parse(new TextDecoder().decode(raw)); } catch { throw new Rejection('Le fichier fabric.mod.json est invalide.'); }
  if (value.schemaVersion !== 1 || !/^[a-z][a-z0-9_-]{1,63}$/.test(value.id) || typeof value.version !== 'string' || value.version.length > 80) throw new Rejection('Identifiant ou version Fabric invalide.');
  if (['minerite_companion','kiru_pickaxe_swing','fabric-api','fabricloader','minecraft','java'].includes(value.id)) throw new Rejection('Cet identifiant est réservé et ne peut pas être utilisé pour une extension.');
  if (!value.entrypoints?.['minerite-companion'] || !value.depends?.minerite_companion) throw new Rejection('Le JAR doit déclarer le point d’entrée minerite-companion et sa dépendance minerite_companion.');
  if (!value.depends || typeof value.depends !== 'object' || Object.entries(value.depends).length > 64 || Object.values(value.depends).some(v => typeof v !== 'string' && !Array.isArray(v))) throw new Rejection('Dépendances Fabric invalides.');
  return { modId: value.id, version: value.version, dependencies: value.depends };
}

function field(form, name, min, max) {
  const value = form.get(name);
  if (value === null && min === 0) return '';
  if (typeof value !== 'string' || value.trim().length < min || value.trim().length > max || /[\x00-\x08\x0b\x0c\x0e-\x1f]/.test(value)) throw new Rejection(`Champ « ${name} » invalide.`);
  return value.trim();
}

async function upload(form, name, extension, max, optional = false) {
  const file = form.get(name);
  if ((!file || file.size === 0) && optional) return null;
  if (!file || typeof file.arrayBuffer !== 'function' || file.size < 1 || file.size > max || !file.name.toLowerCase().endsWith(extension)) throw new Rejection(`Fichier ${name} invalide ou trop volumineux.`);
  return new Uint8Array(await file.arrayBuffer());
}

async function digest(data) {
  return [...new Uint8Array(await crypto.subtle.digest('SHA-256', data))].map(x => x.toString(16).padStart(2, '0')).join('');
}

async function submit(request, env) {
  if (request.headers.get('Origin') !== env.SITE_ORIGIN || request.headers.get('Sec-Fetch-Site') === 'cross-site') throw new Rejection('Origine de la demande refusée.', 403);
  if (!env.SUBMISSIONS || !env.SUBMIT_LIMIT) throw new Rejection('Les dépôts sont temporairement indisponibles.', 503);
  const { success } = await env.SUBMIT_LIMIT.limit({ key: request.headers.get('CF-Connecting-IP') || 'unknown' });
  if (!success) throw new Rejection('Trop de demandes. Réessayez dans une minute.', 429);
  if (!request.headers.get('Content-Type')?.startsWith('multipart/form-data; boundary=')) throw new Rejection('Formulaire de dépôt invalide.');
  if (Number(request.headers.get('Content-Length')) > LIMIT) throw new Rejection('Le dépôt dépasse 25 Mio.', 413);
  const body = await bytes(request.body, LIMIT);
  const form = await new Response(body, { headers: { 'Content-Type': request.headers.get('Content-Type') } }).formData();
  if (form.get('website')) throw new Rejection('Demande refusée.', 400);
  const name = field(form, 'name', 3, 70), author = env.CREATOR?.display_name || field(form, 'author', 2, 60), description = field(form, 'description', 80, 3000);
  const category = field(form, 'category', 2, 10), contact = field(form, 'contact', 0, 160);
  const minecraft = [...new Set(form.getAll('minecraft'))];
  if (!TYPES.has(category) || !minecraft.length || minecraft.some(v => !['26.2', '26.3'].includes(v)) || form.get('consent') !== 'yes') throw new Rejection('Vérifiez la catégorie, les versions et l’autorisation de publication.');
  const source = await upload(form, 'source', '.zip', 16 * 1024 * 1024);
  const jar = await upload(form, 'jar', '.jar', 8 * 1024 * 1024);
  let icon = await upload(form, 'icon', '.png', 512 * 1024, true);
  const sourceEntries = archive(source), jarEntries = archive(jar);
  if (![...sourceEntries.keys()].some(name => name.endsWith('.java'))) throw new Rejection('Le ZIP doit contenir les sources Java du projet.');
  if (icon && (icon.length < 24 || [...icon.subarray(0, 8)].join() !== '137,80,78,71,13,10,26,10' || new DataView(icon.buffer).getUint32(16) > 1024 || new DataView(icon.buffer).getUint32(20) > 1024)) throw new Rejection('L’icône doit être un PNG de 1 024 × 1 024 pixels maximum.');
  const identity = await manifest(jar, jarEntries);
  const changelog = env.CREATOR ? field(form, 'changelog', 20, 3000) : '';
  const installation = env.CREATOR ? field(form, 'installation', 0, 2000) : '';
  if (typeof identity.dependencies.minecraft === 'string' && /^26\.[23]$/.test(identity.dependencies.minecraft) && minecraft.some(version => version !== identity.dependencies.minecraft)) throw new Rejection('Les versions testées ne correspondent pas à la dépendance Minecraft du JAR.');
  const screenshots = [];
  const images = form.getAll('screenshots');
  if (images.length > 3) throw new Rejection('Ajoutez au maximum trois captures.');
  for (const image of images) {
    if (!image || typeof image.arrayBuffer !== 'function' || image.size < 12 || image.size > 1024 * 1024) throw new Rejection('Chaque capture doit être une image WebP de 1 Mio maximum.');
    const data = new Uint8Array(await image.arrayBuffer());
    if (new TextDecoder().decode(data.subarray(0, 4)) !== 'RIFF' || new TextDecoder().decode(data.subarray(8, 12)) !== 'WEBP') throw new Rejection('Format de capture invalide.');
    screenshots.push(data);
  }
  const base = env.MEDIA_BASE ? await env.MEDIA_BASE(form, identity.modId) : null;
  if (base) {
    if (!icon && base.icon) { const object = await env.SUBMISSIONS.get(`files/${base.id}/icon.png`); if (object) icon = await bytes(object.body, 512 * 1024); }
    if (!screenshots.length) for (let index = 0; index < (base.screenshots || []).length; index++) {
      const object = await env.SUBMISSIONS.get(`files/${base.id}/screenshot-${index}.webp`);
      if (object) screenshots.push(await bytes(object.body, 1024 * 1024));
    }
  }
  const id = crypto.randomUUID(), key = `files/${id}/`;
  const record = { id, name, author, description, category, contact, minecraft, ...identity, changelog, installation, screenshots: screenshots.map((_, i) => `screenshot-${i}.webp`), status: 'pending', created: new Date().toISOString(), jarSize: jar.length, sourceSize: source.length, sha256: await digest(jar), sourceSha256: await digest(source), icon: Boolean(icon) };
  try {
    await env.SUBMISSIONS.put(key + 'source.zip', source);
    await env.SUBMISSIONS.put(key + 'addon.jar', jar);
    if (icon) await env.SUBMISSIONS.put(key + 'icon.png', icon);
    for (let index = 0; index < screenshots.length; index++) await env.SUBMISSIONS.put(key + `screenshot-${index}.webp`, screenshots[index]);
    if (env.SAVE_SUBMISSION) await env.SAVE_SUBMISSION(record, form);
    else await env.SUBMISSIONS.put(`submissions/${id}.json`, JSON.stringify(record));
  } catch (error) {
    await Promise.allSettled(['source.zip', 'addon.jar', 'icon.png', ...record.screenshots].map(file => env.SUBMISSIONS.delete(key + file)));
    throw error;
  }
  return json({ id, status: 'pending', message: 'Projet reçu. Il sera examiné avant publication.' }, 201);
}

function publicRecord(record) {
  const { id, name, author, description, category, minecraft, modId, version, jarSize, sha256, approved } = record;
  return { id, name, author, description, category, minecraft, modId, version, size: jarSize, sha256, approved, type: 'java', icon: record.icon ? `${ROOT}/files/${id}/icon.png` : null, download: `${ROOT}/files/${id}/addon.jar` };
}

async function authorize(request, env) {
  const token = request.headers.get('Authorization') || '';
  if (!env.ADMIN_TOKEN || env.ADMIN_TOKEN.length < 32 || await digest(encoder.encode(token)) !== await digest(encoder.encode(`Bearer ${env.ADMIN_TOKEN}`))) throw new Rejection('Accès refusé.', 401);
}

async function record(env, id) {
  if (!ID.test(id)) throw new Rejection('Projet introuvable.', 404);
  const object = await env.SUBMISSIONS.get(`submissions/${id}.json`);
  if (!object) throw new Rejection('Projet introuvable.', 404);
  return object.json();
}

async function fileResponse(env, id, file, isAdmin = false) {
  const item = await record(env, id);
  if (!isAdmin && (item.status !== 'approved' || item.projectWithdrawn || file === 'source.zip')) throw new Rejection('Fichier introuvable.', 404);
  if (!['addon.jar', 'source.zip', 'icon.png', 'screenshot-0.webp', 'screenshot-1.webp', 'screenshot-2.webp'].includes(file)) throw new Rejection('Fichier introuvable.', 404);
  const object = await env.SUBMISSIONS.get(`files/${id}/${file}`);
  if (!object) throw new Rejection('Fichier introuvable.', 404);
  const icon = file === 'icon.png', image = icon || file.endsWith('.webp');
  return new Response(object.body, { headers: { 'Content-Type': image ? icon ? 'image/png' : 'image/webp' : 'application/octet-stream', 'Content-Disposition': `${image ? 'inline' : 'attachment'}; filename="${image ? file : item.modId + '-' + item.version.replace(/[^a-zA-Z0-9._-]/g, '_') + (file === 'addon.jar' ? '.jar' : '-sources.zip')}"`, 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff', 'Content-Security-Policy': "default-src 'none'; sandbox", 'Content-Length': String(object.size) } });
}

export async function handle(request, env) {
  if (env.ADDON_UPLOADS && !env.SUBMISSIONS) env = { ...env, SUBMISSIONS: new UploadStore(env.ADDON_UPLOADS) };
  try {
    const url = new URL(request.url), path = url.pathname.slice(ROOT.length);
    if (!url.pathname.startsWith(ROOT + '/')) return json({ error: 'Page introuvable.' }, 404);
    if (env.COMMUNITY) {
      const response = await communityService(request, env, { json, Rejection, bytes, digest, submit, publicRecord, fileResponse, authorize });
      if (response) return response;
    }
    if (path === '/submissions' && request.method === 'POST') return await submit(request, env);
    if (path === '/health' && request.method === 'GET') return json({ available: Boolean(env.SUBMISSIONS && env.SUBMIT_LIMIT), accounts: Boolean(env.COMMUNITY) });
    if (path === '/catalogue' && request.method === 'GET') {
      const listed = await env.SUBMISSIONS.list({ prefix: 'approved/', limit: 40, cursor: url.searchParams.get('cursor') || undefined });
      const addons = [];
      for (const object of listed.objects) {
        const item = await env.SUBMISSIONS.get(object.key);
        if (item) addons.push(await item.json());
      }
      return json({ schema: 1, addons, cursor: listed.truncated ? listed.cursor : null });
    }
    const download = /^\/files\/([a-f0-9-]{36})\/(addon.jar|icon.png)$/.exec(path);
    if (download && request.method === 'GET') return await fileResponse(env, download[1], download[2]);
    if (path.startsWith('/admin/')) {
      await authorize(request, env);
      if (path === '/admin/submissions' && request.method === 'GET') {
        const listed = await env.SUBMISSIONS.list({ prefix: 'submissions/', limit: 50, cursor: url.searchParams.get('cursor') || undefined });
        const records = await Promise.all(listed.objects.map(async object => {
          const item = await env.SUBMISSIONS.get(object.key);
          return item ? item.json() : null;
        }));
        const submissions = records.filter(Boolean);
        return json({ submissions, cursor: listed.truncated ? listed.cursor : null });
      }
      const file = /^\/admin\/files\/([a-f0-9-]{36})\/(addon.jar|source.zip|icon.png)$/.exec(path);
      if (file && request.method === 'GET') return await fileResponse(env, file[1], file[2], true);
      const review = /^\/admin\/submissions\/([a-f0-9-]{36})$/.exec(path);
      if (review && request.method === 'DELETE') {
        await record(env, review[1]);
        await env.SUBMISSIONS.delete(`approved/${review[1]}.json`);
        await env.SUBMISSIONS.delete(`submissions/${review[1]}.json`);
        await env.SUBMISSIONS.delete([`files/${review[1]}/source.zip`, `files/${review[1]}/addon.jar`, `files/${review[1]}/icon.png`]);
        return json({ deleted: review[1] });
      }
      if (review && request.method === 'PATCH') {
        if (Number(request.headers.get('Content-Length')) > 4096) throw new Rejection('Demande trop volumineuse.', 413);
        const input = JSON.parse(new TextDecoder().decode(await bytes(request.body, 4096)));
        if (!['approved', 'rejected', 'pending'].includes(input.status) || input.status === 'approved' && input.reviewed !== true) throw new Rejection('Statut de revue invalide.');
        const item = await record(env, review[1]);
        item.status = input.status;
        item.reason = String(input.reason || '').slice(0, 1000);
        if (item.status === 'approved') item.approved = new Date().toISOString();
        await env.SUBMISSIONS.put(`submissions/${item.id}.json`, JSON.stringify(item));
        if (item.status === 'approved') await env.SUBMISSIONS.put(`approved/${item.id}.json`, JSON.stringify(publicRecord(item)));
        else await env.SUBMISSIONS.delete(`approved/${item.id}.json`);
        return json({ id: item.id, status: item.status });
      }
    }
    return json({ error: 'Page introuvable.' }, 404);
  } catch (error) {
    if (error instanceof Rejection) return json({ error: error.message }, error.status);
    return json({ error: 'Le service est indisponible. Votre dépôt n’a pas été confirmé. Réessayez plus tard.' }, 503);
  }
}

export default { fetch: handle };
