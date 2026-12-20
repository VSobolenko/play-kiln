export const SCHEMA_VERSION = 1

/** The three roles of the autonomous contour, in round order. */
export const ROLE_ORDER = Object.freeze(['setup', 'writer', 'checker'])

/** Labels the grounded-claims rule allows on a reported claim. */
export const CLAIM_LABELS = Object.freeze(['MEASURED', 'ON RECORD', 'INFERRED', 'UNVERIFIED'])

/**
 * The two conditions the owner's instruction allows an agent to escalate on. Anything else is the
 * agent's own decision, recorded rather than asked.
 */
export const ESCALATION_REASONS = Object.freeze({
  'api-funds': 'the API allowance is gone (no money left to call the model)',
  'account-ban': 'the provider account is banned or suspended'
})

/** A decision the authorization rules reserve to the owner; the round records it and moves on. */
export const OWNER_RESERVED_REASONS = Object.freeze({
  'git-refs': 'moving git refs needs the owner\'s explicit instruction',
  'signing-key': 'generating or rotating a signing key is the owner\'s',
  'play-upload': 'uploading or publishing to Play needs the owner\'s yes'
})

const isObject = (value) => value !== null && typeof value === 'object' && !Array.isArray(value)
const isNonEmptyString = (value) => typeof value === 'string' && value.trim().length > 0
const isCount = (value) => Number.isInteger(value) && value >= 1

/**
 * Validate one round artifact a role wrote.
 *
 * Returns `{ ok: true, value }` or `{ ok: false, problems: [...] }`. Deliberately strict about the
 * claim ledger: a report with an unlabelled claim, or a MEASURED row naming no evidence, is not a
 * handoff (`.cursor/rules/grounded-claims.mdc`), so the round refuses it rather than storing it.
 *
 * @param {unknown} raw parsed JSON
 * @param {{ role?: string, round?: number }} [expect] what the orchestrator asked for
 */
export function validateRoleReport(raw, expect = {}) {
  const problems = []
  if (!isObject(raw)) return { ok: false, problems: ['the report is not a JSON object'] }

  if (!ROLE_ORDER.includes(raw.role)) problems.push(`role must be one of ${ROLE_ORDER.join(', ')} (found ${JSON.stringify(raw.role)})`)
  if (expect.role && raw.role !== expect.role) problems.push(`role is ${JSON.stringify(raw.role)}, expected ${JSON.stringify(expect.role)}`)
  if (!isCount(raw.round)) problems.push(`round must be a positive integer (found ${JSON.stringify(raw.round)})`)
  else if (expect.round && raw.round !== expect.round) problems.push(`round is ${raw.round}, expected ${expect.round}`)
  if (!isNonEmptyString(raw.slot)) problems.push('slot is required')

  const statusField = raw.role === 'checker' ? 'verdict' : 'status'
  if (!isNonEmptyString(raw[statusField])) problems.push(`${statusField} is required`)

  const commands = raw.commands ?? []
  if (!Array.isArray(commands)) problems.push('commands must be an array')
  else {
    commands.forEach((entry, index) => {
      if (!isObject(entry) || !isNonEmptyString(entry.command)) problems.push(`commands[${index}] names no command`)
      else if (!Number.isInteger(entry.exitCode)) problems.push(`commands[${index}] carries no integer exitCode`)
    })
  }

  if (raw.needsOwner !== null && raw.needsOwner !== undefined) {
    const reason = raw.needsOwner?.reason
    const known = ESCALATION_REASONS[reason] ?? OWNER_RESERVED_REASONS[reason]
    if (!known) {
      problems.push(`needsOwner.reason ${JSON.stringify(reason)} is not one of ${[...Object.keys(ESCALATION_REASONS), ...Object.keys(OWNER_RESERVED_REASONS)].join(', ')}`)
    }
    if (!isNonEmptyString(raw.needsOwner?.proposal)) problems.push('needsOwner carries no proposed remedy')
  }

  const claims = raw.claims
  if (!Array.isArray(claims) || claims.length === 0) problems.push('claims is empty: a report without the claim ledger is not a handoff')
  else {
    claims.forEach((claim, index) => {
      if (!isObject(claim) || !isNonEmptyString(claim.claim)) problems.push(`claims[${index}] states no claim`)
      else if (!CLAIM_LABELS.includes(claim.label)) problems.push(`claims[${index}] has label ${JSON.stringify(claim.label)}, not one of ${CLAIM_LABELS.join(', ')}`)
      else if (!isNonEmptyString(claim.evidence)) problems.push(`claims[${index}] (${claim.label}) carries no evidence`)
    })
  }

  return problems.length ? { ok: false, problems } : { ok: true, value: raw }
}

