// The agent skill layer, made checkable.
//
// Two measured defects, one shape: a file that exists and says nothing.
//
//   * `.cursor/skills/play-compliance/SKILL.md` was 2 bytes. A skill is selected by the `description`
//     in its frontmatter, so an empty file is a skill no agent ever picks up: the Play compliance
//     pass was silently disabled while the file sat in the tree looking present.
//   * The vendored `.cursor/skills/vendor/**/SKILL.md` files declare licences in their frontmatter,
//     and one vendored tree shipped `license: Complete terms in LICENSE.txt` while no LICENSE file
//     existed in it. A licence declaration with no licence on disk is a provenance claim about nothing.
//
// The skill format facts encoded here are the ones the Dark Factory has on record (harness/agent-team-plan.md
// § 2.1): frontmatter carries `name` and `description`, the `name` identifies the skill and is the
// directory it lives in, and a skill with no `description` is unlikely to be auto-selected. That last
// clause is why an empty file is a *failure* and not a style note: the skill is not merely thin, it is
// unreachable.
//
// Three roots are read, and they are not equivalent:
//
//   * `.cursor/skills` and `.agents/skills` are the Dark Factory's own committed catalogue; a missing one
//     is a FAIL, because the skills it should hold vanished silently.
//   * `~/.cursor/skills-cursor` belongs to the user's machine. It is read when it exists and reported
//     as absent otherwise - another machine may not have it, and that is not a defect in this repo.
//
// What this module refuses to claim: it can prove a skill document is well-formed, addressable and
// not empty. It cannot prove the instructions inside are correct, that an agent will follow them, or
// that a skill is any good. The licence leg proves a declared licence file exists somewhere at or
// above the skill; it cannot prove the text is the right licence.
//
// It only reads the filesystem. It never writes and never spawns a process, so it holds the core's
// contract (scripts/core/lib.mjs) without an exception.
import { existsSync, readFileSync, readdirSync } from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { expectEqual, expectTrue, fail, guard, pass, ROOT, runFixtures, unverified } from './lib.mjs'

/** The shortest description that reads as a sentence rather than a label. */
export const MIN_DESCRIPTION = 20

/** The shortest body that is something to read rather than an empty shell. */
export const MIN_BODY = 20

/** The file name a skill document has. */
export const SKILL_FILE = 'SKILL.md'

/**
 * The three skill roots, in report order.
 *
 * `required` is the distinction the check turns on: a repo root that is missing has lost its skills,
 * while the user's catalogue is optional by nature.
 *
 * @returns {{ rel: string, dir: string, required: boolean }[]}
 */
export function skillRoots() {
  return [
    { rel: '.cursor/skills', dir: path.join(ROOT, '.cursor', 'skills'), required: true },
    { rel: '.agents/skills', dir: path.join(ROOT, '.agents', 'skills'), required: true },
    { rel: '~/.cursor/skills-cursor', dir: path.join(os.homedir(), '.cursor', 'skills-cursor'), required: false }
  ]
}

/**
 * Strips one matching pair of surrounding quotes, or returns the value unchanged.
 *
 * A pair rather than two independent edges: `"don't"` must lose its double quotes and keep the
 * apostrophe, which a `^["']|["']$` replacement cannot promise.
 */
