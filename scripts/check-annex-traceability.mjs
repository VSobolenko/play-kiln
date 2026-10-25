// Annex traceability check — every requirement citation in an OpenSpec change's coverage matrix
// must name a `### Requirement:` that actually exists in the spec it credits.
//
// Why this exists: annex C of `app-barstock` claimed 0 unresolved citations while four of them
// credited requirement titles that the specs had folded away. The check that produced that "0" was
// lenient in two ways — it read only the first ';'-separated title after a spec token, and it
// skipped rows whose separator was a table pipe. Both hid real drift, so the format was fixed to be
// unambiguous (` · ` separates citations; a trailing "(…)" is an annotation) and this check enforces
// it.
//
// Usage:
//   node scripts/check-annex-traceability.mjs                 # defaults to app-barstock
//   node scripts/check-annex-traceability.mjs --change <name>
//   node scripts/check-annex-traceability.mjs --list-skipped   # print every row it did not judge
//
// Exit: 0 every citation resolves; 1 drift found; 2 the change or its matrix is missing.
//
// Honest limit: this proves a citation names a requirement that exists. It cannot prove the
// requirement actually covers the brief sentence citing it — a wrong-but-existent title passes.
// That reading stays human, which is why the matrix prints each row's brief text beside its owner.
import { readFileSync, existsSync, readdirSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const args = process.argv.slice(2);
const changeIdx = args.indexOf('--change');
const CHANGE = changeIdx !== -1 ? args[changeIdx + 1] : 'app-barstock';
const LIST_SKIPPED = args.includes('--list-skipped');

const changeDir = join(ROOT, 'openspec', 'changes', CHANGE);
const matrixPath = join(changeDir, 'annex', 'C-coverage-matrix.md');
const specsDir = join(changeDir, 'specs');

if (!existsSync(matrixPath) || !existsSync(specsDir)) {
  console.error(`no coverage matrix or specs for change '${CHANGE}' (looked under openspec/changes/${CHANGE})`);
  process.exit(2);
}

const SPECS = readdirSync(specsDir, { withFileTypes: true })
  .filter((d) => d.isDirectory())
  .map((d) => d.name)
  .sort();
const SPECSET = new Set(SPECS);

/** spec -> Set of exact requirement titles */
const titles = new Map();
for (const spec of SPECS) {
  const file = join(specsDir, spec, 'spec.md');
  if (!existsSync(file)) {
    console.error(`spec directory without spec.md: ${spec}`);
    process.exit(2);
  }
  const set = new Set();
  for (const line of readFileSync(file, 'utf8').split(/\r?\n/)) {
    if (!line.startsWith('### Requirement: ')) continue;
    const t = line
      .slice('### Requirement: '.length)
      .trim()
      .replace(/\s*\([^()]*\)\s*$/, '')   // the trailing "(FR-…, brief §…)" citation group
      .trim();
    if (set.has(t)) {
      console.error(`duplicate requirement title in ${spec}: ${t}`);
      process.exit(1);
    }
    set.add(t);
  }
  titles.set(spec, set);
}

const CROSS_REF = /^(`?(annex|design\.md|tasks\.md|brief)`?|§)/i;
const lines = readFileSync(matrixPath, 'utf8').split(/\r?\n/);

const problems = [];
const skipped = [];
let checked = 0;

const stripAnnotation = (s) => s.replace(/\s*\([^()]*\)\s*$/, '').trim().replace(/[.;,]+$/, '').trim();

const judge = (spec, rawTitle, lineNo) => {
  const title = stripAnnotation(rawTitle.replace(/\|+\s*$/, '').trim());
  if (!title || CROSS_REF.test(title)) return;
  if (!/[a-z]/i.test(title) || title.length < 8) return;
  checked++;
  if (!titles.get(spec).has(title)) problems.push({ line: lineNo, spec, title });
};

for (let i = 0; i < lines.length; i++) {
  const line = lines[i];
  if (!line.startsWith('|')) continue;

  const cells = line.split('|');
  let idx = cells.length - 1;
  while (idx > 0 && cells[idx].trim() === '') idx--;
  if (idx <= 0) continue;

  const cell = cells[idx].trim();
  if (!cell.includes('`')) continue;

  const head = cell.match(/^`([a-z-]+)`\s*—\s*(.*)$/);

  if (head && SPECSET.has(head[1])) {
    // citation-first cell: `spec` — Title · Title · `other` — Title · annex A §…
    let current = head[1];
    const pieces = cell.split(' · ');
    for (let p = 0; p < pieces.length; p++) {
      let piece = pieces[p].trim();
      if (p === 0) {
        piece = piece.replace(/^`[a-z-]+`\s*—\s*/, '');
      } else {
        const named = piece.match(/^`([a-z-]+)`\s*—\s*(.*)$/);
        if (named && SPECSET.has(named[1])) {
          current = named[1];
          piece = named[2];
        }
      }
      judge(current, piece, i + 1);
    }
  } else {
    // prose cell: validate any `spec` — Title it embeds, and count the rest as skipped
    const re = /`([a-z-]+)`\s*—\s*([^;·|]+)/g;
    let m;
    let found = false;
    while ((m = re.exec(cell)) !== null) {
      if (!SPECSET.has(m[1])) continue;
      found = true;
      judge(m[1], m[2], i + 1);
    }
    if (!found && SPECS.some((s) => cell.includes('`' + s + '`'))) {
      skipped.push({ line: i + 1, cell });
    }
  }
}

console.log(`change:   ${CHANGE}`);
console.log(`specs:    ${SPECS.length} (${SPECS.join(', ')})`);
console.log(`citations checked: ${checked}`);
console.log(`unresolved: ${problems.length}`);

for (const p of problems) {
  console.log(`  L${p.line}  ${p.spec}  ::  ${p.title}`);
  const best = [...titles.get(p.spec)]
    .map((t) => ({ t, score: overlap(t, p.title) }))
    .sort((a, b) => b.score - a.score)[0];
  if (best && best.score > 0.3) console.log(`        closest: ${best.t}`);
}

if (skipped.length) {
  console.log(`prose rows that name a spec but cite no title: ${skipped.length}` +
    (LIST_SKIPPED ? '' : ' (rerun with --list-skipped to read them)'));
  if (LIST_SKIPPED) for (const s of skipped) console.log(`  L${s.line}  ${s.cell}`);
}

process.exit(problems.length === 0 ? 0 : 1);

function overlap(a, b) {
  const wa = new Set(a.toLowerCase().split(/[^a-z0-9]+/).filter(Boolean));
  const wb = new Set(b.toLowerCase().split(/[^a-z0-9]+/).filter(Boolean));
  let hit = 0;
  for (const w of wa) if (wb.has(w)) hit++;
  return hit / Math.max(wa.size, wb.size);
}
