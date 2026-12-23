#!/usr/bin/env node
/**
 * run-autonomy — the orchestrator of the autonomous contour: setup -> writer -> checker -> gate,
 * round after round, remembering every defect so the next app cannot repeat it.
 *
 * What this is, and what it is not
 * -------------------------------
 * It is the *loop* the Dark Factory described in prose and never executed (`FACTORY.md`, `harness/
 * autonomy/README.md`): it dispatches the three role cards to worker channels, re-runs the gate
 * itself instead of trusting a worker's report, records a lesson in memory, and goes on.
 *
 * It is NOT the model. The "agents" are Codex/Copilot workers launched through the existing
 * `scripts/codex-run.mjs` / `scripts/copilot-run.mjs`; when neither is usable the round stops with
 * the channel's own signal and nothing is faked. There is no self-writing agent here that could
 * run without them, and inventing one would be the exact defect `.cursor/rules/verification-
 * discipline.mdc` names.
 *
 * Usage
 * -----
 *   node scripts/run-autonomy.mjs --slot <slug> --dry-run        # print the briefs, spawn nothing
 *   node scripts/run-autonomy.mjs --slot <slug> --rounds 3       # three rounds on one slot
 *   node scripts/run-autonomy.mjs --slot <slug> --forever        # never stop
 *   node scripts/run-autonomy.mjs --all --forever                # cycle every slot in the registry
 *   node scripts/run-autonomy.mjs --resume <run-id>              # continue an interrupted run
 *
 * Every file it writes is under `.kiln/autonomy/` (gitignored, disposable) except the two committed
 * memory ledgers under `harness/autonomy/memory/`, which are the point of the loop.
 *
 * Exit codes
 * ----------
 *   0  the requested rounds finished (a gate may still have failed; read the round record)
 *   1  the contour stopped on an escalation (funds or ban) or a blocked worker channel
 *   2  it could not start (no slot, no prompt file, nothing to run)
 */

