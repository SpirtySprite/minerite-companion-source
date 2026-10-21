const ROOT = '/minerite-companion/api/addons';
const encoder = new TextEncoder();
const hex = bytes => [...bytes].map(value => value.toString(16).padStart(2, '0')).join('');
const random = (size = 32) => hex(crypto.getRandomValues(new Uint8Array(size)));
const unhex = value => Uint8Array.from(value.match(/../g), byte => parseInt(byte, 16));
const now = () => Math.floor(Date.now() / 1000);

export async function communityService(request, env, h) {
  const db = env.COMMUNITY, url = new URL(request.url), path = url.pathname.slice(ROOT.length), method = request.method;
  const query = (sql, ...args) => db.prepare(sql).bind(...args);
  const fail = (message, status = 400) => { throw new h.Rejection(message, status); };
  const publicUser = user => user ? { id: user.id, username: user.username, name: user.display_name, role: user.role, passwordSet: Boolean(user.password_hash) } : null;
  const cookie = (token, age = 604800) => `mc_creator=${token}; Path=${ROOT}/; HttpOnly; SameSite=Strict; Max-Age=${age}${env.SITE_ORIGIN.startsWith('https:') ? '; Secure' : ''}`;
  const currentToken = () => /(?:^|;\s*)mc_creator=([a-f0-9]{64})(?:;|$)/.exec(request.headers.get('Cookie') || '')?.[1];
  let cachedUser;
  async function user(required = true) {
    if (cachedUser === undefined) {
      const token = currentToken();
      cachedUser = token ? await query('SELECT c.*, s.created AS authenticated_at FROM creator_sessions s JOIN creators c ON c.id=s.user_id WHERE s.token_hash=? AND s.expires>?', await h.digest(encoder.encode(token)), now()).first() : null;
    }
    if (required && !cachedUser) fail('Connectez-vous pour continuer.', 401);
    return cachedUser;
  }
  async function administrator() {
    if (request.headers.has('Authorization')) { await h.authorize(request, env); return { id: 'owner', role: 'admin' }; }
    const account = await user();
    if (account.role !== 'admin') fail('Accès réservé à l’administration.', 403);
    return account;
  }
  function origin() {
    if (request.headers.get('Origin') !== env.SITE_ORIGIN || request.headers.get('Sec-Fetch-Site') === 'cross-site') fail('Origine de la demande refusée.', 403);
  }
  async function body() {
    if (!request.headers.get('Content-Type')?.startsWith('application/json')) fail('Une demande JSON est attendue.');
    try { return JSON.parse(new TextDecoder().decode(await h.bytes(request.body, 8192))); } catch (error) { if (error instanceof h.Rejection) throw error; fail('Demande JSON invalide.'); }
  }
  async function throttle(key, limit = env.AUTH_LIMIT) {
    if (!limit) fail('Le service de connexion est indisponible.', 503);
    if (!(await limit.limit({ key })).success) fail('Trop de tentatives. Réessayez dans une minute.', 429);
  }
  function username(input) {
    if (typeof input !== 'string' || !/^[a-zA-Z0-9_]{3,32}$/.test(input)) fail('Le pseudo doit contenir de 3 à 32 lettres, chiffres ou traits de soulignement.');
    return input.toLowerCase();
  }
  function password(input) {
    if (typeof input !== 'string' || input.length < 12 || input.length > 128) fail('Le mot de passe doit contenir entre 12 et 128 caractères.');
    return input;
  }
  async function passwordHash(value, salt) {
    if (!env.AUTH_PEPPER || env.AUTH_PEPPER.length < 32) fail('Le service de connexion est indisponible.', 503);
    const key = await crypto.subtle.importKey('raw', encoder.encode(env.AUTH_PEPPER), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
    const peppered = await crypto.subtle.sign('HMAC', key, encoder.encode(value));
    const material = await crypto.subtle.importKey('raw', peppered, 'PBKDF2', false, ['deriveBits']);
    return hex(new Uint8Array(await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: unhex(salt), iterations: 100000 }, material, 256)));
  }
  function equal(a, b) {
    if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false;
    let diff = 0; for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i); return diff === 0;
  }
  async function session(account, extra = {}) {
    const token = random(), hash = await h.digest(encoder.encode(token));
    await db.batch([query('DELETE FROM creator_sessions WHERE expires<?', now()), query('INSERT INTO creator_sessions(token_hash,user_id,created,expires) VALUES(?,?,?,?)', hash, account.id, now(), now() + 604800)]);
    return h.json({ user: publicUser(account), ...extra }, 200, { 'Set-Cookie': cookie(token) });
  }
  async function release(id) {
    const row = await query('SELECT r.*, p.withdrawn AS project_withdrawn, p.reason AS project_reason FROM community_releases r JOIN community_projects p ON p.id=r.project_id WHERE r.id=?', id).first();
    if (!row) fail('Version introuvable.', 404);
    return { ...JSON.parse(row.payload), status: row.status, reason: row.reason, ownerId: row.owner_id, projectId: row.project_id, projectWithdrawn: Boolean(row.project_withdrawn), projectReason: row.project_reason };
  }
  function publicRelease(item) {
    const result = h.publicRecord(item);
    return { ...result, projectId: item.projectId || item.modId, changelog: item.changelog || '', installation: item.installation || '', dependencies: item.dependencies || {}, status: item.status, reason: item.status === 'withdrawn' ? item.reason : '', screenshots: (item.screenshots || []).map((_, index) => `${ROOT}/files/${item.id}/screenshot-${index}.webp`), page: `extension?id=${encodeURIComponent(item.modId)}` };
  }
  const store = env.SUBMISSIONS;
  const canonicalEnv = { ...env, SUBMISSIONS: { ...store, get: async key => {
    const match = /^submissions\/([a-f0-9-]{36})\.json$/.exec(key);
    if (match) {
      const row = await query('SELECT id FROM community_releases WHERE id=?', match[1]).first();
      if (row) { const value = await release(row.id); return { json: async () => value }; }
    }
    return store.get(key);
  } } };
  if (!['GET', 'HEAD'].includes(method)) {
    if (path.startsWith('/admin/') && request.headers.has('Authorization')) await h.authorize(request, env);
    else origin();
  }
  if (path === '/auth/session' && method === 'GET') return h.json({ user: publicUser(await user(false)) });
  if (path === '/auth/register' && method === 'POST') {
    await throttle('register:' + (request.headers.get('CF-Connecting-IP') || 'unknown'), env.REGISTER_LIMIT);
    const input = await body(), name = username(input.username), pass = password(input.password);
    if (['kirugoldzzz', 'admin', 'moderation', 'minerite', 'companion'].includes(name)) fail('Ce pseudo est réservé.', 409);
    const salt = random(16), recoveryCode = random(24), account = { id: crypto.randomUUID(), username: name, display_name: input.username, role: 'creator', password_hash: await passwordHash(pass, salt) };
    try { await query('INSERT INTO creators(id,username,display_name,password_hash,salt,recovery_hash,created) VALUES(?,?,?,?,?,?,?)', account.id, name, account.display_name, account.password_hash, salt, await h.digest(encoder.encode(recoveryCode)), now()).run(); }
    catch (error) { if (String(error).includes('UNIQUE')) fail('Ce pseudo est déjà utilisé.', 409); throw error; }
    return session(account, { recoveryCode });
  }
  if ((path === '/auth/login' || path === '/auth/recover') && method === 'POST') {
    const input = await body(), name = username(input.username);
    await throttle('ip:' + (request.headers.get('CF-Connecting-IP') || 'unknown'));
    await throttle('account:' + name);
    const account = await query('SELECT * FROM creators WHERE username=?', name).first();
    if (path === '/auth/login') {
      const computed = await passwordHash(typeof input.password === 'string' ? input.password.slice(0, 129) : '', account?.salt || '0'.repeat(32));
      if (!account?.password_hash || !equal(computed, account.password_hash)) fail('Pseudo ou mot de passe incorrect.', 401);
      return session(account);
    }
    if (typeof input.recoveryCode !== 'string' || !/^[a-f0-9]{48}$/.test(input.recoveryCode)) fail('Pseudo ou code de récupération incorrect.', 401);
    const previous = await h.digest(encoder.encode(input.recoveryCode));
    if (!account || !equal(previous, account.recovery_hash)) fail('Pseudo ou code de récupération incorrect.', 401);
    const salt = random(16), recoveryCode = random(24), hash = await passwordHash(password(input.password), salt);
    const changed = await query('UPDATE creators SET password_hash=?,salt=?,recovery_hash=? WHERE id=? AND recovery_hash=? RETURNING id', hash, salt, await h.digest(encoder.encode(recoveryCode)), account.id, previous).first();
    if (!changed) fail('Ce code de récupération a déjà été utilisé.', 401);
    await query('DELETE FROM creator_sessions WHERE user_id=?', account.id).run();
    account.password_hash = hash;
    return session(account, { recoveryCode });
  }
  if (path === '/auth/logout' && method === 'POST') {
    const token = currentToken(); if (token) await query('DELETE FROM creator_sessions WHERE token_hash=?', await h.digest(encoder.encode(token))).run();
    return h.json({ signedOut: true }, 200, { 'Set-Cookie': cookie('', 0) });
  }
  if (path === '/auth/password' && method === 'POST') {
    const account = await user(), input = await body();
    await throttle('password:' + account.id);
    if (account.password_hash) {
      if (typeof input.currentPassword !== 'string' || !equal(await passwordHash(input.currentPassword.slice(0, 129), account.salt), account.password_hash)) fail('Le mot de passe actuel est incorrect.', 401);
    } else if (account.role !== 'admin' || account.authenticated_at < now() - 600) fail('Reconnectez-vous avec un lien privé pour définir le mot de passe.', 401);
    const salt = random(16), recoveryCode = random(24), hash = await passwordHash(password(input.password), salt);
    await db.batch([query('UPDATE creators SET password_hash=?,salt=?,recovery_hash=? WHERE id=?', hash, salt, await h.digest(encoder.encode(recoveryCode)), account.id), query('DELETE FROM creator_sessions WHERE user_id=?', account.id)]);
    account.password_hash = hash;
    return session(account, { recoveryCode });
  }
  if (path === '/admin/login-links' && method === 'POST') {
    await h.authorize(request, env);
    const token = random();
    await db.batch([query('DELETE FROM owner_login_links WHERE expires<?', now()), query('INSERT INTO owner_login_links(token_hash,expires) VALUES(?,?)', await h.digest(encoder.encode(token)), now() + 600)]);
    return h.json({ url: `${env.SITE_ORIGIN}/minerite-companion/moderation#login=${token}`, expiresIn: 600 });
  }
  if (path === '/auth/owner-link' && method === 'POST') {
    const input = await body(); await throttle('owner:' + (request.headers.get('CF-Connecting-IP') || 'unknown'));
    if (typeof input.token !== 'string' || !/^[a-f0-9]{64}$/.test(input.token)) fail('Lien privé invalide ou expiré.', 401);
    const used = await query('DELETE FROM owner_login_links WHERE token_hash=? AND expires>? RETURNING token_hash', await h.digest(encoder.encode(input.token)), now()).first();
    if (!used) fail('Lien privé invalide, expiré ou déjà utilisé.', 401);
    await query("INSERT OR IGNORE INTO creators(id,username,display_name,role,created) VALUES('owner','kirugoldzzz','KiruGoldzZz','admin',?)", now()).run();
    return session(await query("SELECT * FROM creators WHERE id='owner' AND role='admin'").first());
  }
  if (path === '/creator/projects' && method === 'GET') {
    const account = await user();
    const rows = await query('SELECT r.*,p.withdrawn FROM community_releases r JOIN community_projects p ON p.id=r.project_id WHERE r.owner_id=? ORDER BY r.created DESC,r.rowid DESC LIMIT 200', account.id).all();
    return h.json({ projects: rows.results.map(row => ({ ...JSON.parse(row.payload), status: row.status, reason: row.reason, projectId: row.project_id, projectWithdrawn: Boolean(row.withdrawn) })) });
  }
  const creatorProject = /^\/creator\/projects\/([a-z][a-z0-9_-]{1,63})$/.exec(path);
  if (creatorProject && method === 'GET') {
    const account = await user();
    const project = await query('SELECT * FROM community_projects WHERE id=? AND owner_id=?', creatorProject[1], account.id).first();
    if (!project) fail('Projet introuvable dans votre compte.', 404);
    const rows = await query('SELECT * FROM community_releases WHERE project_id=? ORDER BY created DESC,rowid DESC LIMIT 200', project.id).all();
    return h.json({ project: { id: project.id, withdrawn: Boolean(project.withdrawn), reason: project.reason }, releases: rows.results.map(row => ({ ...JSON.parse(row.payload), status: row.status, reason: row.reason })) });
  }
  const creatorFile = /^\/creator\/files\/([a-f0-9-]{36})\/(source.zip|addon.jar|icon.png|screenshot-[0-2].webp)$/.exec(path);
  if (creatorFile && method === 'GET') {
    const account = await user(), item = await release(creatorFile[1]);
    if (item.ownerId !== account.id && account.role !== 'admin') fail('Fichier introuvable.', 404);
    return h.fileResponse(canonicalEnv, creatorFile[1], creatorFile[2], true);
  }
  if (path === '/submissions' && method === 'POST') {
    const account = await user();
    return h.submit(request, { ...env, CREATOR: account, MEDIA_BASE: async (form, modId) => {
      if (form.get('inheritMedia') !== 'yes' || !form.get('mediaBase')) return null;
      const item = await release(String(form.get('mediaBase')));
      if (item.ownerId !== account.id || item.modId !== modId) fail('Les images ne proviennent pas de votre projet.', 403);
      return item;
    }, SAVE_SUBMISSION: async (item, form) => {
      const requested = String(form.get('project') || '');
      if (requested && requested !== item.modId) fail('Le JAR ne correspond pas au projet sélectionné.', 409);
      const project = await query('SELECT * FROM community_projects WHERE id=?', item.modId).first();
      if (project && project.owner_id !== account.id) fail('Cet identifiant Fabric appartient à un autre créateur.', 409);
      if (project?.withdrawn) fail('Ce projet est suspendu. Contactez la modération avant de proposer une mise à jour.', 409);
      const statements = [];
      if (!project) statements.push(query('INSERT INTO community_projects(id,owner_id,created) VALUES(?,?,?)', item.modId, account.id, now()));
      item.ownerId = account.id; item.projectId = item.modId;
      statements.push(query("INSERT INTO community_releases(id,project_id,owner_id,version,status,payload,created) VALUES(?,?,?,?,'pending',?,?)", item.id, item.modId, account.id, item.version, JSON.stringify(item), now()));
      try { await db.batch(statements); } catch (error) { if (/UNIQUE|version overlap/.test(String(error))) fail('Cette version existe déjà pour cette version de Minecraft ou cet identifiant vient d’être réservé. Choisissez une nouvelle version.', 409); throw error; }
    } });
  }
  if (path === '/catalogue' && method === 'GET') {
    const cursor = url.searchParams.get('cursor') || '', minecraft = url.searchParams.get('minecraft');
    const rows = await query("SELECT r.* FROM community_releases r JOIN community_projects p ON p.id=r.project_id WHERE r.status='approved' AND p.withdrawn=0 AND r.id>? ORDER BY r.id LIMIT 41", cursor).all();
    const addons = []; let size = 0, processed = 0;
    for (const row of rows.results.slice(0, 40)) {
      const item = publicRelease({ ...JSON.parse(row.payload), status: row.status });
      const length = encoder.encode(JSON.stringify(item)).byteLength;
      if (size + length > 400000 && processed > 0) break;
      size += length; processed++;
      if (!minecraft || item.minecraft.includes(minecraft)) addons.push(item);
    }
    return h.json({ schema: 1, addons, cursor: rows.results.length > processed && processed ? rows.results[processed - 1].id : null });
  }
  const projectPage = /^\/projects\/([a-z][a-z0-9_-]{1,63})$/.exec(path);
  const singleRelease = /^\/releases\/([a-f0-9-]{36})$/.exec(path);
  if (singleRelease && method === 'GET') {
    const item = await release(singleRelease[1]);
    if (item.status !== 'approved' || item.projectWithdrawn) fail('Cette version a été retirée ou n’est pas approuvée.', 404);
    return h.json({ schema: 1, addon: publicRelease(item) });
  }
  if (projectPage && method === 'GET') {
    const project = await query('SELECT * FROM community_projects WHERE id=? AND withdrawn=0', projectPage[1]).first();
    if (!project) fail('Extension introuvable ou retirée du catalogue.', 404);
    const rows = await query("SELECT * FROM community_releases WHERE project_id=? AND approved_at IS NOT NULL ORDER BY approved_at DESC,rowid DESC", project.id).all();
    const versions = rows.results.map(row => publicRelease({ ...JSON.parse(row.payload), status: row.status, reason: row.reason }));
    const latest = versions.find(item => item.status === 'approved');
    if (!latest) fail('Aucune version approuvée n’est disponible.', 404);
    return h.json({ project: { ...latest, id: project.id }, versions });
  }
  const file = /^\/files\/([a-f0-9-]{36})\/(addon.jar|icon.png|screenshot-[0-2].webp)$/.exec(path);
  if (file && method === 'GET') {
    const item = await release(file[1]);
    if (item.status !== 'approved' || item.projectWithdrawn) fail('Cette version n’est pas disponible au téléchargement.', 404);
    return h.fileResponse(canonicalEnv, file[1], file[2]);
  }
  if (path.startsWith('/admin/')) {
    const admin = await administrator();
    if (path === '/admin/submissions' && method === 'GET') {
      const status = url.searchParams.get('status') || 'pending', cursor = url.searchParams.get('cursor') || '';
      if (!['pending', 'approved', 'rejected', 'withdrawn', 'all'].includes(status)) fail('Filtre invalide.');
      const rows = await query("SELECT r.*,c.display_name,p.withdrawn,p.reason AS project_reason FROM community_releases r JOIN creators c ON c.id=r.owner_id JOIN community_projects p ON p.id=r.project_id WHERE (?='all' OR r.status=?) AND r.id>? ORDER BY r.id LIMIT 51", status, status, cursor).all();
      const selected = rows.results.slice(0, 50);
      return h.json({ submissions: selected.map(row => ({ ...JSON.parse(row.payload), status: row.status, reason: row.reason, author: row.display_name, projectWithdrawn: Boolean(row.withdrawn), projectReason: row.project_reason })), cursor: rows.results.length > 50 ? selected.at(-1).id : null });
    }
    const adminFile = /^\/admin\/files\/([a-f0-9-]{36})\/(addon.jar|source.zip|icon.png|screenshot-[0-2].webp)$/.exec(path);
    if (adminFile && method === 'GET') { await release(adminFile[1]); return h.fileResponse(canonicalEnv, adminFile[1], adminFile[2], true); }
    const review = /^\/admin\/submissions\/([a-f0-9-]{36})$/.exec(path);
    if (review && method === 'PATCH') {
      const input = await body(), item = await release(review[1]);
      if (!['approved', 'rejected', 'withdrawn'].includes(input.status)) fail('Décision invalide.');
      if (input.status === 'approved' && (input.reviewed !== true || item.status !== 'pending' || item.projectWithdrawn)) fail('Vérifiez le dossier et les fichiers avant d’approuver une version en attente.');
      if (input.status === 'rejected' && item.status !== 'pending') fail('Seule une version en attente peut être refusée.');
      if (input.status === 'withdrawn' && item.status !== 'approved') fail('Seule une version approuvée peut être retirée.');
      const reason = typeof input.reason === 'string' ? input.reason.trim().slice(0, 1000) : '';
      if (input.status !== 'approved' && reason.length < 5) fail('Indiquez une raison claire pour cette décision.');
      const timestamp = now();
      if (input.status === 'approved') {
        for (const file of ['addon.jar', 'source.zip']) if (!(await store.get(`files/${item.id}/${file}`))) fail('Un fichier du dossier est indisponible. Réessayez avant de valider.', 409);
        item.approved = new Date(timestamp * 1000).toISOString();
      }
      item.status = input.status; item.reason = reason;
      const update = query('UPDATE community_releases SET status=?,reason=?,payload=?,approved_at=COALESCE(approved_at,?) WHERE id=? AND status=?', input.status, reason, JSON.stringify(item), input.status === 'approved' ? timestamp : null, item.id, input.status === 'withdrawn' ? 'approved' : 'pending');
      const results = await db.batch([update, query('INSERT INTO community_reviews(id,release_id,actor_id,action,reason,created) SELECT ?,?,?,?,?,? WHERE changes()=1', crypto.randomUUID(), item.id, admin.id, item.status, reason, timestamp)]);
      if (results[0].meta.changes !== 1) fail('Ce dossier a déjà été traité. Actualisez la liste.', 409);
      return h.json({ id: item.id, status: item.status });
    }
    const projectReview = /^\/admin\/projects\/([a-z][a-z0-9_-]{1,63})$/.exec(path);
    if (projectReview && method === 'PATCH') {
      const input = await body();
      if (typeof input.withdrawn !== 'boolean' || typeof input.reason !== 'string' || input.reason.trim().length < 5) fail('Précisez la décision et sa raison.');
      const result = await query('UPDATE community_projects SET withdrawn=?,reason=? WHERE id=?', input.withdrawn ? 1 : 0, input.reason.trim().slice(0, 1000), projectReview[1]).run();
      if (result.meta.changes !== 1) fail('Projet introuvable.', 404);
      await query('INSERT INTO community_reviews(id,release_id,actor_id,action,reason,created) VALUES(?,?,?,?,?,?)', crypto.randomUUID(), projectReview[1], admin.id, input.withdrawn ? 'project-withdrawn' : 'project-restored', input.reason.trim().slice(0, 1000), now()).run();
      return h.json({ id: projectReview[1], withdrawn: input.withdrawn });
    }
    if (review && method === 'DELETE') {
      const item = await release(review[1]);
      if (item.status === 'approved') fail('Retirez d’abord cette version du catalogue.', 409);
      await db.batch([query('DELETE FROM community_reviews WHERE release_id=?', item.id), query('DELETE FROM community_releases WHERE id=?', item.id)]);
      await store.delete(['source.zip', 'addon.jar', 'icon.png', 'screenshot-0.webp', 'screenshot-1.webp', 'screenshot-2.webp'].map(file => `files/${item.id}/${file}`));
      return h.json({ deleted: item.id });
    }
  }
  return null;
}
