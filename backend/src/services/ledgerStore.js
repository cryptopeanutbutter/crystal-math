import { promises as fs } from 'node:fs';
import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const storeUrl = new URL('../../data/ledgers.json', import.meta.url);
const storePath = fileURLToPath(storeUrl);

async function ensureFile() {
  await fs.mkdir(dirname(storePath), { recursive: true });
  try {
    await fs.access(storePath);
  } catch {
    await fs.writeFile(storePath, JSON.stringify({}, null, 2), 'utf8');
  }
}

async function readLedgerMap() {
  await ensureFile();
  const raw = await fs.readFile(storePath, 'utf8');
  try {
    const data = JSON.parse(raw);
    if (data && typeof data === 'object') {
      return data;
    }
  } catch {
    // ignore and recreate file below
  }

  await fs.writeFile(storePath, JSON.stringify({}, null, 2), 'utf8');
  return {};
}

async function writeLedgerMap(data) {
  await ensureFile();
  await fs.writeFile(storePath, JSON.stringify(data, null, 2), 'utf8');
}

export default class LedgerStore {
  async upsert(entry) {
    const map = await readLedgerMap();
    map[entry.ledgerId] = entry;
    await writeLedgerMap(map);
  }

  async get(ledgerId) {
    const map = await readLedgerMap();
    return map[ledgerId];
  }

  async all() {
    const map = await readLedgerMap();
    return Object.values(map);
  }
}

export { storePath };