/**
 * Validate the lessons a checker recorded. All four fields are required, because a lesson without
 * a prevention is a complaint, and a prevention with no home is forgotten by the next run.
 */
export function validateLessons(raw) {
  const problems = []
  if (!Array.isArray(raw)) return { ok: false, problems: ['lessons is not an array'] }
  raw.forEach((lesson, index) => {
    const at = `lessons[${index}]`
    if (!isObject(lesson)) {
      problems.push(`${at} is not an object`)
      return
    }
    for (const field of ['symptom', 'rootCause', 'fixClass', 'prevention', 'preventionLivesIn']) {
      if (!isNonEmptyString(lesson[field])) problems.push(`${at} lacks ${field}`)
    }
  })
  return problems.length ? { ok: false, problems } : { ok: true, value: raw }
}

/**
 * Decide what an orchestrator does with one round's outcomes.
 *
 * `gate` is the orchestrator's own re-run of the verification, never a role's claim. The escalation
 * rule is the owner's: only a funds or ban condition stops the loop for a human; an owner-reserved
 * act is recorded and the loop continues.
 */
export function decideOutcome({ reports = [], gate } = {}) {
  const reportsByRole = Object.fromEntries(reports.map((report) => [report.role, report]))

  const escalation = reports.find((report) => report?.needsOwner && ESCALATION_REASONS[report.needsOwner.reason])
  if (escalation) {
    return {
      action: 'escalate',
      reason: escalation.needsOwner.reason,
      note: `${ESCALATION_REASONS[escalation.needsOwner.reason]}; the agent's proposal: ${escalation.needsOwner.proposal}`
    }
  }

  const reserved = reports.filter((report) => report?.needsOwner && OWNER_RESERVED_REASONS[report.needsOwner.reason])
  const reservedNotes = reserved.map((report) => `${report.role}: ${report.needsOwner.reason} deferred to the owner`)

  if (gate?.failed) {
    return {
      action: 'fix',
      reason: 'gate-failed',
      note: `the orchestrator's own gate failed: ${gate.summary}`,
      reservedNotes
    }
  }

  const checker = reportsByRole.checker
  if (!checker || checker.verdict === 'UNVERIFIED') {
    return {
      action: 'next-round',
      reason: 'unverified',
      note: 'the checker could not decide; the next round starts from the recorded state instead of a pass',
      reservedNotes
    }
  }

  return { action: 'advance', reason: 'gate-passed', note: 'the gate passed; the round is recorded and the next one starts', reservedNotes }
}

/** What a brief must carry from memory: the most recent lessons, oldest first. */
export function recentLessons(entries, limit = 8) {
  if (!Array.isArray(entries)) return []
  const count = Number.isInteger(limit) && limit > 0 ? limit : 8
  return entries.slice(-count)
}

/** One lesson as the brief renders it: short, and naming where its prevention lives. */
export function renderLesson(lesson) {
  const fields = [lesson?.symptom, lesson?.prevention, lesson?.preventionLivesIn].filter(isNonEmptyString)
  return fields.length === 3 ? `${fields[0]} -> prevent: ${fields[1]} (${fields[2]})` : null
}
