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

if (spawnSync('mvn -v', { shell: true, stdio: 'ignore' }).status !== 0) {
  console.error('CRAuto : Maven est introuvable. Installe un JDK 21 et Maven, ajoute-les au PATH, puis relance RepoLaunch.');
  process.exit(1);
}

console.log(`CRAuto : dépôts Git lus sous ${reposRoot}`);
const api = spawn('mvn -B spring-boot:run', {
  cwd: join(root, 'backend'),
  env: { ...process.env, REPOS_ROOT: reposRoot },
  shell: true,
  stdio: 'inherit',
});
api.on('exit', (code) => process.exit(code ?? 1));
