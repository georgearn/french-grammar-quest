#!/usr/bin/env node
// Converts the lesson data of the French-grammar web guide (index.html, the JSON in
// <script id="fg-data">) into the compact block format the app renders natively.
//
//   node tools/import-lessons.mjs <path-to-index.html> [source-commit-sha]
//
// Writes core/data/src/main/assets/lessons.json. Re-run it whenever the guide changes.
//
// Inline text keeps bold and italic as private-use markers (see RichText in core:model):
//   U+E000/U+E001 = bold start/end, U+E002/U+E003 = italic start/end.
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const [htmlPath, sha = ''] = process.argv.slice(2);
if (!htmlPath) {
  console.error('usage: node tools/import-lessons.mjs <index.html> [commit-sha]');
  process.exit(1);
}
const html = readFileSync(htmlPath, 'utf8');
const data = JSON.parse(html.match(/<script id="fg-data" type="application\/json">([\s\S]*?)<\/script>/)[1]);

const VOID = new Set(['br', 'img', 'hr', 'input']);

function decode(s) {
  return s
    .replace(/&nbsp;/g, ' ').replace(/&lt;/g, '<').replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"').replace(/&#39;/g, "'").replace(/&amp;/g, '&');
}

function parse(source) {
  const root = { tag: '#root', attrs: {}, children: [] };
  const stack = [root];
  const re = /<!--[\s\S]*?-->|<\/([a-zA-Z0-9]+)\s*>|<([a-zA-Z0-9]+)((?:\s+[^<>]*?)?)\s*(\/?)>|([^<]+)/g;
  let m;
  while ((m = re.exec(source))) {
    const top = stack[stack.length - 1];
    if (m[5] !== undefined) top.children.push({ text: decode(m[5]) });
    else if (m[1]) {
      const tag = m[1].toLowerCase();
      for (let i = stack.length - 1; i > 0; i--) {
        if (stack[i].tag === tag) { stack.length = i; break; }
      }
    } else if (m[2]) {
      const tag = m[2].toLowerCase();
      const attrs = {};
      for (const a of (m[3] || '').matchAll(/([a-zA-Z-:]+)(?:="([^"]*)")?/g)) attrs[a[1]] = a[2] ?? '';
      const node = { tag, attrs, children: [] };
      top.children.push(node);
      if (!VOID.has(tag) && !m[4]) stack.push(node);
    }
  }
  return root;
}

const hasClass = (n, c) => n.attrs?.class?.split(/\s+/).includes(c);
const hidden = (n) => /display\s*:\s*none/.test(n.attrs?.style ?? '');

function inline(node) {
  let out = '';
  for (const c of node.children ?? []) {
    if (c.text !== undefined) out += c.text;
    else if (c.tag === 'strong' || c.tag === 'b') out += '' + inline(c) + '';
    else if (c.tag === 'em' || c.tag === 'i') out += '' + inline(c) + '';
    else if (c.tag === 'br') out += '\n';
    else out += inline(c);
  }
  return out;
}
const clean = (s) => s.replace(/[ \t\r\n]+/g, (w) => (w.includes('\n') ? ' ' : ' ')).replace(/ ?\n ?/g, '\n').trim();
const find = (node, pred, acc = []) => {
  for (const c of node.children ?? []) {
    if (c.tag && pred(c)) acc.push(c);
    if (c.tag) find(c, pred, acc);
  }
  return acc;
};

function frEn(node) {
  const fr = node.children.find((c) => hasClass(c, 'fr'));
  const en = node.children.find((c) => hasClass(c, 'en'));
  if (!fr && !en) return { fr: clean(inline(node)), en: null };
  return { fr: fr ? clean(inline(fr)) : null, en: en ? clean(inline(en)) : null };
}

function table(node) {
  if (find(node, (n) => n.tag === 'tbody' && n.attrs.id === 'conjTableBody').length) return null; // filled by JS on the site
  const rows = find(node, (n) => n.tag === 'tr').map((tr) =>
    tr.children
      .filter((c) => c.tag === 'th' || c.tag === 'td')
      .map((c) => {
        const cell = { x: clean(inline(c)) };
        if (c.tag === 'th') cell.h = 1;
        if (hasClass(c, 'fr')) cell.fr = 1;
        const span = parseInt(c.attrs.colspan ?? '1', 10);
        if (span > 1) cell.span = span;
        return cell;
      }),
  );
  return rows.length ? { t: 'table', rows } : null;
}

function blocks(node, out = []) {
  for (const c of node.children) {
    if (c.text !== undefined) {
      const x = clean(c.text);
      if (x) out.push({ t: 'text', x });
      continue;
    }
    if (hidden(c) || hasClass(c, 'tense-tabs')) continue;
    if (hasClass(c, 'rule')) out.push({ t: 'rule', ...frEn(c) });
    else if (hasClass(c, 'note')) out.push({ t: 'note', ...frEn(c) });
    else if (c.tag === 'details') {
      const items = find(c, (n) => hasClass(n, 'ex')).map(frEn);
      const title = clean(inline(c.children.find((n) => n.tag === 'summary') ?? { children: [] }));
      if (items.length) out.push({ t: 'examples', title, items });
    } else if (c.tag === 'table') {
      const t = table(c);
      if (t) out.push(t);
    } else if (hasClass(c, 'xref-box')) {
      const label = clean(inline(c.children.find((n) => hasClass(n, 'xref-label')) ?? { children: [] }));
      const items = find(c, (n) => n.tag === 'a' && n.attrs['data-target']).map((a) => ({
        to: a.attrs['data-target'],
        x: clean(inline(a)),
      }));
      if (items.length) out.push({ t: 'xref', label, items });
    } else if (c.tag === 'h4') out.push({ t: 'heading', x: clean(inline(c)) });
    else if (hasClass(c, 'ex')) {
      const last = out[out.length - 1];
      if (last?.t === 'examples') last.items.push(frEn(c));
      else out.push({ t: 'examples', title: '', items: [frEn(c)] });
    } else if (c.tag === 'div' || c.tag === 'section') blocks(c, out);
    else if (c.tag === 'button') continue;
    else {
      const x = clean(inline({ children: [c] }));
      if (x) out.push({ t: 'text', x });
    }
  }
  return out;
}

const categories = data.map((c) => ({
  id: c.id, label: c.label ?? '', frLabel: c.frLabel ?? '', desc: c.desc ?? '', levelRange: c.levelRange ?? '',
}));
const lessons = data.flatMap((c) =>
  c.lessons.map((l) => ({
    id: l.id, cat: c.id, level: l.level, fr: l.frTitle, en: l.enSub ?? '', desc: l.desc ?? '',
    blocks: blocks(parse(l.body)),
  })),
);

const out = resolve(dirname(fileURLToPath(import.meta.url)), '../core/data/src/main/assets/lessons.json');
writeFileSync(out, JSON.stringify({ v: 1, source: sha, categories, lessons }));
const counts = {};
lessons.forEach((l) => l.blocks.forEach((b) => (counts[b.t] = (counts[b.t] ?? 0) + 1)));
console.log(`${lessons.length} lessons in ${categories.length} categories ->`, out);
console.log('blocks:', JSON.stringify(counts));
