import fs from 'node:fs/promises';
import path from 'node:path';

const [action, id, ...options] = process.argv.slice(2);
const credentials = JSON.parse(await fs.readFile('.env.addon-admin', 'utf8'));
const endpoint = credentials.endpoint;
async function call(route, init = {}) {
  const response = await fetch(endpoint + route, { ...init, headers: { Authorization: `Bearer ${credentials.token}`, ...init.headers } });
  if (!response.ok) { const data = await response.json().catch(() => ({})); throw Error(data.error || `Service indisponible (${response.status})`); }
  return response;
}
if (action === 'login') {
  const data = await (await call('/admin/login-links', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{}' })).json();
  console.log('Lien privé valable dix minutes, utilisable une seule fois :\n' + data.url);
} else if (action === 'list') {
  let cursor = '';
  do {
    const data = await (await call('/admin/submissions' + (cursor ? '?cursor=' + encodeURIComponent(cursor) : ''))).json();
    for (const item of data.submissions) console.log(JSON.stringify(item, null, 2));
    cursor = data.cursor;
  } while (cursor);
} else if (['download', 'approve', 'reject', 'withdraw'].includes(action)) {
  if (!/^[a-f0-9-]{36}$/.test(id || '')) throw Error('Référence de dépôt invalide.');
  if (action === 'download') {
    const directory = path.resolve('build/addon-reviews', id);
    await fs.mkdir(directory, { recursive: true });
    for (const file of ['source.zip', 'addon.jar', 'icon.png']) {
      const response = await fetch(`${endpoint}/admin/files/${id}/${file}`, { headers: { Authorization: `Bearer ${credentials.token}` } });
      if (file === 'icon.png' && response.status === 404) continue;
      if (!response.ok) throw Error(`Téléchargement impossible (${response.status}).`);
      await fs.writeFile(path.join(directory, file), new Uint8Array(await response.arrayBuffer()));
    }
    console.log(`Fichiers enregistrés dans ${directory}`);
  } else {
    if (action === 'approve' && !options.includes('--reviewed')) throw Error('Examinez les sources et le JAR, puis ajoutez --reviewed pour approuver.');
    const reason = options.filter(value => value !== '--reviewed').join(' ');
    console.log(await (await call('/admin/submissions/' + id, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: action === 'approve' ? 'approved' : action === 'withdraw' ? 'withdrawn' : 'rejected', reviewed: action === 'approve', reason }) })).json());
  }
} else {
  console.log('Usage : node infra/addon-submissions/moderate.mjs login | list | download <id> | approve <id> --reviewed | reject <id> <raison> | withdraw <id> <raison>');
}
