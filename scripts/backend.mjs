// Démarre l'API Spring Boot, avec les réglages du fichier .env de la racine s'il existe.
import { spawn, spawnSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const envFile = join(root, '.env');
if (existsSync(envFile)) process.loadEnvFile(envFile);

// Sans réglage : le dossier qui contient CRAuto, donc les dépôts clonés à côté.
const reposRoot = process.env.REPOS_ROOT?.trim() || dirname(root);

// Maven est fourni par le wrapper du projet : seul un JDK 21 (ou plus) doit être installé.
const javaHome = process.env.JAVA_HOME?.trim();
const java = javaHome ? `"${join(javaHome, 'bin', 'java')}"` : 'java';
const probe = spawnSync(`${java} -version`, { shell: true, encoding: 'utf8' });
const major = Number(/version "(\d+)/.exec(probe.stderr ?? '')?.[1] ?? 0);
if (major < 21) {
  console.error(
    `CRAuto : il faut un JDK 21 ou plus (${major ? `version ${major} trouvée` : 'aucun Java trouvé'}${javaHome ? `, JAVA_HOME=${javaHome}` : ''}).\n` +
      'Installe-le avec : winget install --id EclipseAdoptium.Temurin.21.JDK -e\n' +
      'Puis ferme complètement RepoLaunch, rouvre-le et relance.',
  );
  process.exit(1);
}

const mvnw = join(root, 'backend', process.platform === 'win32' ? 'mvnw.cmd' : 'mvnw');

console.log(`CRAuto : dépôts Git lus sous ${reposRoot}`);
const api = spawn(`"${mvnw}" -B spring-boot:run`, {
  cwd: join(root, 'backend'),
  env: { ...process.env, REPOS_ROOT: reposRoot },
  shell: true,
  stdio: 'inherit',
});
api.on('exit', (code) => process.exit(code ?? 1));
