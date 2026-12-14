// Installe les dépendances du front après le `npm ci` de la racine.
// Le binaire Cypress (lourd) n'est pas nécessaire pour lancer l'application.
import { spawnSync } from 'node:child_process';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const result = spawnSync('npm ci', {
  cwd: join(root, 'frontend'),
  env: { ...process.env, CYPRESS_INSTALL_BINARY: process.env.CYPRESS_INSTALL_BINARY ?? '0' },
  shell: true,
  stdio: 'inherit',
});
process.exit(result.status ?? 1);
