// Architecture layers: one standard per slot, and a program that reads it.
//
// Why this module exists. Every slot invented its own architecture, and the owner's verdict on the
// shipped apps was that they are unusable: a gradebook that only adds and deletes, a calculator that
// only calculates. The standard that replaces the invention is now written down in
// `.cursor/skills/android-architecture/SKILL.md` - a single `:app` module, `ui -> domain <- data`,
// UDF with one immutable `UiState` per screen, injected dispatchers, no `GlobalScope` - and a
// standard that only a document asserts is a standard nobody follows
// (`.cursor/rules/verification-discipline.mdc`). Nothing in the core read a single Kotlin import to
// see whether `ui/` depended on `data/`, whether `domain/` held a `Context`, or whether a composable
// opened a database. This module is that reader.
//
// What it measures, and what it refuses to claim. It reads source files, never a compiled graph: it
// can see an import line, a `@Composable` body and a `Dispatchers.IO` literal, and it cannot see a
// violation that hides behind a type alias, an extension function, or a lambda handed across layers.
// A repository call made through an injected interface variable named `load()` is invisible to it.
// It also cannot say an app is well architected - only that these seven shapes are present or
// absent, each at a `file:line` a fix can be made from. The judgement of whether a layer boundary is
// drawn in the right place stays with the builder and the owner's review.
//
// The source tree is read through the Dark Factory's shared primitives rather than re-derived:
// `walkSlotFiles` (which knows `build/` must not be descended into), `decodeSource` (the one place a
// file is decided to be binary) and `blankSpans` (comments and string literals blanked at identical
// length, so a line number survives and an API named in prose is not a use).
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, statSync, writeFileSync } from 'node:fs'
import path from 'node:path'
import { SCRATCH_DIR } from '../lib/scratch.mjs'
import { decodeSource } from './build.mjs'
import {
  expectEqual,
  expectTrue,
  fail,
  guard,
  pass,
  resolveSlotDir,
  ROOT,
  runFixtures,
  skip,
  unverified
} from './lib.mjs'
import { walkSlotFiles } from './manifest.mjs'
import { blankSpans } from './uiux.mjs'

/** The check id `checkArch` registers. */
export const ARCH_CHECK_ID = 'arch.layers'

/**
 * The seven rules, with the severity each carries and the one-line remedy a finding prints.
 *
 * The table is the single source: a finding reads its severity and its remedy from here, so the
 * rule text and the sensor cannot drift apart. `hardcoded-dispatcher` is deliberately the only
 * `note` - a dispatcher named in `ui/` is a smell that needs a human to judge whether injection is
 * possible, while every other rule is a layer boundary that is never a style preference.
 */
export const ARCH_RULES = Object.freeze({
  'domain-imports-android': Object.freeze({
    severity: 'fail',
    remedy: 'Move the Android type behind an interface the domain owns, or into data/ (SKILL §1 Modules and packages).'
  }),
  'ui-imports-data': Object.freeze({
    severity: 'fail',
    remedy: 'Import the domain interface instead; data/ implements what domain/ declares (SKILL §1).'
  }),
  'business-logic-in-composable': Object.freeze({
    severity: 'fail',
    remedy: 'Move the decision into the ViewModel; the screen takes state in and emits events out (SKILL §2, §8).'
  }),
  'global-scope': Object.freeze({
    severity: 'fail',
    remedy: 'Give the work an owner: viewModelScope, lifecycleScope, or an injected application scope (SKILL §3).'
  }),
  'collect-as-state': Object.freeze({
    severity: 'fail',
    remedy: 'Collect with collectAsStateWithLifecycle() from lifecycle-runtime-compose (SKILL §2).'
  }),
  'hardcoded-dispatcher': Object.freeze({
    severity: 'note',
    remedy: 'Inject the dispatcher (a constructor parameter with a default) instead of naming Dispatchers in ui/ (SKILL §3).'
  }),
  'mutable-shared-state': Object.freeze({
    severity: 'fail',
    remedy: 'Keep screen state in its ViewModel; a shared mutable holder is a second copy of the truth (SKILL §8).'
  })
})

