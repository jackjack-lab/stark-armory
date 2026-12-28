// Avvia il gioco vero (Forge installato da CurseForge) con le mod in run-real/mods, senza account: prova il jar pubblicato.
import fs from 'fs'; import path from 'path'; import {spawnSync} from 'child_process';
const I = path.join(process.env.USERPROFILE, 'curseforge/minecraft/Install'), id = process.env.STARK_FORGE || ['forge-47.4.32', 'forge-47.4.28'].find(v => fs.existsSync(`${I}/versions/${v}/${v}.json`)), game = path.resolve('run-real');
const read = v => JSON.parse(fs.readFileSync(`${I}/versions/${v}/${v}.json`, 'utf8'));
const forge = read(id), base = read(forge.inheritsFrom || '1.20.1'), libs = new Map();
const ok = x => !x.rules || x.rules.reduce((a, r) => (!r.features && (!r.os || (r.os.name ?? 'windows') === 'windows' && (!r.os.arch || r.os.arch === 'x86_64'))) ? r.action === 'allow' : a, false);
for (const l of [...forge.libraries, ...base.libraries]) if (ok(l)) {
  const [g, a, , c] = l.name.split(':'), p = l.downloads?.artifact?.path;
  if (p && !libs.has(g + a + (c || ''))) libs.set(g + a + (c || ''), `${I}/libraries/${p}`);
}
const main = fs.existsSync(`${I}/versions/${id}/${id}.jar`) ? id : '1.20.1';
const vars = {library_directory: `${I}/libraries`, classpath_separator: ';', version_name: main, natives_directory: path.resolve('run-real/natives'), launcher_name: 'test', launcher_version: '1',
  classpath: [...libs.values(), `${I}/versions/${main}/${main}.jar`].join(';'), auth_player_name: 'Dev', game_directory: game, assets_root: `${I}/assets`, assets_index_name: base.assetIndex.id,
  auth_uuid: '0'.repeat(32), auth_access_token: '0', clientid: '0', auth_xuid: '0', user_type: 'legacy', version_type: 'release'};
const flat = list => list.flatMap(x => typeof x === 'string' ? [x] : ok(x) ? [x.value].flat() : []).map(s => s.replace(/\$\{(\w+)\}/g, (m, k) => vars[k] ?? m));
const args = [...flat([...base.arguments.jvm, ...forge.arguments.jvm]), '-Xmx3G', '-Dstarkarmory.visual=true', '-Dstarkarmory.dev=true', '-Dstarkarmory.plumeSource=' + new URL('../src/main/resources/assets/starkarmory/plumes', import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'), forge.mainClass, ...flat([...base.arguments.game, ...forge.arguments.game]), ...(process.env.STARK_STAY ? ['--width', '1600', '--height', '900'] : [])];
for (const old of ['saves/visual', 'screenshots']) fs.rmSync(path.join(game, old), {recursive: true, force: true}); // mondo nuovo: ricariche e tute vecchie falsano le prove
const r = spawnSync(`${process.env.JAVA_HOME}/bin/java.exe`, args, {cwd: game, timeout: process.env.STARK_STAY ? undefined : +(process.env.STARK_TIMEOUT || 200000), encoding: 'utf8', maxBuffer: 1 << 28});
fs.writeFileSync('build/run_real.log', r.stdout + r.stderr); console.log('exit', r.status, r.signal);
