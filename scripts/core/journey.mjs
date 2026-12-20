// The primary user journey, as an executable claim: can a person actually finish the app's job?
//
// Why this exists. Every gate in the core measures form: the APK builds, the store pack is complete,
// the palette is derived, an API appears in a file. None of them asks whether the journey the app
// exists for can be walked from its first screen to its last, which is why a slot can ship with
// every gate green and still be called unusable by the people who install it. The web evidence in
// `docs/research/2026-12-12-agentic-factory-harness-audit.md` §4 names the mechanism the strongest
// coding harnesses use: SWE-bench grades a submission against FAIL_TO_PASS / PASS_TO_PASS test sets,
// not against a diff that looks right. The Android equivalent of that test set is an instrumented
// Compose journey test, and this module is the sensor that asks a slot for one.
//
// What it measures, and what it refuses to claim. It reads Kotlin source, not a running device, so
// it cannot know that a tap lands on the right node or that the next screen renders. What it can
// decide statically, and does, is that a journey test EXISTS and is shaped like a journey:
//
//   (a) `ui.journey.missing-test`   app/src/androidTest holds no Kotlin test at all. A slot with no
//       executable primary-journey test is the defect this module was written for.
//   (b) `ui.journey.no-compose-rule` no file declares createAndroidComposeRule / createComposeRule
//       / createEmptyComposeRule, so no Compose UI is hosted and nothing is driven.
//   (c) `ui.journey.single-screen`  no file drives at least three interactions across at least two
//       screens. Screens are derived from navigation usage (NavHost / rememberNavBackStack /
//       NavDisplay / entryProvider / Destination) or from distinct test functions that each assert
//       a different screen tag.
//   (d) `ui.journey.no-assertion`   a file that drives three or more interactions never asserts a
//       visible outcome after one of them (no assertIsDisplayed / assertExists / waitUntil and
//       their siblings), so it acts without checking what appeared.
//
// An interaction is a statement that finds a node or clicks one, counted once per statement: a
// `onNodeWithText(x).performClick()` chain is one tap, not two, because that is what a person did.
// A finding names the file and the line, so it is actionable without a build, and it carries the
// remedy in the same object.
//
// The honest limit is stated rather than implied: a suite with three invented interactions and one
// assertion satisfies this sensor, exactly as a padded promise contract satisfies
// `slot.differentiators`. What it removes is the *unnoticed* missing journey, not a dishonest one;
// the judgement that the app is usable stays with the owner, who installs it.
//
// `checkJourney` is the slot-scoped verdict. A slot with no `app/src/main` is not a product and is
// SKIPped rather than failed, a slot with Kotlin but no androidTest FAILs naming the missing path,
// and a slot whose journey passes reports the counted interactions and screens. The inline fixture
// suite writes real synthetic trees under `.kiln/scratch` (never the system temp directory, per
// `.cursor/rules/workspace-hygiene.mdc`) and drives every leg, including the ones that must fail.
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import path from 'node:path'
import { SCRATCH_DIR } from '../lib/scratch.mjs'
// Imported, never re-implemented: `decodeSource` is the one place that decides a file is binary, and
// `stripKotlinComments` is the one place that blanks Kotlin comments without swallowing strings.
import { decodeSource } from './build.mjs'
import { stripKotlinComments } from './localization.mjs'
import { VERDICT, expectEqual, expectTrue, fail, guard, pass, runFixtures, skip, unverified } from './lib.mjs'
import { walkSlotFiles } from './manifest.mjs'

/** The minimum a test must do before it can be called a journey: three interactions, two screens. */
export const MIN_INTERACTIONS = 3

/** The rule ids this module can report. Each is a finding `rule`, never a separate check row. */
export const JOURNEY_RULES = Object.freeze([
  'ui.journey.missing-test',
  'ui.journey.no-compose-rule',
  'ui.journey.single-screen',
  'ui.journey.no-assertion'
])

const MAIN_PARTS = ['app', 'src', 'main']
const ANDROID_TEST_PARTS = ['app', 'src', 'androidTest']
const UNIT_TEST_PARTS = ['app', 'src', 'test']
const KOTLIN = /\.kt$/i