const KOTLIN_FILE = /\.kt$/i
const SOURCE_REL = path.join('app', 'src', 'main', 'java')
const IMPORT_LINE = /^[ \t]*import[ \t]+([A-Za-z_][\w.]*)/gm
const COMPOSABLE = /@Composable\b/g
const FUN_DECL = /\bfun\s+([A-Za-z_]\w*)\s*[<(]/
const LOGIC_IDENTIFIER = /\b\w*(?:repository|dao|retrofit|apiclient|database|http)\w*\b/gi
const SCOPE_ESCAPE = /\b(GlobalScope|runBlocking)\b/g
const COLLECT_AS_STATE = /\bcollectAsState\s*\(/g
const HARDCODED_DISPATCHER = /\bDispatchers\s*\.\s*(IO|Default|Main)\b/g
const MUTABLE_VAR =
  /\bvar\s+[A-Za-z_]\w*\s*(?::[^=\n]*)?(?:=|\bby)\s*(?:remember\s*\{[^}\n]*\}\s*)?mutable(?:StateOf|IntStateOf|LongStateOf|FloatStateOf|DoubleStateOf|StateListOf|StateMapOf)\b/g

// Package roots that are never "our data layer". The rule is about a slot's own `data/` package,
// and `androidx.datastore` / `android.database` must not be read as one.
const PLATFORM_ROOTS = new Set(['android', 'androidx', 'kotlin', 'kotlinx', 'java', 'javax', 'org'])

// ---------------------------------------------------------------------------------------------
// Paths and lines
// ---------------------------------------------------------------------------------------------

const lineOf = (text, index) => text.slice(0, index).split(/\r?\n/).length

/**
 * The path a finding prints: relative to the repository when the file is inside it, and relative to
 * the slot otherwise, so a synthetic fixture tree reads as `app/src/main/java/...` rather than as an
 * absolute temporary path.
 *
 * `path.isAbsolute` is part of the test on purpose: on Windows a file on another drive than the
 * repository makes `path.relative` return an absolute path rather than one starting with `..`.
 */
function displayPath(slotDir, file) {
  const fromRoot = path.relative(ROOT, file)
  if (fromRoot && !fromRoot.startsWith('..') && !path.isAbsolute(fromRoot)) return fromRoot.split(path.sep).join('/')
  return path.relative(slotDir, file).split(path.sep).join('/')
}

/**
 * The package segments a file sits in, e.g. `['com', 'gexetr', 'barstock', 'ui', 'home']`.
 *
 * Read from the directory part of the path only: a file named `DataLoader.kt` in `ui/` is a UI file,
 * and the layer is a property of where the file lives, not of what it is called.
 */
function packageSegments(rel) {
  const marker = SOURCE_REL.split(path.sep).join('/')
  // The marker is matched at the start or after a slash: a repo-relative path carries a prefix,
  // while a tree outside the repository starts at `app/` itself.
  const match = new RegExp(`(?:^|/)${marker.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}/`).exec(rel)
  const tail = match ? rel.slice(match.index + match[0].length) : rel
  return tail.split('/').slice(0, -1)
}

const hasPackage = (segments, name) => segments.some((segment) => segment === name)

/** Whether the character at `index` is on a line that begins with `import`. */
function isImportLine(masked, index) {
  const start = masked.lastIndexOf('\n', index - 1) + 1
  const end = masked.indexOf('\n', index)
  return /^[ \t]*import\b/.test(masked.slice(start, end === -1 ? undefined : end))
}

const skipSpace = (text, from) => {
  let i = from
  while (i < text.length && /\s/.test(text[i])) i += 1
  return i
}

// Two compact scanners, local to this module. They are not a restated rule - they are the smallest
// way to find a function body in masked Kotlin, and `uiux.mjs` keeps the same pair privately.
function closingParen(text, open) {
  let depth = 0
  for (let i = open; i < text.length; i += 1) {
    if (text[i] === '(') depth += 1
    else if (text[i] === ')') {
      depth -= 1
      if (depth === 0) return i
    }
  }
  return -1
}

function blockEnd(text, open) {
  let depth = 0
  for (let i = open; i < text.length; i += 1) {
    if (text[i] === '{') depth += 1
    else if (text[i] === '}') {
      depth -= 1
      if (depth === 0) return i
    }
  }
  return -1
}

// ---------------------------------------------------------------------------------------------
// Reading the slot
// ---------------------------------------------------------------------------------------------

/** Resolves a slug, a repo-relative path or an absolute directory to a slot directory. */
function resolveSlotInput(input) {
  const candidate = path.isAbsolute(input) ? input : path.join(ROOT, input)
  if (existsSync(candidate) && statSync(candidate).isDirectory()) return candidate
  return resolveSlotDir(input)
}

/**
 * Every `.kt` under `<slotDir>/app/src/main/java`, masked, with its package segments.
 *
 * `walkSlotFiles` skips `build/` (a stale generated copy of a source file reads exactly like a
 * source file), `decodeSource` skips a NUL-bearing file, and `blankSpans` blanks comments and
 * string literals at identical length so a line number survives and a `TODO("use GlobalScope")`
 * is not a use.
 */
function kotlinSources(dir) {
  const sources = []
  for (const file of walkSlotFiles(path.join(dir, SOURCE_REL))) {
    if (!KOTLIN_FILE.test(file)) continue
    let text = null
    try {
      text = decodeSource(readFileSync(file))
    } catch {
      continue
    }
    if (text === null) continue
    const rel = displayPath(dir, file)
    sources.push({ file, rel, masked: blankSpans(text), segments: packageSegments(rel) })
  }
  return sources.sort((a, b) => a.rel.localeCompare(b.rel))
}

/** One finding, carrying its severity and remedy from the rule table. */
function finding(rel, line, rule, message) {
  const meta = ARCH_RULES[rule]
  return { file: rel, line, rule, severity: meta.severity, message, remedy: meta.remedy }
}

// ---------------------------------------------------------------------------------------------
// The sensors. Each returns an array of findings; none of them decides a verdict.
// ---------------------------------------------------------------------------------------------

/** (a) `domain/` is pure Kotlin: no `android.*` or `androidx.*`, except `androidx.annotation`. */
function domainImportFindings(source) {
  if (!hasPackage(source.segments, 'domain')) return []
  const out = []
  for (const match of source.masked.matchAll(IMPORT_LINE)) {
    const imported = match[1]
    if (!/^androidx?\./.test(imported)) continue
    if (imported.startsWith('androidx.annotation.')) continue
    out.push(
      finding(
        source.rel,
        lineOf(source.masked, match.index),
        'domain-imports-android',
        `domain imports ${imported}; domain is pure Kotlin and holds no Android type`
      )
    )
  }
  return out
}

/** (b) `ui/` depends on `domain`, never on a concrete `data/` implementation. */
function uiDataImportFindings(source) {
  if (!hasPackage(source.segments, 'ui')) return []
  const out = []
  for (const match of source.masked.matchAll(IMPORT_LINE)) {
    const imported = match[1]
    const parts = imported.split('.')
    if (!parts.includes('data')) continue
    if (PLATFORM_ROOTS.has(parts[0])) continue
    if (parts.includes('domain')) continue
    out.push(
      finding(
        source.rel,
        lineOf(source.masked, match.index),
        'ui-imports-data',
        `ui imports the data layer (${imported}); ui depends on domain, and data implements it`
      )
    )
  }
  return out
}

/**
 * (c) A `@Composable` body that opens a database, repository or network call.
 *
 * The body is read from the brace after the parameter list, so a repository merely *declared* in the
 * signature is not a finding - the defect is the call inside the screen. An expression body
 * (`fun X() = ...`) is read to the end of its line, which under-approximates a multi-line one.
 */
function composableLogicFindings(source) {
  const out = []
  const { masked, rel } = source
  for (const annotation of masked.matchAll(COMPOSABLE)) {
    const decl = FUN_DECL.exec(masked.slice(annotation.index))
    if (!decl) continue
    const name = decl[1]
    const declAt = annotation.index + decl.index
    const open = masked.indexOf('(', declAt)
    if (open === -1) continue
    const close = closingParen(masked, open)
    if (close === -1) continue
    let bodyStart = -1
    let bodyEnd = -1
    const after = skipSpace(masked, close + 1)
    if (masked[after] === '{') {
      bodyStart = after
      bodyEnd = blockEnd(masked, after)
    } else if (masked[after] === '=') {
      bodyStart = after
      const lineEnd = masked.indexOf('\n', after)
      bodyEnd = lineEnd === -1 ? masked.length : lineEnd
    }
    if (bodyStart === -1 || bodyEnd === -1) continue
    const body = masked.slice(bodyStart, bodyEnd)
    const seenLines = new Set()
    for (const match of body.matchAll(LOGIC_IDENTIFIER)) {
      const at = bodyStart + match.index
      const line = lineOf(masked, at)
      if (seenLines.has(line)) continue
      seenLines.add(line)
      out.push(
        finding(
          rel,
          line,
          'business-logic-in-composable',
          `@Composable ${name} calls ${match[0]}; the screen should take state and emit events`
        )
      )
    }
  }
  return out
}

/** (d) `GlobalScope` / `runBlocking` in app code - coroutine work with no owner. */
function scopeFindings(source) {
  const out = []
  for (const match of source.masked.matchAll(SCOPE_ESCAPE)) {
    if (isImportLine(source.masked, match.index)) continue
    out.push(
      finding(
        source.rel,
        lineOf(source.masked, match.index),
        'global-scope',
        `${match[1]} gives coroutine work no owner; use viewModelScope, lifecycleScope or an injected scope`
      )
    )
  }
  return out
}

/** (e) `collectAsState()` instead of `collectAsStateWithLifecycle()`. */
function collectFindings(source) {
  const out = []
  for (const match of source.masked.matchAll(COLLECT_AS_STATE)) {
    if (isImportLine(source.masked, match.index)) continue
    out.push(
      finding(
        source.rel,
        lineOf(source.masked, match.index),
        'collect-as-state',
        'collectAsState() is not lifecycle-aware; use collectAsStateWithLifecycle()'
      )
    )
  }
  return out
}

/**
 * (f) A hardcoded dispatcher outside `di/` or `data/` - a **note**, never a failure.
 *
 * The boundary packages are exempt because they are where the dispatcher is chosen; anywhere else a
 * literal `Dispatchers.IO` is a smell that a human has to judge, since injection is not always
 * possible. A note is not a pass: it is printed with every PASS the slot earns.
 */
function dispatcherFindings(source) {
  if (hasPackage(source.segments, 'di') || hasPackage(source.segments, 'data')) return []
  const out = []
  for (const match of source.masked.matchAll(HARDCODED_DISPATCHER)) {
    if (isImportLine(source.masked, match.index)) continue
    out.push(
      finding(
        source.rel,
        lineOf(source.masked, match.index),
        'hardcoded-dispatcher',
        `Dispatchers.${match[1]} is hardcoded here; inject the dispatcher instead`
      )
    )
  }
  return out
}

/**
 * Whether the nearest enclosing block of a line is an `object` declaration.
 *
 * Walk upward to the first less-indented line that opens a block: an `object` (including
 * `companion object`) means the property is object-level and shared, while a `fun`/`class` means it
 * is local to one owner and not the defect this rule names.
 */
function enclosingIsObject(lines, lineIndex, indent) {
  for (let i = lineIndex - 1; i >= 0; i -= 1) {
    const text = lines[i]
    if (!text.trim()) continue
    if (text.match(/^[ \t]*/)[0].length >= indent) continue
    if (!text.includes('{')) continue
    return /\bobject\b/.test(text)
  }
  return false
}

/** (g) A top-level or object-level `var` holding mutable Compose state, shared across screens. */
function sharedStateFindings(source) {
  const out = []
  const lines = source.masked.split(/\r?\n/)
  for (const match of source.masked.matchAll(MUTABLE_VAR)) {
    if (isImportLine(source.masked, match.index)) continue
    const line = lineOf(source.masked, match.index)
    const indent = (lines[line - 1] ?? '').match(/^[ \t]*/)[0].length
    if (indent === 0) {
      out.push(
        finding(source.rel, line, 'mutable-shared-state', 'a top-level var holds mutable Compose state, shared across screens')
      )
      continue
    }
    if (enclosingIsObject(lines, line - 1, indent)) {
      out.push(
        finding(source.rel, line, 'mutable-shared-state', 'a var inside an object holds mutable Compose state, shared across screens')
      )
    }
  }
  return out
}

function dedupeAndSort(findings) {
  const seen = new Set()
  const out = []
  for (const item of findings) {
    const key = `${item.file}:${item.line}:${item.rule}`
    if (seen.has(key)) continue
    seen.add(key)
    out.push(item)
  }
  return out.sort((a, b) => a.file.localeCompare(b.file) || a.line - b.line || a.rule.localeCompare(b.rule))
}

function findingsFor(sources) {
  const findings = []
  for (const source of sources) {
    findings.push(...domainImportFindings(source))
    findings.push(...uiDataImportFindings(source))
    findings.push(...composableLogicFindings(source))
    findings.push(...scopeFindings(source))
    findings.push(...collectFindings(source))
    findings.push(...dispatcherFindings(source))
    findings.push(...sharedStateFindings(source))
  }
  return dedupeAndSort(findings)
}

// ---------------------------------------------------------------------------------------------
// Public API
// ---------------------------------------------------------------------------------------------

/**
 * Architecture findings for one slot, sorted by file, line and rule.
 *
 * Each finding is `{ file, line, rule, severity, message, remedy }`; `file` is repo-relative for a
 * slot inside the repository, and `severity` is `'fail'` for every rule except
 * `hardcoded-dispatcher`, which is `'note'`.
 *
 * Throws when the directory cannot be resolved: a path that does not exist is a mistake, not a
 * clean tree, and `checkArch` is the function that turns that state into a `SKIP`.
 */
export function archFindings(slotDir) {
  if (!slotDir) return []
  return findingsFor(kotlinSources(resolveSlotInput(slotDir)))
}

/**
 * `arch.layers` for one slot.
 *
 * - no slot directory, or one that does not exist: `SKIP` with the reason;
 * - a slot with no Kotlin: `UNVERIFIED`, never a pass - nothing scanned must not read as clean;
 * - otherwise `PASS`/`FAIL` from `archFindings`, with the counts per rule in the detail.
 */
export function checkArch(slotDir) {
  return guard(ARCH_CHECK_ID, () => {
    if (!slotDir) return skip(ARCH_CHECK_ID, 'no slot directory was given, so there is nothing to read')
    let dir
    try {
      dir = resolveSlotInput(slotDir)
    } catch (error) {
      return skip(ARCH_CHECK_ID, error.message)
    }
    if (!existsSync(dir) || !statSync(dir).isDirectory()) return skip(ARCH_CHECK_ID, `no directory at ${dir}`)
    const sources = kotlinSources(dir)
    if (sources.length === 0) {
      return unverified(
        ARCH_CHECK_ID,
        `no Kotlin under ${displayPath(dir, path.join(dir, SOURCE_REL))}; nothing scanned is not a pass`
      )
    }
    const findings = findingsFor(sources)
    const failures = findings.filter((item) => item.severity === 'fail')
    const notes = findings.filter((item) => item.severity === 'note')
    const counts = (list) => {
      const byRule = new Map()
      for (const item of list) byRule.set(item.rule, (byRule.get(item.rule) ?? 0) + 1)
      return [...byRule.entries()].map(([rule, count]) => `${rule} x${count}`).join(', ')
    }
    if (failures.length > 0) {
      return fail(
        ARCH_CHECK_ID,
        `${failures.length} failing finding(s): ${counts(failures)}` +
          `${notes.length > 0 ? `; ${notes.length} note(s): ${counts(notes)}` : ''}` +
          `; first: ${failures[0].file}:${failures[0].line} ${failures[0].rule}`
      )
    }
    return pass(ARCH_CHECK_ID, `0 failing findings${notes.length > 0 ? `; ${notes.length} note(s): ${counts(notes)}` : ''}`)
  })
}

// ---------------------------------------------------------------------------------------------
// Fixtures: synthetic Kotlin trees whose verdict is known, written under .kiln/scratch
// ---------------------------------------------------------------------------------------------

const DEMO = 'app/src/main/java/com/gexetr/demo'

const CLEAN_TREE = Object.freeze({
  [`${DEMO}/domain/Item.kt`]: [
    'package com.gexetr.demo.domain',
    '',
    'import androidx.annotation.Keep',
    '',
    '@Keep',
    'data class Item(val id: String)',
    '',
    'interface ItemRepository {',
    '    fun items(): List<Item>',
    '}'
  ].join('\n'),
  [`${DEMO}/data/ItemRepositoryImpl.kt`]: [
    'package com.gexetr.demo.data',
    '',
    'import com.gexetr.demo.domain.Item',
    'import com.gexetr.demo.domain.ItemRepository',
    'import kotlinx.coroutines.Dispatchers',
    'import kotlinx.coroutines.withContext',
    '',
    'class ItemRepositoryImpl : ItemRepository {',
    '    override suspend fun items(): List<Item> = withContext(Dispatchers.IO) { emptyList() }',
    '}'
  ].join('\n'),
  [`${DEMO}/ui/home/HomeViewModel.kt`]: [
    'package com.gexetr.demo.ui.home',
    '',
    'import com.gexetr.demo.domain.Item',
    'import com.gexetr.demo.domain.ItemRepository',
    'import kotlinx.coroutines.flow.MutableStateFlow',
    'import kotlinx.coroutines.flow.StateFlow',
    '',
    'class HomeViewModel(private val items: ItemRepository) {',
    '    private val mutable = MutableStateFlow<List<Item>>(emptyList())',
    '    val state: StateFlow<List<Item>> = mutable',
    '}'
  ].join('\n'),
  [`${DEMO}/ui/home/HomeScreen.kt`]: [
    'package com.gexetr.demo.ui.home',
    '',
    'import androidx.compose.material3.Text',
    'import androidx.compose.runtime.Composable',
    'import androidx.compose.runtime.getValue',
    'import androidx.lifecycle.compose.collectAsStateWithLifecycle',
    'import com.gexetr.demo.domain.Item',
    'import kotlinx.coroutines.flow.StateFlow',
    '',
    '@Composable',
    'fun HomeScreen(state: StateFlow<List<Item>>) {',
    '    val items by state.collectAsStateWithLifecycle()',
    '    Text(items.size.toString())',
    '}'
  ].join('\n'),
  [`${DEMO}/di/AppContainer.kt`]: [
    'package com.gexetr.demo.di',
    '',
    'import kotlinx.coroutines.CoroutineScope',
    'import kotlinx.coroutines.Dispatchers',
    'import kotlinx.coroutines.SupervisorJob',
    '',
    'class AppContainer {',
    '    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)',
    '}'
  ].join('\n')
})

/** Writes a synthetic slot tree under `.kiln/scratch` and removes it afterwards. */
function withTree(files, body) {
  const dir = mkdtempSync(path.join(SCRATCH_DIR, 'kiln-arch-'))
  try {
    for (const [rel, contents] of Object.entries(files)) {
      const file = path.join(dir, ...rel.split('/'))
      mkdirSync(path.dirname(file), { recursive: true })
      writeFileSync(file, contents, 'utf8')
    }
    return body(dir)
  } finally {
    rmSync(dir, { recursive: true, force: true })
  }
}

const rulesOf = (findings) => findings.map((item) => item.rule)

function expectRule(findings, rule, label) {
  expectTrue(
    findings.some((item) => item.rule === rule),
    `${label}: expected ${rule} in ${JSON.stringify(rulesOf(findings))}`
  )
}

/**
 * `arch.fixtures`: the sensor driven over synthetic trees whose verdict is known.
 *
 * Every leg asserts the direction that would make the sensor wrong: the clean tree must produce
 * nothing (a sensor that fires on everything is as useless as one that fires on nothing), each
 * failing rule must fire on its own tree, the dispatcher leg must stay a note that does not turn
 * the verdict red, a `remember { mutableStateOf }` inside a composable must not be read as shared
 * state, and a slot with no Kotlin must be `UNVERIFIED` rather than a pass.
 */
export function archFixtures() {
  return runFixtures('arch.fixtures', [
    [
      'a clean UDF tree passes',
      () =>
        withTree(CLEAN_TREE, (dir) => {
          expectEqual(archFindings(dir), [], 'clean tree findings')
          expectEqual(checkArch(dir).verdict, 'PASS', 'clean tree verdict')
        })
    ],
    [
      'domain importing android fails',
      () =>
        withTree(
          {
            [`${DEMO}/domain/Bad.kt`]: [
              'package com.gexetr.demo.domain',
              '',
              'import android.content.Context',
              '',
              'class Bad(val context: Context)'
            ].join('\n')
          },
          (dir) => {
            const findings = archFindings(dir)
            expectRule(findings, 'domain-imports-android', 'domain import')
            expectEqual(findings.find((item) => item.rule === 'domain-imports-android').line, 3, 'domain import line')
            expectEqual(checkArch(dir).verdict, 'FAIL', 'domain import verdict')
          }
        )
    ],
    [
      'ui importing data fails',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Bad.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import com.gexetr.demo.data.ItemRepositoryImpl',
              '',
              'class Bad(val repo: ItemRepositoryImpl)'
            ].join('\n')
          },
          (dir) => {
            expectRule(archFindings(dir), 'ui-imports-data', 'ui data import')
            expectEqual(checkArch(dir).verdict, 'FAIL', 'ui data import verdict')
          }
        )
    ],
    [
      'a repository call in a composable fails',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Bad.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import androidx.compose.runtime.Composable',
              '',
              '@Composable',
              'fun Bad(database: AppDatabase) {',
              '    val rows = database.itemDao().all()',
              '}'
            ].join('\n')
          },
          (dir) => {
            const findings = archFindings(dir)
            expectRule(findings, 'business-logic-in-composable', 'composable logic')
            expectEqual(
              findings.find((item) => item.rule === 'business-logic-in-composable').line,
              7,
              'composable logic line'
            )
          }
        )
    ],
    [
      'GlobalScope fails',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Leak.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import kotlinx.coroutines.GlobalScope',
              'import kotlinx.coroutines.launch',
              '',
              'fun leak() {',
              '    GlobalScope.launch { }',
              '}'
            ].join('\n')
          },
          (dir) => {
            const findings = archFindings(dir)
            expectRule(findings, 'global-scope', 'global scope')
            expectEqual(findings.filter((item) => item.rule === 'global-scope').length, 1, 'one GlobalScope finding')
            expectEqual(findings.find((item) => item.rule === 'global-scope').line, 7, 'GlobalScope line')
          }
        )
    ],
    [
      'collectAsState fails',
      () =>
        withTree(
          {
            [`${DEMO}/ui/State.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import androidx.compose.runtime.collectAsState',
              '',
              'fun state(flow: StateFlow<Int>) = flow.collectAsState()'
            ].join('\n')
          },
          (dir) => expectRule(archFindings(dir), 'collect-as-state', 'collectAsState')
        )
    ],
    [
      'a hardcoded dispatcher is a note, not a fail',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Work.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import kotlinx.coroutines.Dispatchers',
              'import kotlinx.coroutines.withContext',
              '',
              'suspend fun work() = withContext(Dispatchers.IO) { 1 }'
            ].join('\n')
          },
          (dir) => {
            const findings = archFindings(dir)
            expectRule(findings, 'hardcoded-dispatcher', 'dispatcher note')
            expectTrue(
              findings.every((item) => item.rule !== 'hardcoded-dispatcher' || item.severity === 'note'),
              'dispatcher severity is note'
            )
            expectEqual(checkArch(dir).verdict, 'PASS', 'dispatcher does not fail the slot')
          }
        )
    ],
    [
      'a top-level mutable state var fails',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Shared.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import androidx.compose.runtime.mutableStateOf',
              '',
              'var selectedId by mutableStateOf<String?>(null)'
            ].join('\n')
          },
          (dir) => expectRule(archFindings(dir), 'mutable-shared-state', 'shared state')
        )
    ],
    [
      'remembered local state is not shared state',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Dialog.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import androidx.compose.runtime.Composable',
              'import androidx.compose.runtime.getValue',
              'import androidx.compose.runtime.mutableStateOf',
              'import androidx.compose.runtime.remember',
              'import androidx.compose.runtime.setValue',
              '',
              '@Composable',
              'fun Dialog() {',
              '    var open by remember { mutableStateOf(false) }',
              '    open = !open',
              '}'
            ].join('\n')
          },
          (dir) => expectEqual(archFindings(dir), [], 'local remember state is not shared')
        )
    ],
    [
      'an object-level mutable state var fails',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Holder.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import androidx.compose.runtime.mutableStateOf',
              '',
              'object Holder {',
              '    var selected by mutableStateOf<String?>(null)',
              '}'
            ].join('\n')
          },
          (dir) => expectRule(archFindings(dir), 'mutable-shared-state', 'object-level shared state')
        )
    ],
    [
      'no slot directory is a SKIP',
      () => expectEqual(checkArch().verdict, 'SKIP', 'no slot directory')
    ],
    [
      'a nested local var is not shared state',
      () =>
        withTree(
          {
            [`${DEMO}/ui/Counter.kt`]: [
              'package com.gexetr.demo.ui',
              '',
              'import androidx.compose.runtime.mutableStateOf',
              '',
              'class Counter {',
              '    fun step() {',
              '        var count by mutableStateOf(0)',
              '        count += 1',
              '    }',
              '}'
            ].join('\n')
          },
          (dir) => expectEqual(archFindings(dir), [], 'a function-local var is not shared')
        )
    ],
    [
      'a slot with no Kotlin is UNVERIFIED',
      () =>
        withTree({}, (dir) => {
          expectEqual(checkArch(dir).verdict, 'UNVERIFIED', 'no Kotlin verdict')
        })
    ]
  ])
}