function unquote(value) {
  const match = /^(["'])([\s\S]*)\1$/.exec(value)
  return match ? match[2] : value
}

/**
 * Parses the YAML frontmatter block of a `SKILL.md`.
 *
 * Deliberately minimal: only the flat `key: value` scalars the skill format uses, with the two forms
 * the real catalogue actually contains - a quoted one-line value, and a folded or literal block
 * (`description: >-` followed by indented lines). A general YAML parser would be a dependency for
 * this, and nothing here needs nesting or lists.
 *
 * Returns `{ error, line }` when the block is absent or unclosed rather than `null`, because the two
 * failures deserve different sentences: "never starts" is a different fix from "never closes".
 *
 * @param {string} text the file's contents
 * @returns {{ fields: Record<string, string>, fieldLines: Record<string, number>, closingLine: number, body: string } | { error: string, line: number }}
 */
export function parseSkillDocument(text) {
  const lines = String(text ?? '')
    .replace(/^\uFEFF/, '')
    .split(/\r?\n/)
  if (lines.length === 0 || lines[0].trim() !== '---') {
    return { error: "the file does not start with a '---' frontmatter line", line: 1 }
  }
  const end = lines.findIndex((line, index) => index > 0 && line.trim() === '---')
  if (end === -1) {
    return { error: "the frontmatter block opened at line 1 is never closed by a second '---' line", line: 1 }
  }
  const fields = {}
  const fieldLines = {}
  for (let index = 1; index < end; index += 1) {
    const match = /^([A-Za-z_][A-Za-z0-9_-]*)\s*:\s*(.*)$/.exec(lines[index])
    if (!match) continue
    const key = match[1]
    let value = match[2].trim()
    const startLine = index + 1
    // A block indicator (`>-`, `|`, `|+`) or an empty value continues on the indented lines below.
    // Anything else is a one-line scalar, which is how `name:` is written in every real skill.
    if (/^[>|][-+]?$/.test(value) || value === '') {
      const block = []
      let cursor = index + 1
      while (cursor < end && (lines[cursor].trim() === '' || /^\s/.test(lines[cursor]))) {
        block.push(lines[cursor].trim())
        cursor += 1
      }
      index = cursor - 1
      value = block.join(value.startsWith('|') ? '\n' : ' ').trim()
    }
    fields[key] = unquote(value).trim()
    fieldLines[key] = startLine
  }
  return { fields, fieldLines, closingLine: end + 1, body: lines.slice(end + 1).join('\n') }
}

/** The name of the directory holding a file, for paths in either separator convention. */
function parentDirectoryName(file) {
  const parts = String(file).split(/[\\/]+/).filter(Boolean)
  return parts.length >= 2 ? parts[parts.length - 2] : ''
}

/**
 * Hygiene problems in a set of skill documents, as sentences. `skills` is `[{ path, text }]`.
 *
 * Pure: no filesystem, no environment, so the fixtures below can drive every rule with a synthetic
 * document whose verdict is known. Each problem is prefixed `path:line:` so a reader can go straight
 * to the line that needs the fix.
 *
 * The five rules, and why each is a failure rather than a note:
 *
 *   1. frontmatter present and closed - without it there is no `name` and no `description`, so the
 *      skill is attached to nothing;
 *   2. a non-empty `name` and a `description` that is a real sentence (>= MIN_DESCRIPTION) - the
 *      description is the text a loader matches against, and a missing one means the skill is
 *      unlikely to be selected automatically;
 *   3. a body of at least MIN_BODY non-whitespace characters - the "2-byte file" shape, which is how
 *      a whole compliance pass was disabled while the file looked present;
 *   4. `name` equals the parent directory name - the name is the skill's address, and a document
 *      copied into the wrong folder is addressed to somewhere it is not;
 *   5. no duplicate `name` across the list - two skills with one name are one skill with two bodies,
 *      and whichever the loader picks is not the one a reader assumes.
 *
 * @param {{ path: string, text: string }[]} skills
 * @returns {string[]}
 */
export function skillHygieneProblems(skills) {
  const problems = []
  const seenNames = new Map()
  for (const { path: file, text } of skills) {
    const doc = parseSkillDocument(text)
    if (doc.error) {
      problems.push(`${file}:${doc.line}: ${doc.error}, so nothing about this skill reaches an agent`)
      continue
    }
    const { fields, fieldLines, closingLine, body } = doc
    const name = (fields.name || '').trim()
    const description = (fields.description || '').trim()
    const nameLine = fieldLines.name ?? 1
    const descriptionLine = fieldLines.description ?? 1

    if (!name) {
      problems.push(
        `${file}:${nameLine}: the frontmatter declares ${'name' in fields ? "an empty 'name'" : "no 'name'"}, ` +
          'so the skill has no address a loader or a reader can refer to it by'
      )
    }
    if (!description) {
      problems.push(
        `${file}:${descriptionLine}: the frontmatter declares ` +
          `${'description' in fields ? "an empty 'description'" : "no 'description'"}, ` +
          'so there is nothing to match on and the skill is unlikely to be selected automatically'
      )
    } else if (description.length < MIN_DESCRIPTION) {
      problems.push(
        `${file}:${descriptionLine}: the description is ${description.length} character(s), shorter than the ` +
          `${MIN_DESCRIPTION} a real sentence needs - a label is not a description a loader can choose on`
      )
    }

    const bodyChars = body.replace(/\s/g, '').length
    if (bodyChars < MIN_BODY) {
      problems.push(
        `${file}:${closingLine + 1}: the body after the frontmatter holds ${bodyChars} non-whitespace ` +
          `character(s), fewer than the ${MIN_BODY} that make the skill something to read - the file is ` +
          'effectively empty, which is how a whole pass gets silently disabled'
      )
    }

    if (name) {
      const directory = parentDirectoryName(file)
      if (directory && name !== directory) {
        problems.push(
          `${file}:${nameLine}: the frontmatter name '${name}' does not match its directory '${directory}' - ` +
            'the name is the address, and this document is addressed to somewhere it is not'
        )
      }
      const key = name.toLowerCase()
      const first = seenNames.get(key)
      if (first) {
        problems.push(
          `${file}:${nameLine}: the skill name '${name}' duplicates the one declared at ${first.path}:${first.line} ` +
            '- two skills with one name are one skill with two bodies, and the loader picks one of them'
        )
      } else {
        seenNames.set(key, { path: file, line: nameLine })
      }
    }
  }
  return problems
}

/**
 * The licence file a skill's frontmatter declares, with the line it was declared on, or `null`.
 *
 * Only a file name is extracted: `license: Complete terms in LICENSE.txt` names `LICENSE.txt`, while
 * an SPDX identifier or a URL names no file and is deliberately not judged here.
 */
function declaredLicenceFile(text) {
  const doc = parseSkillDocument(text)
  if (doc.error) return null
  const key = 'license' in doc.fields ? 'license' : 'licence' in doc.fields ? 'licence' : null
  if (!key) return null
  const match = /(LICEN[CS]E(?:\.[A-Za-z0-9]+)?)/i.exec(doc.fields[key])
  if (!match) return null
  return { file: match[1], line: doc.fieldLines[key] ?? 1 }
}

/**
 * Problems with licence declarations that name a file, as sentences.
 *
 * This is the second motivating defect, and it is deliberately *not* one of the five pure rules: a
 * licence declaration is only checkable against a filesystem, so it lives here with the existence
 * predicate injected instead of inside `skillHygieneProblems`.
 *
 * Each skill must be `{ path, text, dir, root, rootRel }`: the directory the document lives in, and
 * the root of the catalogue it belongs to. The declared file may sit beside the skill or at any
 * directory above it up to that root - the vendored `android-official` set declares one licence for
 * ten skills, and requiring a copy per skill would be ten copies to keep in sync.
 *
 * @param {{ path: string, text: string, dir?: string, root?: string, rootRel?: string }[]} skills
 * @param {(file: string) => boolean} exists injected so a fixture can prove the leg can fail
 * @returns {string[]}
 */
export function licenceDeclarationProblems(skills, exists = existsSync) {
  const problems = []
  for (const skill of skills) {
    if (!skill.dir || !skill.root) continue
    const declared = declaredLicenceFile(skill.text)
    if (!declared) continue
    let dir = skill.dir
    let found = false
    for (;;) {
      if (exists(path.join(dir, declared.file))) {
        found = true
        break
      }
      const parent = path.dirname(dir)
      if (parent === dir || path.relative(skill.root, parent).startsWith('..')) break
      dir = parent
    }
    if (!found) {
      problems.push(
        `${skill.path}:${declared.line}: the frontmatter declares '${declared.file}', but no such file exists ` +
          `beside the skill or in any directory above it up to ${skill.rootRel ?? skill.root}`
      )
    }
  }
  return problems
}

/** Every `SKILL.md` under `dir`, recursively, sorted for a deterministic report. */
function walkSkillFiles(dir, acc = []) {
  let entries
  try {
    entries = readdirSync(dir, { withFileTypes: true })
  } catch {
    return acc
  }
  for (const entry of entries) {
    const full = path.join(dir, entry.name)
    if (entry.isDirectory()) walkSkillFiles(full, acc)
    else if (entry.isFile() && entry.name === SKILL_FILE) acc.push(full)
  }
  return acc.sort()
}

/**
 * Every skill document in the three roots, read as text, with where each one came from.
 *
 * Paths are reported as `<root>/<relative-to-root>` in `/` separators: repo-relative for the two
 * Dark Factory roots, and `~/.cursor/skills-cursor/...` for the user's catalogue, which has no repo
 * relative form and whose absolute path would only be noise on a machine that is not this one.
 *
 * @returns {{ skills: { path: string, text: string, dir: string, root: string, rootRel: string }[], roots: { rel: string, exists: boolean, count: number, required: boolean }[] }}
 */
export function readSkillDocuments() {
  const skills = []
  const roots = []
  for (const root of skillRoots()) {
    const exists = existsSync(root.dir)
    if (!exists) {
      roots.push({ rel: root.rel, exists: false, count: 0, required: root.required })
      continue
    }
    const files = walkSkillFiles(root.dir)
    for (const file of files) {
      const rel = path.relative(root.dir, file).split(path.sep).join('/')
      skills.push({
        path: `${root.rel}/${rel}`,
        text: readFileSync(file, 'utf8'),
        dir: path.dirname(file),
        root: root.dir,
        rootRel: root.rel
      })
    }
    roots.push({ rel: root.rel, exists: true, count: files.length, required: root.required })
  }
  return { skills, roots }
}

/**
 * The skill layer's verdict: `harness.skills`.
 *
 * A missing repo root or an empty one is a problem - skills vanishing is exactly the silent failure
 * this check exists for - while the user's catalogue is reported as absent and not failed. Nothing
 * read at all is `UNVERIFIED`, never `PASS`: a tree with no skills is not evidence that every skill
 * is clean.
 */
export function checkSkills() {
  return guard('harness.skills', () => {
    const { skills, roots } = readSkillDocuments()
    const problems = []
    for (const root of roots) {
      if (!root.exists) {
        if (root.required) problems.push(`${root.rel} does not exist, so the skills it should hold were not read`)
        continue
      }
      if (root.count === 0) {
        problems.push(`${root.rel} exists but holds no ${SKILL_FILE}, which is not the same as every skill there being clean`)
      }
    }
    problems.push(...skillHygieneProblems(skills))
    // The user catalogue is not the Dark Factory's to fix: a licence declaration there is read for
    // hygiene but not failed for a file the Dark Factory cannot commit.
    problems.push(...licenceDeclarationProblems(skills.filter((skill) => !skill.rootRel.startsWith('~'))))
    if (problems.length > 0) return fail('harness.skills', problems.join('; '))
    if (skills.length === 0) {
      return unverified('harness.skills', 'no SKILL.md was read from any skill root, so nothing was measured')
    }
    const counts = roots.map((root) => `${root.rel} ${root.exists ? root.count : 'absent'}`).join(', ')
    return pass('harness.skills', `${skills.length} skill(s) read (${counts})`)
  })
}

/** A well-formed skill document, with everything a fixture below can break. */
function validSkill({
  name = 'demo',
  description = 'Use this skill when the demo needs a real description.',
  body = '# Demo\n\nA body long enough to be read by an agent.\n'
} = {}) {
  return `---\nname: ${name}\ndescription: ${description}\n---\n\n${body}`
}

const DEMO = '.cursor/skills/demo/SKILL.md'

/**
 * The fixture suite: every rule driven with a document whose verdict is known, plus the real tree.
 *
 * The real-tree legs are the ones that document the known defect. `.cursor/skills/play-compliance`
 * was a 2-byte file, which is exactly the shape leg 2 drives synthetically: the leg below feeds its
 * real path with the empty text and requires the problem to name it, while the next leg reads the
 * file as it stands and must be clean. The pair is the transition in one suite: an emptied file turns
 * the second leg red, and a restored file turns it green - which is what the working tree currently
 * holds, while the committed HEAD version is still empty.
 *
 * @returns {{ id: string, verdict: string, detail: string }}
 */
export function skillsFixtures() {
  const cases = [
    ['a skill with frontmatter, a matching name, a sentence description and a body has no problems', () => {
      expectEqual(skillHygieneProblems([{ path: DEMO, text: validSkill() }]), [], 'problems')
    }],
    ['a 2-byte empty skill fails, and the problem names the file', () => {
      // The exact shape of the defect: two bytes, no frontmatter, nothing to select on.
      const problems = skillHygieneProblems([{ path: '.cursor/skills/empty/SKILL.md', text: '\n\n' }])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].startsWith('.cursor/skills/empty/SKILL.md:1:'), `the problem does not name the file: ${problems[0]}`)
    }],
    ['a skill with no description fails', () => {
      const text = '---\nname: demo\n---\n\nA body long enough to be read by an agent.\n'
      const problems = skillHygieneProblems([{ path: DEMO, text }])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].includes("no 'description'"), `the sentence does not name the missing key: ${problems[0]}`)
    }],
    ['a description shorter than 20 characters fails', () => {
      const problems = skillHygieneProblems([{ path: DEMO, text: validSkill({ description: 'Too short.' }) }])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].includes('shorter than'), `the sentence does not name the length rule: ${problems[0]}`)
    }],
    ['a name that does not match its directory fails, naming both', () => {
      const problems = skillHygieneProblems([{ path: '.cursor/skills/alpha/SKILL.md', text: validSkill({ name: 'beta' }) }])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].includes("'beta'") && problems[0].includes("'alpha'"), `the sentence does not name both: ${problems[0]}`)
    }],
    ['two skills with the same name fail, and the second names the first', () => {
      // Both directories are named `demo`, so the name/directory rule is satisfied and the only
      // problem left is the duplication - the fixture isolates one rule instead of firing three.
      const problems = skillHygieneProblems([
        { path: '.cursor/skills/demo/SKILL.md', text: validSkill({ name: 'demo' }) },
        { path: '.agents/skills/demo/SKILL.md', text: validSkill({ name: 'demo' }) }
      ])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].includes('.cursor/skills/demo/SKILL.md'), `the duplicate does not name the first: ${problems[0]}`)
    }],
    ['a frontmatter block that is never closed fails', () => {
      const problems = skillHygieneProblems([{ path: DEMO, text: '---\nname: demo\ndescription: A description long enough.\n\nA body.\n' }])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].includes('never closed'), `the sentence does not name the cause: ${problems[0]}`)
    }],
    ['a body of fewer than 20 non-whitespace characters fails', () => {
      const problems = skillHygieneProblems([{ path: DEMO, text: validSkill({ body: 'Hi.\n' }) }])
      expectTrue(problems.length === 1, `expected one problem, got ${problems.length}`)
      expectTrue(problems[0].includes('effectively empty'), `the sentence does not name the shape: ${problems[0]}`)
    }],
    ['a folded block description is read as its text, not as the >- indicator', () => {
      // The form 21 of the user catalogue's skills use; reading it as `>-` would fail them all.
      const text = '---\nname: demo\ndescription: >-\n  Audit a slot against the policy floor\n  before it is marked ready.\n---\n\nA body long enough to be read by an agent.\n'
      expectEqual(skillHygieneProblems([{ path: DEMO, text }]), [], 'problems')
    }],
    ['a quoted description is unquoted before it is measured', () => {
      const text = '---\nname: demo\ndescription: "A quoted description that is definitely long enough."\n---\n\nA body long enough to be read by an agent.\n'
      expectEqual(skillHygieneProblems([{ path: DEMO, text }]), [], 'problems')
    }],
    ['a declared licence that exists above the skill has no problem', () => {
      const problems = licenceDeclarationProblems(
        [{
          path: '.agents/skills/vendored/demo/SKILL.md',
          text: '---\nname: demo\ndescription: A description long enough.\nlicense: Complete terms in LICENSE.txt\n---\n\nA body long enough to read.\n',
          dir: '.agents/skills/vendored/demo',
          root: '.agents/skills',
          rootRel: '.agents/skills'
        }],
        (file) => /vendored[\\/]LICENSE\.txt$/.test(file)
      )
      expectEqual(problems, [], 'problems')
    }],
    ['a declared licence that exists nowhere is reported by name', () => {
      const problems = licenceDeclarationProblems(
        [{
          path: '.agents/skills/vendored/demo/SKILL.md',
          text: '---\nname: demo\ndescription: A description long enough.\nlicense: Complete terms in LICENSE.txt\n---\n\nA body long enough to read.\n',
          dir: '.agents/skills/vendored/demo',
          root: '.agents/skills',
          rootRel: '.agents/skills'
        }],
        () => false
      )
      expectEqual(problems.length, 1, 'problem count')
      expectTrue(problems[0].includes('LICENSE.txt'), `the sentence does not name the file: ${problems[0]}`)
    }],
    ['the real tree is read from the roots that exist', () => {
      const { skills } = readSkillDocuments()
      expectTrue(skills.length > 0, 'at least one skill was read')
    }],
    ['the known 2-byte play-compliance skill fails by name - the defect that silently disabled the Play compliance pass', () => {
      const play = readSkillDocuments().skills.find((skill) => /(^|\/)play-compliance\/SKILL\.md$/.test(skill.path))
      expectTrue(Boolean(play), 'play-compliance is in the real tree')
      const problems = skillHygieneProblems([{ path: play.path, text: '\n\n' }])
      expectTrue(
        problems.some((problem) => problem.startsWith(`${play.path}:`)),
        `the empty file was not reported by name: ${problems.join(' | ')}`
      )
    }],
    ['play-compliance is restored, so this leg passes - it fails again if the file is emptied', () => {
      const play = readSkillDocuments().skills.find((skill) => /(^|\/)play-compliance\/SKILL\.md$/.test(skill.path))
      expectTrue(Boolean(play), 'play-compliance is in the real tree')
      expectEqual(skillHygieneProblems([play]), [], 'problems for the real play-compliance file')
    }],
    ['every licence declaration in the Dark Factory tree resolves', () => {
      const { skills } = readSkillDocuments()
      const problems = licenceDeclarationProblems(skills.filter((skill) => !skill.rootRel.startsWith('~')))
      expectEqual(problems, [], 'licence problems')
    }]
  ]
  return runFixtures('skills.fixtures', cases)
}