import { spawnSync } from 'node:child_process'
import { appendFileSync, existsSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

import {
  decideOutcome,
  recentLessons,
  renderLesson,
  validateLessons,
  validateRoleReport
} from '../harness/autonomy/lib/autonomy.mjs'
import { classifyWorkerFromDisk, readJsonSafe } from './lib/codex-ledger.mjs'

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const MEMORY_DIR = path.join(ROOT, 'harness', 'autonomy', 'memory')
const LESSONS_FILE = path.join(MEMORY_DIR, 'lessons.jsonl')
const DECISIONS_FILE = path.join(MEMORY_DIR, 'decisions.jsonl')
const REGISTRY = path.join(ROOT, 'registry', 'apps.json')
const ROLE_CARD = (role) => path.join(ROOT, 'harness', 'autonomy', 'roles', `${role}.md`)

const USAGE = `node scripts/run-autonomy.mjs --slot <slug> [--rounds <n> | --forever] [options]

  --slot <slug>      one slot under apps/
  --all              every live slot in registry/apps.json, one after another
  --rounds <n>       how many rounds (default 1)
  --forever          never stop (implies --all when --slot is absent)
  --dry-run          print each role's brief and exit; spawns nothing
  --channel <name>   auto | codex | copilot (default auto)
  --memory <n>       how many recent lessons go into every brief (default 8)
  --fix-rounds <n>   how many checker fix attempts after a failed gate (default 3)
  --skip-build       run the source gate without compiling
  --run-id <id>      resume an interrupted run under .kiln/autonomy/<id>/
  --resume <id>      the same thing, named after the file it resumes
  --help             this text`

const argv = process.argv.slice(2)
const arg = (name, fallback = null) => {
  const i = argv.indexOf(name)
  return i < 0 ? fallback : (argv[i + 1] ?? fallback)
}
const has = (name) => argv.includes(name)

function fail(message, code = 2) {
  console.error(`run-autonomy: ${message}`)
  process.exit(code)
}

function shell(command, args, options = {}) {
  const result = spawnSync(command, args, { cwd: ROOT, encoding: 'utf8', stdio: 'pipe', ...options })
  return { status: result.status ?? 1, stdout: result.stdout ?? '', stderr: result.stderr ?? '' }
}

/** A slot is runnable when its directory exists and carries a capabilities file. */
function slotDir(slug) {
  const direct = path.join(ROOT, 'apps', slug)
  if (existsSync(direct)) return direct
  // The registry's `id` is the slug while the directory is `apps/<date>-<id>`; both are accepted.
  const appsRoot = path.join(ROOT, 'apps')
  if (!existsSync(appsRoot)) return null
  const match = readdirSync(appsRoot, { withFileTypes: true })
    .filter((entry) => entry.isDirectory() && entry.name.endsWith(`-${slug}`))
    .map((entry) => path.join(appsRoot, entry.name))
  return match.length === 1 ? match[0] : null
}

/** Every live slot, from the registry (never a scan of `apps/`, which holds experiments). */
function registrySlots() {
  const read = readJsonSafe(REGISTRY)
  if (!read.ok) fail(`cannot read ${path.relative(ROOT, REGISTRY)}: ${read.error}`)
  const apps = Array.isArray(read.value) ? read.value : read.value?.apps ?? []
  return apps
    .filter((app) => app && app.id && !app.killedAt)
    .filter((app) => slotDir(app.id) || (app.dir && existsSync(path.join(ROOT, app.dir))))
    .map((app) => app.id)
}

function runIdFor(slot) {
  return `${new Date().toISOString().replace(/[:.]/g, '-')}-${slot}`
}

function stateDir(runId) {
  return path.join(ROOT, '.kiln', 'autonomy', runId)
}

function readJsonl(file) {
  if (!existsSync(file)) return []
  return readFileSync(file, 'utf8')
    .split(/\r?\n/)
    .filter((line) => line.trim())
    .map((line) => {
      try {
        return JSON.parse(line)
      } catch {
        return null
      }
    })
    .filter(Boolean)
}

/** The brief one role receives. Self-contained by construction: a worker never sees this chat. */
function briefFor({ role, slot, round, runId, lessons }) {
  const card = ROLE_CARD(role)
  const cardText = existsSync(card)
    ? readFileSync(card, 'utf8')
    : `(the ${role} card is missing at ${path.relative(ROOT, card)})`
  const memory = lessons.map(renderLesson).filter(Boolean)
  const reportName = role === 'checker' ? 'checker.json' : `${role}.json`
  const dir = path.join(ROOT, 'apps', slot)
  return `# Autonomous contour brief: ${role}, round ${round}, slot ${slot}

You are the **${role}** role of the PlayKiln autonomous contour. No human is in this chain and
none will answer you: decide everything yourself by default, act, and record each decision.

Read, in order:
1. \`${path.join(ROOT, 'FACTORY.md')}\` - the goal and the autonomy policy.
2. Your role card, reproduced at the end of this brief.
3. The slot's contracts under \`${dir}\`: capabilities.json, economics.json, differentiators.json,
   naming.json, and (for the writer) store/studio.json.
4. The memory - the recent defects of earlier runs, so you do not repeat them:

${memory.length ? memory.map((line) => `- ${line}`).join('\n') : '- (no lessons recorded yet)'}

Rules that bind you:
- Do not ask a question, and do not wait for approval. If something is ambiguous, choose the most
  conservative reading that still does the job, and record the choice.
- Escalate only for a lack of API funds or a banned account; otherwise handle it yourself. If an
  act is reserved to the owner (git refs, signing keys, Play uploads), record \`needsOwner\` with
  your proposed remedy and continue with the next best action.
- One Gradle consumer per slot at a time.
- End your report with the claim ledger (\`CLAIM / LABEL / EVIDENCE\`; MEASURED rows name the command
  or the \`path:line\`), then the round artifact JSON described in your card.

Write your round artifact to:
\`${path.join(stateDir(runId), `round-${round}`, reportName)}\`

---

${cardText}
`
}

/** Where one role's round artifact and worker ledger land. */
function roundPaths(runId, round, role, tag = '') {
  const dir = path.join(stateDir(runId), `round-${round}`)
  mkdirSync(dir, { recursive: true })
  const base = role === 'checker' ? 'checker' : role
  return {
    dir,
    report: path.join(dir, `${base}${tag}.json`),
    lessons: path.join(dir, 'lessons.json'),
    workerId: `${runId.replace(/[^a-zA-Z0-9-]/g, '')}-r${round}-${role}${tag}`
  }
}

function writeBrief(runId, round, role, tag, text) {
  const dir = path.join(stateDir(runId), `round-${round}`)
  mkdirSync(dir, { recursive: true })
  const file = path.join(dir, `${role}${tag}.brief.md`)
  writeFileSync(file, text)
  return file
}

/** Which worker channel to use, honouring `--channel`; `auto` prefers Codex then Copilot. */
function chooseChannel(requested) {
  if (requested === 'codex' || requested === 'copilot') return requested
  const codexAvailable = existsSync(path.join(ROOT, '.cursor', 'mcp', 'codex-launcher.cjs'))
  if (codexAvailable) return 'codex'
  const copilot = shell('where', ['copilot'])
  return copilot.status === 0 ? 'copilot' : null
}

/** Launch one worker on one brief and wait for it, returning its ledger verdict. */
function launchWorker(channel, id, briefFile) {
  const runner = channel === 'codex' ? 'scripts/codex-run.mjs' : 'scripts/copilot-run.mjs'
  const launch = shell('node', [runner, 'run', '--id', id, '--prompt-file', briefFile, '--label', `autonomy ${id}`])
  const ledger = channel === 'codex' ? path.join(ROOT, '.kiln', 'codex', id) : path.join(ROOT, '.kiln', 'copilot', id)
  const meta = readJsonSafe(`${ledger}.meta.json`)
  const exit = readJsonSafe(`${ledger}.exit.json`)
  const verdict = meta.ok ? classifyWorkerFromDisk(meta.value, exit.ok ? exit.value : null) : 'LOST'
  if (launch.status !== 0 && verdict === 'LOST') {
    return { verdict, reason: `the ${channel} launch failed: ${(launch.stderr || launch.stdout).trim().split(/\r?\n/).slice(-3).join(' ')}` }
  }
  return { verdict, reason: null }
}

/** The orchestrator's own gate: it re-runs verification and reads the exit code itself. */
function runGate(slot, { skipBuild = false, summaryFile = null } = {}) {
  const args = ['scripts/verify.mjs', '--slot', slot]
  if (!skipBuild) args.push('--build')
  const result = shell('node', args)
  const rows = result.stdout.split(/\r?\n/).filter((line) => /^\s+(PASS|FAIL|UNVERIFIED|SKIP)\s/.test(line))
  const failures = rows.filter((line) => /^\s+(FAIL|UNVERIFIED)\s/.test(line))
  const summary = failures.length
    ? failures.slice(0, 6).map((line) => line.trim()).join(' | ')
    : rows.length
      ? 'every reported row passed'
      : `verify.mjs exited ${result.status} with no readable rows`
  if (summaryFile) writeFileSync(summaryFile, `${result.stdout}\n${result.stderr}`)
  return { failed: result.status !== 0, exitCode: result.status, summary }
}

function recordLesson(lesson) {
  mkdirSync(MEMORY_DIR, { recursive: true })
  appendFileSync(LESSONS_FILE, `${JSON.stringify(lesson)}\n`)
}

function recordDecision(decision) {
  mkdirSync(MEMORY_DIR, { recursive: true })
  appendFileSync(DECISIONS_FILE, `${JSON.stringify(decision)}\n`)
}

/** Run one role and return its validated report, or a record of why there is none. */
function runRole({ role, slot, round, runId, channel, lessons, tag = '' }) {
  const paths = roundPaths(runId, round, role, tag)
  const briefFile = writeBrief(runId, round, role, tag, briefFor({ role, slot, round, runId, lessons }))
  console.log(`run-autonomy: round ${round} ${role}${tag} -> ${channel} worker ${paths.workerId}`)
  const worker = launchWorker(channel, paths.workerId, briefFile)
  console.log(`run-autonomy: round ${round} ${role}${tag} worker ${paths.workerId}: ${worker.verdict}`)

  if (worker.reason) return { report: null, verdict: worker.verdict, reason: worker.reason, paths }
  if (!existsSync(paths.report)) {
    return { report: null, verdict: worker.verdict, reason: `${role} wrote no report at ${path.relative(ROOT, paths.report)}`, paths }
  }
  const raw = readJsonSafe(paths.report)
  if (!raw.ok) return { report: null, verdict: worker.verdict, reason: `${role} report is unreadable: ${raw.error}`, paths }
  const checked = validateRoleReport(raw.value, { role, round })
  if (!checked.ok) return { report: null, verdict: worker.verdict, reason: `${role} report is invalid: ${checked.problems.join('; ')}`, paths }
  return { report: checked.value, verdict: worker.verdict, reason: null, paths }
}

/** Collect a checker's lessons, validate them, and put them in memory. */
function harvestLessons(checker, runId, round) {
  if (!checker?.paths?.lessons || !existsSync(checker.paths.lessons)) return { accepted: 0, rejected: ['the checker wrote no lessons.json'] }
  const raw = readJsonSafe(checker.paths.lessons)
  if (!raw.ok) return { accepted: 0, rejected: [`lessons.json is unreadable: ${raw.error}`] }
  const checked = validateLessons(raw.value)
  if (!checked.ok) return { accepted: 0, rejected: checked.problems }
  for (const lesson of checked.value) {
    recordLesson({ ...lesson, slot: checker.report.slot, round, runId, recordedAt: new Date().toISOString() })
  }
  return { accepted: checked.value.length, rejected: [] }
}

function runRound({ slot, round, runId, channel, lessons, skipBuild, fixRounds }) {
  const reports = []
  const record = { slot, round, runId, startedAt: new Date().toISOString(), roles: {}, gate: null, outcome: null, lessons: null }

  for (const role of ['setup', 'writer', 'checker']) {
    const result = runRole({ role, slot, round, runId, channel, lessons })
    record.roles[role] = { verdict: result.verdict, reason: result.reason, report: result.report }
    if (result.report) reports.push(result.report)
    if (/^(BLOCKED|LOST)/.test(result.verdict ?? '')) {
      record.outcome = { action: 'blocked', reason: result.verdict, note: `${role} worker: ${result.reason ?? result.verdict}` }
      break
    }
    if (role === 'checker') {
      record.lessons = harvestLessons(result, runId, round)
      record.paths = result.paths
    }
  }

  if (!record.outcome) {
    const gateFile = path.join(stateDir(runId), `round-${round}`, 'gate.log')
    let gate = runGate(slot, { skipBuild, summaryFile: gateFile })
    record.gate = { failed: gate.failed, exitCode: gate.exitCode, summary: gate.summary }

    let fix = 0
    while (gate.failed && fix < fixRounds) {
      fix += 1
      console.log(`run-autonomy: round ${round} gate failed, fix attempt ${fix}/${fixRounds}`)
      const fixer = runRole({ role: 'checker', slot, round, runId, channel, lessons, tag: `-fix${fix}` })
      if (fixer.report) reports.push(fixer.report)
      if (/^(BLOCKED|LOST)/.test(fixer.verdict ?? '')) break
      gate = runGate(slot, { skipBuild })
      record.gate = { failed: gate.failed, exitCode: gate.exitCode, summary: gate.summary, fixAttempts: fix }
    }

    record.outcome = decideOutcome({ reports, gate: record.gate })
  }

  record.endedAt = new Date().toISOString()
  writeFileSync(path.join(stateDir(runId), `round-${round}`, 'round.json'), JSON.stringify(record, null, 2) + '\n')
  recordDecision({
    runId,
    slot,
    round,
    recordedAt: record.endedAt,
    gate: record.gate,
    outcome: record.outcome,
    roles: Object.fromEntries(
      Object.entries(record.roles).map(([role, row]) => [role, { verdict: row.verdict, reason: row.reason }])
    ),
    lessons: record.lessons
  })
  return record
}

function main() {
  if (has('--help')) {
    console.log(USAGE)
    return 0
  }

  const slotArg = arg('--slot')
  const all = has('--all')
  const forever = has('--forever')
  const dryRun = has('--dry-run')
  const rounds = Number(arg('--rounds', forever ? '0' : '1'))
  const lessonsLimit = Number(arg('--memory', '8'))
  const skipBuild = has('--skip-build')
  const fixRounds = Number(arg('--fix-rounds', '3'))
  const channelArg = arg('--channel', 'auto')

  if (!slotArg && !all) fail('nothing to run: pass --slot <slug> or --all\n\n' + USAGE)
  if (!Number.isInteger(rounds) || rounds < 0) fail('--rounds must be a non-negative integer')
  if (!Number.isInteger(fixRounds) || fixRounds < 0) fail('--fix-rounds must be a non-negative integer')
  if (!Number.isInteger(lessonsLimit) || lessonsLimit < 0) fail('--memory must be a non-negative integer')

  const slots = all ? registrySlots() : [slotArg]
  if (!slots.length) fail('no runnable slot found (the registry lists none that exist on disk)')
  // `--all` cycles what is runnable; an explicitly named slot that cannot run is an error, because
  // the operator asked for that one.
  const runnable = all
    ? slots.filter((slot) => slotDir(slot) && existsSync(path.join(slotDir(slot), 'capabilities.json')))
    : slots
  if (!runnable.length) fail('no runnable slot found (every registry slot is missing its directory or capabilities.json)')
  if (!all) {
    for (const slot of runnable) {
      if (!slotDir(slot)) fail(`slot not found: apps/${slot}`)
      if (!existsSync(path.join(slotDir(slot), 'capabilities.json'))) {
        fail(`apps/${slot}/capabilities.json is missing; not a slot this contour can run`)
      }
    }
  }

  const runId = arg('--resume') ?? arg('--run-id') ?? runIdFor(runnable[0])
  const channel = dryRun ? 'auto' : chooseChannel(channelArg)
  if (!dryRun && !channel) {
    fail('neither Codex nor Copilot is usable as a worker channel; run `node scripts/codex-run.mjs probe` / `node scripts/copilot-run.mjs probe`', 1)
  }
  const lessons = recentLessons(readJsonl(LESSONS_FILE), lessonsLimit)

  if (dryRun) {
    for (const slot of runnable) {
      for (const role of ['setup', 'writer', 'checker']) {
        console.log(`\n===== ${role} (round 1, ${slot}) =====\n`)
        console.log(briefFor({ role, slot, round: 1, runId, lessons }))
      }
    }
    return 0
  }

  mkdirSync(stateDir(runId), { recursive: true })
  console.log(
    `run-autonomy: run ${runId}, channel ${channel}, slots ${runnable.join(', ')}, rounds ${forever ? 'forever' : rounds}`
  )

  let completed = 0
  for (let round = 1; forever || round <= rounds; round += 1) {
    for (const slot of runnable) {
      const record = runRound({ slot, round, runId, channel, lessons, skipBuild, fixRounds })
      const gate = record.gate ? (record.gate.failed ? 'FAIL' : 'PASS') : 'not run'
      console.log(`run-autonomy: round ${round} ${slot}: gate ${gate}, outcome ${record.outcome?.action} (${record.outcome?.reason})`)
      if (record.outcome?.action === 'escalate' || record.outcome?.action === 'blocked') {
        console.error(`run-autonomy: stopping on ${record.outcome.reason}: ${record.outcome.note}`)
        return 1
      }
      completed += 1
    }
  }
  console.log(`run-autonomy: ${completed} round(s) completed; memory holds ${readJsonl(LESSONS_FILE).length} lesson(s)`)
  return 0
}

process.exitCode = main()
