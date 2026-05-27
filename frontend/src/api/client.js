// Thin fetch wrappers. Vite proxies /api/* to Spring Boot in dev.

export async function getTally() {
  const r = await fetch('/api/tally', { cache: 'no-store' });
  if (!r.ok) throw new Error(`tally HTTP ${r.status}`);
  return r.json();
}

export async function postControl(payload) {
  const r = await fetch('/api/control', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  if (!r.ok) throw new Error(`control HTTP ${r.status}`);
  return r.json();
}