// Call forms, not import lines: an `import ...createComposeRule` hosts nothing, and a file that only
// imports the rule would otherwise pass on its import block alone.
const COMPOSE_RULE = /\bcreateAndroidComposeRule\s*[<(]|\bcreate(?:Empty)?ComposeRule\s*\(/
const NAV_USE = /\bNavHost\s*\(|\brememberNavBackStack\s*\(|\bNavDisplay\s*\(|\bentryProvider\s*\{/
const DESTINATION = /\bDestination\.\w+|\bcomposable\s*\(|\bentry\s*[<(]/
// The interaction vocabulary the owner named for this sensor, kept literal on purpose: widening it
// here would make the threshold easier to clear without making the journey more real.
const INTERACTION = /\b(?:onNodeWithText|onNodeWithTag|performClick)\s*\(/
// A visible outcome: something asserted about what is on screen, or a wait for it to arrive.
const ASSERTION =
  /\b(?:assertIsDisplayed|assertExists|assertDoesNotExist|assertIsEnabled|assertIsSelected|assertTextEquals|assertCountEquals|waitUntil)\b/
const TAG_FINDER = /\bonNodeWith(?:Text|Tag)\s*\(\s*([^)\n]*)/
const TEST_ANNOTATION = /@Test\b/g

const lineAt = (text, index) => text.slice(0, index).split(/\r?\n/).length
const finding = (rule, file, line, message, remedy) => ({ file, line, rule, message, remedy })
const describeFinding = (item) =>
  `${item.file}${item.line === 'slot' ? '' : `:${item.line}`} [${item.rule}] ${item.message}`

/** Every Kotlin file under `dir`, sorted so a report is stable between runs. Never throws. */
function kotlinFiles(dir) {
  if (!existsSync(dir)) return []
  return walkSlotFiles(dir)
    .filter((file) => KOTLIN.test(file))
    .sort()
}

/** The files a journey test may live in: the instrumented set first, then the unit-test set. */
function journeyFiles(slotDir) {
  return [
    ...kotlinFiles(path.join(slotDir, ...ANDROID_TEST_PARTS)),
    ...kotlinFiles(path.join(slotDir, ...UNIT_TEST_PARTS))
  ]
}

/** Splits a file at its `@Test` annotations, so each function is measured on its own. */
function testFunctions(code) {
  const starts = [...code.matchAll(TEST_ANNOTATION)].map((match) => match.index)
  return starts.map((start, index) => ({
    index: start,
    text: code.slice(start, index + 1 < starts.length ? starts[index + 1] : code.length)
  }))
}

/**
 * Interactions as a person counts them: one per statement that finds or clicks a node.
 *
 * A `onNodeWithText(x).performClick()` chain is one tap, so counting call sites would report two.
 * The cost is the opposite error on a chain split over several lines, which can count twice; the
 * number is a shape test with a floor, not a measurement, and the header says so.
 */
function interactionCount(code) {
  return code.split(/\r?\n/).filter((line) => INTERACTION.test(line)).length
}

/**
 * The number of distinct screens one file exercises.
 *
 * Two derivations. A file that hosts navigation is multi-screen by construction, even when the
 * destination list is defined elsewhere, so it counts the destinations it names with a floor of two.
 * A file that does not navigate is multi-screen only when distinct test functions each assert a
 * different screen tag: a single function clicking around one screen is exactly the `barstock`
 * shape this leg exists to name, and it stays one screen.
 */
function screensOf(code, functions) {
  if (NAV_USE.test(code)) {
    const destinations = new Set(
      [...code.matchAll(new RegExp(DESTINATION.source, 'g'))].map((match) => match[0].replace(/\s+/g, ''))
    )
    return Math.max(2, destinations.size)
  }
  const tags = new Set()
  for (const fn of functions) {
    if (!INTERACTION.test(fn.text)) continue
    if (!ASSERTION.test(fn.text)) continue
    const tag = TAG_FINDER.exec(fn.text)
    if (tag) tags.add(tag[1].trim())
  }
  return tags.size
}

/** One journey file, measured. `null` when the file is binary or unreadable, which is not a verdict. */
function analyse(slotDir, file) {
  let text
  try {
    text = decodeSource(readFileSync(file))
  } catch {
    return null
  }
  if (text === null) return null
  const code = stripKotlinComments(text)
  const functions = testFunctions(code)
  const firstInteraction = code.search(INTERACTION)
  return {
    rel: path.relative(slotDir, file).split(path.sep).join('/'),
    code,
    interactions: interactionCount(code),
    screens: screensOf(code, functions),
    hasComposeRule: COMPOSE_RULE.test(code),
    // The ordering matters: an assertion *before* the tap proves nothing about what the tap
    // produced, which is why the assertion is looked for only after the first interaction.
    assertsAfterInteraction: functions.some((fn) => {
      const first = fn.text.search(INTERACTION)
      return first >= 0 && ASSERTION.test(fn.text.slice(first))
    }),
    firstInteractionLine: firstInteraction < 0 ? 1 : lineAt(code, firstInteraction)
  }
}

/** The line a file-wide finding anchors to: its first test function, or line 1. */
function testAnchor(analysis) {
  const index = analysis.code.search(/@Test\b/)
  return index < 0 ? 1 : lineAt(analysis.code, index)
}

const isJourney = (analysis) => analysis.screens >= 2 && analysis.interactions >= MIN_INTERACTIONS

/**
 * Every reason this slot's journey is not yet a journey, as structured findings.
 *
 * Empty means the static shape is satisfied: an androidTest test exists, it hosts Compose, some file
 * drives at least three interactions across at least two screens, and every file that drives three
 * interactions also asserts an outcome. It does not mean the app works, and this header says so
 * rather than letting an empty array read as an approval.
 */
export function journeyFindings(slotDir) {
  if (typeof slotDir !== 'string' || slotDir.trim() === '') {
    throw new Error('journeyFindings needs a slot directory')
  }
  const androidTestFiles = kotlinFiles(path.join(slotDir, ...ANDROID_TEST_PARTS))
  const findings = []

  if (androidTestFiles.length === 0) {
    findings.push(
      finding(
        'ui.journey.missing-test',
        'slot',
        'slot',
        'no executable journey test: app/src/androidTest holds no Kotlin test, so the primary user ' +
          'journey is never driven',
        'add app/src/androidTest/java/<package>/JourneyTest.kt with @get:Rule val composeRule = ' +
          'createAndroidComposeRule<MainActivity>() that walks the primary journey ' +
          `(>= ${MIN_INTERACTIONS} interactions across >= 2 screens) and asserts what each screen shows`
      )
    )
  }

  const analyses = journeyFiles(slotDir).map((file) => analyse(slotDir, file)).filter(Boolean)
  if (analyses.length === 0) return findings

  const best = analyses.reduce((left, right) => (right.interactions > left.interactions ? right : left))

  if (!analyses.some((analysis) => analysis.hasComposeRule)) {
    findings.push(
      finding(
        'ui.journey.no-compose-rule',
        best.rel,
        testAnchor(best),
        `no Compose test rule: none of ${analyses.length} journey file(s) declares ` +
          'createAndroidComposeRule / createComposeRule / createEmptyComposeRule, so no Compose UI is hosted',
        'declare @get:Rule val composeRule = createAndroidComposeRule<MainActivity>() (or ' +
          'createComposeRule) in the journey test'
      )
    )
  }

  if (!analyses.some(isJourney)) {
    findings.push(
      finding(
        'ui.journey.single-screen',
        best.rel,
        best.firstInteractionLine,
        `the journey never leaves one screen: the best file drives ${best.interactions} ` +
          `interaction(s) across ${best.screens} screen(s), and a journey needs >= ` +
          `${MIN_INTERACTIONS} interactions across >= 2 screens`,
        'extend the journey past the first screen: click a navigation affordance and assert the ' +
          'next screen, or add test functions that each assert a different screen tag'
      )
    )
  }

  const acting = analyses.filter((analysis) => analysis.interactions >= MIN_INTERACTIONS)
  const unasserted = acting.find((analysis) => !analysis.assertsAfterInteraction)
  if (unasserted) {
    findings.push(
      finding(
        'ui.journey.no-assertion',
        unasserted.rel,
        unasserted.firstInteractionLine,
        'no visible outcome is asserted after an interaction: the test drives ' +
          `${unasserted.interactions} interaction(s) and never checks what appeared`,
        'after each interaction assert what is now on screen: onNodeWithText(...).assertIsDisplayed(), ' +
          'or waitUntil { ... } for content that arrives asynchronously'
      )
    )
  }

  return findings
}

/**
 * The slot-scoped verdict: does this slot carry an executable journey, and does it walk one?
 *
 * SKIP is used for the states that are not defects: no slot was given, or the directory is not a
 * product (no `app/src/main`). A product slot with Kotlin but no androidTest is a FAIL, because the
 * journey test is the one artifact this gate exists to demand.
 */
export function checkJourney(slotDir) {
  return guard('ui.journey', () => {
    if (typeof slotDir !== 'string' || slotDir.trim() === '') {
      return skip('ui.journey', 'no slot directory was given, so no journey was read')
    }
    const mainDir = path.join(slotDir, ...MAIN_PARTS)
    if (!existsSync(mainDir)) {
      return skip('ui.journey', 'not a product: app/src/main is absent, so there is no app to drive')
    }
    if (kotlinFiles(mainDir).length === 0) {
      return skip('ui.journey', 'no Kotlin sources under app/src/main, so there is no journey to test')
    }
    const findings = journeyFindings(slotDir)
    if (findings.length > 0) {
      return fail('ui.journey', findings.map(describeFinding).join('; '))
    }
    const passing = journeyFiles(slotDir)
      .map((file) => analyse(slotDir, file))
      .filter(Boolean)
      .find((analysis) => isJourney(analysis) && analysis.assertsAfterInteraction)
    if (!passing) {
      // Unreachable while the findings above are empty, and kept because a gate that throws is an
      // UNVERIFIED nobody can read, while this sentence names exactly what could not be decided.
      return unverified(
        'ui.journey',
        'no single journey file both crosses two screens and asserts an outcome, so the journey ' +
          'cannot be called walked even though each leg was found somewhere'
      )
    }
    return pass(
      'ui.journey',
      `journey test drives ${passing.interactions} interaction(s) across ${passing.screens} ` +
        `screen(s) in ${passing.rel}`
    )
  })
}

// ---------------------------------------------------------------------------------------------
// Fixtures: synthetic slots under .kiln/scratch, each with a verdict that is known in advance.
// ---------------------------------------------------------------------------------------------

/** A Compose journey test file, with the imports a real one carries. */
function testFile(bodyLines, rule = 'createComposeRule()') {
  return [
    'package com.gexetr.fixture',
    '',
    'import androidx.compose.ui.test.assertIsDisplayed',
    'import androidx.compose.ui.test.junit4.createComposeRule',
    'import androidx.compose.ui.test.onNodeWithTag',
    'import androidx.compose.ui.test.onNodeWithText',
    'import androidx.compose.ui.test.performClick',
    'import org.junit.Rule',
    'import org.junit.Test',
    '',
    'class JourneyTest {',
    '    @get:Rule',
    `    val composeRule = ${rule}`,
    '',
    ...bodyLines,
    '}',
    ''
  ].join('\n')
}

/** Two screens (two functions, two tags), four interactions, an assertion after each. */
const TWO_SCREEN_JOURNEY = testFile([
  '    @Test',
  '    fun homeOpensLibrary() {',
  '        composeRule.onNodeWithText("Open").performClick()',
  '        composeRule.onNodeWithText("Library").assertIsDisplayed()',
  '        composeRule.onNodeWithText("Project").performClick()',
  '        composeRule.waitUntil(1_000) { true }',
  '    }',
  '',
  '    @Test',
  '    fun libraryOpensTabs() {',
  '        composeRule.onNodeWithTag("tabs").performClick()',
  '        composeRule.waitUntil(1_000) { true }',
  '    }'
])

/** One screen, one interaction, one assertion: the smallest thing that is still a test. */
const SINGLE_SCREEN_JOURNEY = testFile([
  '    @Test',
  '    fun savesTheRecord() {',
  '        composeRule.onNodeWithText("Save").performClick()',
  '        composeRule.onAllNodesWithText("Saved").assertCountEquals(1)',
  '    }'
])

/** Two screens by navigation, three taps, and nothing ever checked. */
const NO_ASSERTION_JOURNEY = testFile([
  '    @Test',
  '    fun walksTheShell() {',
  '        composeRule.setContent { AppNavHost() }',
  '        composeRule.onNodeWithText("Library").performClick()',
  '        composeRule.onNodeWithTag("detail").performClick()',
  '        composeRule.onNodeWithText("Save").performClick()',
  '    }',
  '',
  '    private fun AppNavHost() {',
  '        NavHost(navController = Unit as Nothing) {',
  '            composable("home") { }',
  '            composable("library") { }',
  '        }',
  '    }'
])

/** A Compose rule and no interaction at all. */
const ZERO_INTERACTION_JOURNEY = testFile([
  '    @Test',
  '    fun renders() {',
  '        composeRule.waitForIdle()',
  '    }'
])

/** An instrumented test with no Compose rule: it exists, and it drives no UI. */
const PLAIN_JUNIT_TEST = [
  'package com.gexetr.fixture',
  '',
  'import org.junit.Assert.assertEquals',
  'import org.junit.Test',
  '',
  'class PlainTest {',
  '    @Test',
  '    fun addsNumbers() {',
  '        assertEquals(4, 2 + 2)',
  '    }',
  '}',
  ''
].join('\n')

/**
 * The sensor driven with slots whose verdict is known, including the ones that must not be
 * confused: a slot that is not a product is SKIP, and a slot with a journey is PASS.
 *
 * The sandbox is a run-unique directory under `SCRATCH_DIR`, removed only when every leg passes; a
 * failing run keeps its tree, because the tree is what tells a reader what happened.
 */
export function journeyFixtures() {
  return guard('ui.journey', () => {
    const runRoot = mkdtempSync(path.join(SCRATCH_DIR, 'journey-fixtures-'))

    const slot = (name, { main = true, androidTest = null, unitTest = null } = {}) => {
      const dir = path.join(runRoot, name)
      mkdirSync(dir, { recursive: true })
      if (main) {
        const activity = path.join(dir, 'app', 'src', 'main', 'java', 'com', 'gexetr', 'fixture', 'MainActivity.kt')
        mkdirSync(path.dirname(activity), { recursive: true })
        writeFileSync(activity, 'package com.gexetr.fixture\n\nclass MainActivity\n')
      }
      for (const [source, text, fileName] of [
        ['androidTest', androidTest, 'JourneyTest.kt'],
        ['test', unitTest, 'UnitJourneyTest.kt']
      ]) {
        if (text === null) continue
        const file = path.join(dir, 'app', 'src', source, 'java', 'com', 'gexetr', 'fixture', fileName)
        mkdirSync(path.dirname(file), { recursive: true })
        writeFileSync(file, text)
      }
      return dir
    }

    const rulesOf = (dir) => journeyFindings(dir).map((item) => item.rule)
    const shapeOf = (dir) =>
      journeyFindings(dir).every((item) =>
        ['file', 'line', 'rule', 'message', 'remedy'].every(
          (key) => typeof item[key] === 'string' && item[key] !== ''
        )
      )

    const cases = []

    cases.push([
      'RULE no androidTest journey file FAILs and names the missing path',
      () => {
        const dir = slot('no-android-test')
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.FAIL, `verdict (${verdict.detail})`)
        expectTrue(
          verdict.detail.includes('app/src/androidTest'),
          `the missing path was not named: ${verdict.detail}`
        )
        expectTrue(rulesOf(dir).includes('ui.journey.missing-test'), 'the missing-test rule did not fire')
        expectTrue(shapeOf(dir), 'a finding is missing one of file/line/rule/message/remedy')
      }
    ])

    cases.push([
      'RULE a unit test is not an androidTest journey: the instrumented set is what (a) reads',
      () => {
        const dir = slot('unit-test-only', { unitTest: TWO_SCREEN_JOURNEY })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.FAIL, `verdict (${verdict.detail})`)
        expectTrue(
          rulesOf(dir).includes('ui.journey.missing-test'),
          `a unit test was accepted as the journey: ${verdict.detail}`
        )
      }
    ])

    cases.push([
      'RULE a single-screen test with one interaction FAILs on the screen count',
      () => {
        const dir = slot('single-screen', { androidTest: SINGLE_SCREEN_JOURNEY })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.FAIL, `verdict (${verdict.detail})`)
        expectTrue(
          verdict.detail.includes('ui.journey.single-screen'),
          `the rule was not named: ${verdict.detail}`
        )
        expectTrue(
          verdict.detail.includes('1 interaction(s) across 1 screen(s)'),
          `the measurement was not reported: ${verdict.detail}`
        )
        expectTrue(
          !rulesOf(dir).includes('ui.journey.no-assertion'),
          'the fixture asserts after its tap, so the no-assertion rule must not fire'
        )
      }
    ])

    cases.push([
      'RULE a two-screen journey with four interactions and assertions PASSes',
      () => {
        const dir = slot('two-screen', { androidTest: TWO_SCREEN_JOURNEY })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.PASS, `verdict (${verdict.detail})`)
        expectTrue(
          verdict.detail.includes('4 interaction(s)'),
          `the interaction count was not reported: ${verdict.detail}`
        )
        expectTrue(verdict.detail.includes('2 screen(s)'), `the screen count was not reported: ${verdict.detail}`)
      }
    ])

    cases.push([
      'RULE interactions with no assertion FAIL, and the finding names the acting file',
      () => {
        const dir = slot('no-assertion', { androidTest: NO_ASSERTION_JOURNEY })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.FAIL, `verdict (${verdict.detail})`)
        expectTrue(
          verdict.detail.includes('ui.journey.no-assertion'),
          `the rule was not named: ${verdict.detail}`
        )
        expectTrue(
          !rulesOf(dir).includes('ui.journey.single-screen'),
          'the fixture navigates, so the single-screen rule must not fire'
        )
      }
    ])

    cases.push([
      'RULE a directory with no app/src/main is SKIP, never FAIL',
      () => {
        const dir = slot('no-main', { main: false, androidTest: TWO_SCREEN_JOURNEY })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.SKIP, `verdict (${verdict.detail})`)
        expectTrue(verdict.detail.includes('not a product'), `the reason was not stated: ${verdict.detail}`)
      }
    ])

    cases.push([
      'RULE a compose rule with zero interactions FAILs',
      () => {
        const dir = slot('zero-interactions', { androidTest: ZERO_INTERACTION_JOURNEY })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.FAIL, `verdict (${verdict.detail})`)
        expectTrue(
          verdict.detail.includes('0 interaction(s)'),
          `the zero count was not reported: ${verdict.detail}`
        )
      }
    ])

    cases.push([
      'RULE an androidTest file with no Compose rule FAILs and names the rule',
      () => {
        const dir = slot('no-compose-rule', { androidTest: PLAIN_JUNIT_TEST })
        const verdict = checkJourney(dir)
        expectEqual(verdict.verdict, VERDICT.FAIL, `verdict (${verdict.detail})`)
        expectTrue(
          verdict.detail.includes('ui.journey.no-compose-rule'),
          `the rule was not named: ${verdict.detail}`
        )
      }
    ])

    cases.push([
      'RULE no slot directory is SKIP',
      () => {
        expectEqual(checkJourney().verdict, VERDICT.SKIP, 'no argument')
        expectEqual(checkJourney('   ').verdict, VERDICT.SKIP, 'a blank directory')
      }
    ])

    const result = runFixtures('ui.journey', cases)
    if (result.verdict === VERDICT.PASS) rmSync(runRoot, { recursive: true, force: true })
    return result
  })
}
