#!/usr/bin/env node
/**
 * Offline regression suite for the autonomous contour's pure rules
 * (`harness/autonomy/lib/autonomy.mjs`).
 *
 * No Gradle, no worker, no device: it drives the validators and the round decision with synthetic
 * reports whose verdict is known, including the legs that must fail. A validator that cannot fail
 * is not a validator, and this loop is exactly the place where a permissive one would turn an
 * unlabelled claim into a stored "lesson".
 *
 *   node scripts/test-autonomy.mjs
 */

import {
  decideOutcome,
  ESCALATION_REASONS,
  OWNER_RESERVED_REASONS,
  recentLessons,
  renderLesson,
  ROLE_ORDER,
  validateLessons,
  validateRoleReport
} from '../harness/autonomy/lib/autonomy.mjs'

let failures = 0
function check(name, condition, detail = '') {
  if (condition) {
    console.log(`  ok   ${name}`)
  } else {
    failures += 1
    console.log(`  FAIL ${name}${detail ? ` - ${detail}` : ''}`)
  }
}

const baseClaim = { claim: 'the build compiles', label: 'MEASURED', evidence: 'assembleDebug exit 0' }

const goodSetup = {
  role: 'setup',
  round: 1,
  slot: 'demo',
  status: 'ready',
  actions: ['enabled billing'],
  commands: [{ command: 'node scripts/verify.mjs --slot demo --build', exitCode: 0 }],
  needsOwner: null,
  claims: [baseClaim]
}

const goodChecker = {
  role: 'checker',
  round: 1,
  slot: 'demo',
  verdict: 'PASS',
  commands: [{ command: 'node scripts/verify.mjs --slot demo --build', exitCode: 0 }],
  claims: [{ claim: 'insets are honoured', label: 'MEASURED', evidence: 'uiux.insets PASS over 26 sources' }]
}

const goodLesson = {
  id: 'insets-bottom-bar',
  symptom: 'the action bar paints under the navigation bar',
  rootCause: 'the bottom bar names no navigation-bar inset',
  fixClass: 'inset-aware pinned chrome',
  prevention: 'pinned bottom chrome must call navigationBarsPadding()',
  preventionLivesIn: 'scripts/core/uiux.mjs uiux.insets',
  evidence: 'uiux.insets FAIL at Round.kt:88, fixed, PASS on re-run'
}

console.log('autonomy: role reports')
check('a well-formed setup report validates', validateRoleReport(goodSetup, { role: 'setup', round: 1 }).ok)
check('a well-formed checker report validates', validateRoleReport(goodChecker, { role: 'checker', round: 1 }).ok)
check(
  'a report with no claim ledger is refused',
  !validateRoleReport({ ...goodSetup, claims: [] }).ok,
  'a report without the ledger is not a handoff'
)
check(
  'an unlabelled claim is refused',
  !validateRoleReport({ ...goodSetup, claims: [{ claim: 'it works', evidence: 'trust me' }] }).ok
)
check(
  'a MEASURED claim with no evidence is refused',
  !validateRoleReport({ ...goodSetup, claims: [{ claim: 'it works', label: 'MEASURED', evidence: '' }] }).ok
)
check(
  'UNVERIFIED with its evidence is accepted, not treated as failure',
  validateRoleReport({
    ...goodSetup,
    claims: [{ claim: 'the shelf pays', label: 'UNVERIFIED', evidence: 'no priced comparable found' }]
  }).ok
)
check(
  'a report of the wrong role is refused',
  !validateRoleReport({ ...goodSetup, role: 'writer' }, { role: 'setup' }).ok
)
check(
  'a command with no exit code is refused',
  !validateRoleReport({ ...goodSetup, commands: [{ command: 'node scripts/verify.mjs' }] }).ok
)
check(
  'a needsOwner reason outside the allowed set is refused',
  !validateRoleReport({ ...goodSetup, needsOwner: { reason: 'tired', proposal: 'stop' } }).ok
)
check(
  'a funds escalation with a proposal is accepted',
  validateRoleReport({ ...goodSetup, needsOwner: { reason: Object.keys(ESCALATION_REASONS)[0], proposal: 'switch to the copilot channel' } }).ok
)
check(
  'an owner-reserved act with a proposal is accepted',
  validateRoleReport({ ...goodSetup, needsOwner: { reason: Object.keys(OWNER_RESERVED_REASONS)[0], proposal: 'leave the refs to the owner' } }).ok
)

console.log('autonomy: lessons')
check('a complete lesson validates', validateLessons([goodLesson]).ok)
for (const field of ['symptom', 'rootCause', 'fixClass', 'prevention', 'preventionLivesIn']) {
  const without = { ...goodLesson }
  delete without[field]
  check(`a lesson without ${field} is refused`, !validateLessons([without]).ok)
}
check('a non-array is refused', !validateLessons({ lesson: goodLesson }).ok)

console.log('autonomy: round outcomes')
check('the role order is setup, writer, checker', ROLE_ORDER.join(',') === 'setup,writer,checker')
check(
  'a passing gate advances',
  decideOutcome({ reports: [goodSetup, goodChecker], gate: { failed: false } }).action === 'advance'
)
check(
  'a failing gate asks for a fix',
  decideOutcome({ reports: [goodSetup, goodChecker], gate: { failed: true, summary: 'uiux.insets FAIL' } }).action === 'fix'
)
check(
  'an UNVERIFIED checker does not become a pass',
  decideOutcome({ reports: [goodSetup, { ...goodChecker, verdict: 'UNVERIFIED' }], gate: { failed: false } }).action === 'next-round'
)
check(
  'a missing checker does not become a pass',
  decideOutcome({ reports: [goodSetup], gate: { failed: false } }).action === 'next-round'
)
check(
  'API funds escalate',
  decideOutcome({
    reports: [{ ...goodSetup, needsOwner: { reason: 'api-funds', proposal: 'pause and resume later' } }],
    gate: { failed: false }
  }).action === 'escalate'
)
check(
  'a banned account escalates',
  decideOutcome({
    reports: [{ ...goodSetup, needsOwner: { reason: 'account-ban', proposal: 'use the other channel' } }],
    gate: { failed: false }
  }).action === 'escalate'
)
check(
  'an owner-reserved act does not stop the loop',
  (() => {
    const decision = decideOutcome({
      reports: [{ ...goodSetup, needsOwner: { reason: 'git-refs', proposal: 'leave the commit to the owner' } }, goodChecker],
      gate: { failed: false }
    })
    return decision.action === 'advance' && decision.reservedNotes.length === 1
  })()
)

console.log('autonomy: memory')
const lessons = Array.from({ length: 12 }, (_, i) => ({ ...goodLesson, id: `l${i}` }))
check('the most recent lessons are what a brief gets', recentLessons(lessons, 8).map((l) => l.id).join(',') === lessons.slice(-8).map((l) => l.id).join(','))
check('a limit larger than the memory returns everything', recentLessons(lessons, 99).length === 12)
check('a non-array is empty', recentLessons(null).length === 0)
check(
  'a lesson renders with its prevention and where it lives',
  renderLesson(goodLesson) === `${goodLesson.symptom} -> prevent: ${goodLesson.prevention} (${goodLesson.preventionLivesIn})`
)
check('an incomplete lesson renders as nothing rather than half a line', renderLesson({ symptom: 'x' }) === null)

if (failures) {
  console.error(`\ntest-autonomy: ${failures} failure(s)`)
  process.exit(1)
}
console.log('\ntest-autonomy: all checks passed')
