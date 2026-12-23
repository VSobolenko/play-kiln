// App Store Optimisation, as a sensor: the listing copy a user actually reads is measured against
// the rules Play enforces, instead of being trusted to a playbook nobody runs.
//
// Why this exists. The ASO rules live in prose and a working document
// (`apps/2026-10-26-barstock/docs/aso/aso-playbook.md`), and nothing read them. A listing could
// therefore ship an over-long title, a TODO description, a banned token or a Russian field that was
// never written while every gate stayed green: `pack.listing` only measures the three character
// caps, and it is UNVERIFIED for a slot whose `store/listing.json` does not exist yet. The pack's
// markdown half (`store/listing.md`) had no reader at all.
//
// The two halves of this module:
//   * `listingProblems` is a pure function over a listing value, so a rule can be driven with a
//     synthetic input whose verdict is known (`asoFixtures`);
//   * `checkAso` walks `apps/*` and turns those problems into PASS/FAIL rows with file paths.
//
// What it refuses to claim: it reads text, never Play and never the pixels. It cannot say a listing
// converts, that a name is free of trademark conflict, or that the copy describes the shipped APK.
// It can say the copy is inside every measured limit, bilingual, free of placeholder and
// early-release language, and that the title is the one the naming contract recorded.
//
// Rules encoded: `.cursor/rules/app-naming.mdc` § "Play's actual rules" (title cap, full-width
// counting, emoji, ALL CAPS, ranking/price text) and `.cursor/rules/store-copy.mdc` (finished-product
// tone). Limits are read from `scripts/lib/play-assets.json` through `playAssets`, never restated.
import { existsSync, readFileSync, readdirSync } from 'node:fs'
import path from 'node:path'
import { explicitScheme, hostOf, isPlaceholderHost } from './assets.mjs'
import {
  expectEqual,
  expectTrue,
  fail,
  guard,
  pass,
  playAssets,
  ROOT,
  runFixtures
} from './lib.mjs'

/** Slot-relative, POSIX-shaped path, for a message a human reads. */
const rel = (file) => path.relative(ROOT, file).split(path.sep).join('/')

const readText = (file) => readFileSync(file, 'utf8').replace(/^\uFEFF/, '')

/**
 * Play counts characters, not UTF-16 units, and full-width characters count the same as half-width
 * ones (Metadata policy, quoted in `docs/research/2026-10-01-play-title-policy-and-aso.md:13`).
 * Iterating the string gives code points, which is the console's own count.
 */
export const charCount = (text) => [...text].length

/** The promotional, ranking and price terms Play forbids in a title. */
export const TITLE_PROMO_TERMS = Object.freeze(['#1', 'no.1', 'top', 'best', 'free', '$', '10% off'])

/**
 * A character that is a symbol rather than a letter, digit, space or ordinary title punctuation.
 * Play's Metadata policy bans emoji and emoticons in the title
 * (`docs/research/2026-10-01-play-title-policy-and-aso.md:20-27`); the punctuation a real title
 * uses (`:`, `-`, `&`, `.`, `'`, `,`, `!`, `?`, `(`, `)`, `/`, `+`) is allowed.
 */
const TITLE_PUNCTUATION = new Set(Array.from(': -&.,\'"!?()/+_|'))

export function symbolCharsIn(title) {
  return [...title].filter((char) => {
    if (/[\p{L}\p{N}\s]/u.test(char)) return false
    return !TITLE_PUNCTUATION.has(char)
  })
}

/**
 * The ALL-CAPS words of a title that are not the brand, matched case-sensitively against the title
 * as written so `BarStock` (mixed case) is never a hit and `BARSTOCK` is judged like any other shout.
 *
 * `brand` is the slot's own brand, derived per slot by the caller (`brandOf`): there is no Dark Factory
 * default, because a constant would exempt one slot's brand from every other slot's check. A
 * multi-word brand (`Plinth AI`) exempts each of its words, so the `AI` in its own name is not a
 * shout while a stray `AI` in a title that never declared it still is.
 */
export function allCapsWordsIn(title, brand) {
  const words = title.match(/\p{L}{2,}/gu) || []
  const exempt = new Set(
    (typeof brand === 'string' ? brand : '')
      .split(/\s+/)
      .map((token) => token.toLowerCase())
      .filter(Boolean)
  )
  return words.filter(
    (word) =>
      word === word.toUpperCase() &&
      word !== word.toLowerCase() &&
      !exempt.has(word.toLowerCase())
  )
}

/** The placeholder vocabulary: a value that is not copy yet. */
const PLACEHOLDER_PATTERNS = Object.freeze([
  /^(?:tbd|todo|n\/a|none|unknown|placeholder)$/i,
  /\btodo\b/i,
  /lorem/i,
  /example\.com/i,
  /<[^<>]+>/
])

export function isPlaceholderText(value) {
  if (typeof value !== 'string') return false
  const trimmed = value.trim()
  if (!trimmed) return true
  return PLACEHOLDER_PATTERNS.some((pattern) => pattern.test(trimmed))
}

/**
 * The unfinished-product tone the Dark Factory bans, matched as phrases (case-insensitive) plus `wip` as
 * a word-bounded token so it cannot fire inside an unrelated word. Mirrors `STORE_COPY_TONE_BANS` in
 * `scripts/store/model.py:233-243`; a "soon" is only a problem when it promises a future feature,
 * which is why it is matched with its neighbours rather than alone.
 */
const TONE_BANS = Object.freeze([
  'first release',
  'initial release',
  'первый выпуск',
  'первый релиз',
  'coming soon',
  'still in development',
  'under development',
  'we will add',
  'скоро добав',
  'в разработке'
])

const FUTURE_PROMISE = /\bsoon\b|\bwill be added\b|\bwill add\b|скоро/iu

/**
 * The unfinished-product phrase ``text`` uses, or ``null`` when it reads as a finished product.
 *
 * ``as soon as`` is the one use of "soon" that promises nothing about the app, so it is removed
 * before the future-promise match; every other "soon" is a promise of a feature the user cannot use
 * today, which is exactly what `.cursor/rules/store-copy.mdc` bans.
 */
export function toneProblemIn(text) {
  if (!text) return null
  const lowered = text.toLowerCase()
  for (const phrase of TONE_BANS) if (lowered.includes(phrase)) return phrase
  if (/(?<!\w)wip(?!\w)/i.test(text)) return 'wip'
  const withoutIdiom = text.replace(/as soon as/giu, ' ')
  const match = FUTURE_PROMISE.exec(withoutIdiom)
  return match ? match[0].trim().toLowerCase() : null
}

/** A value shortened for a message, so a whole 4000-character description is not pasted into a FAIL. */
function clip(value, max = 60) {
  const oneLine = String(value).replace(/\s+/gu, ' ').trim()
  return oneLine.length > max ? `${oneLine.slice(0, max - 1)}…` : oneLine
}

/** The canonical store locale for a tag a listing wrote, so `en` and `en-US` are one locale. */
function canonicalLocale(tag) {
  const lower = tag.toLowerCase()
  if (lower === 'en' || lower === 'en-us') return 'en-US'
  if (lower === 'ru' || lower === 'ru-ru') return 'ru-RU'
  return tag
}

/**
 * Reads the copy out of `store/listing.md`, the human-readable half of the pack.
 *
 * The format is markdown headings: an optional `## <locale>` section, then a field heading
 * (`Title` / `App name`, `Short description`, `Full description`) whose body is the copy up to the
 * next heading. A file with no locale heading (barstock's stub) is read as the default locale, which
 * is honest: the copy it holds would be what the default listing showed.
 *
 * It reads copy only. `contactEmail` and `privacyPolicyUrl` are prose in these files, never a
 * machine field, so the URL checks in `listingProblems` are simply not applied to a markdown
 * listing rather than being guessed out of a sentence.
 */
export function parseListingMarkdown(text) {
  const locales = {}
  let locale = 'en-US'
  let field = null
  let buffer = []
  const flush = () => {
    if (field && buffer.length > 0) {
      const value = buffer.join('\n').trim()
      if (value) {
        locales[locale] ??= {}
        if (!locales[locale][field]) locales[locale][field] = value
      }
    }
    field = null
    buffer = []
  }
  for (const line of String(text).split(/\r?\n/)) {
    const heading = /^(#{1,4})\s+(.*\S)\s*$/.exec(line)
    if (heading) {
      const label = heading[2].trim()
      const localeTag = /^([a-z]{2}(?:-[A-Za-z]{2})?)$/.exec(label)
      if (localeTag && heading[1].length <= 3) {
        flush()
        locale = canonicalLocale(localeTag[1])
        continue
      }
      flush()
      if (/^(?:title|app name)\b/iu.test(label)) field = 'title'
      else if (/^short description\b/iu.test(label)) field = 'shortDescription'
      else if (/^full description\b/iu.test(label)) field = 'fullDescription'
      continue
    }
    if (field) buffer.push(line)
  }
  flush()
  return { locales }
}

/**
 * One shape for both listing inputs: a locale map of the three capped fields, plus the two URL-ish
 * fields when the input declares them.
 *
 * A parsed `store/listing.json` and `{ text: <listing.md> }` are the same thing to every rule below,
 * which is what lets one fixture set drive both. Field aliases follow `scripts/store/model.py`'s
 * reader (`name`, `short_description`, `full_description`), because two readers of one file must
 * agree on what its fields are called.
 */
export function normalizeListing(listing) {
  if (listing && typeof listing === 'object' && typeof listing.text === 'string') {
    return parseListingMarkdown(listing.text)
  }
  if (!listing || typeof listing !== 'object') {
    throw new Error(`a listing must be an object or { text }, found ${listing === null ? 'null' : typeof listing}`)
  }
  const locales = {}
  const raw = listing.locales && typeof listing.locales === 'object' ? listing.locales : {}
  for (const [tag, value] of Object.entries(raw)) {
    if (!value || typeof value !== 'object') continue
    const locale = canonicalLocale(tag)
    locales[locale] ??= {}
    const fields = {
      title: value.title ?? value.name,
      shortDescription: value.shortDescription ?? value.short_description,
      fullDescription: value.fullDescription ?? value.full_description
    }
    for (const [field, text] of Object.entries(fields)) {
      if (typeof text === 'string' && text.trim()) locales[locale][field] = text
    }
  }
  const result = { locales }
  if (typeof listing.contactEmail === 'string') result.contactEmail = listing.contactEmail
  if (typeof listing.privacyPolicyUrl === 'string') result.privacyPolicyUrl = listing.privacyPolicyUrl
  if (typeof listing.defaultLocale === 'string') result.defaultLocale = listing.defaultLocale
  return result
}

/**
 * Every measurable problem in one listing, as sentences a slot owner can act on.
 *
 * Pure: it reads the value it is given, nothing else. Empty when the listing is clean, and the
 * sentences are the findings, so a caller decides whether they are a FAIL row or a printed note.
 *
 * The rules, and where each one comes from:
 *
 *   a. title over 30 per locale, counted in code points (`docs/app-naming.md`, Play Metadata policy);
 *   b. short description over 80, full description over 4000 (the same limits, from
 *      `scripts/lib/play-assets.json` via `playAssets`);
 *   c. a missing required field, or a TODO/placeholder value, in a user-visible field;
 *   d. title tokens Play bans: an emoji or symbol, an ALL-CAPS word that is not the brand, and
 *      ranking / price / promotional text (`.cursor/rules/app-naming.mdc` § 1.2). Another app's
 *      name is NOT checked: impersonation is a judgement about a whole title, not a token match.
 *      The exempt brand arrives as `options.brand`, derived per slot by `brandOf`; with no brand
 *      declared, every ALL-CAPS word is judged.
 *   e. early / unfinished tone in the two descriptions (`.cursor/rules/store-copy.mdc`);
 *   f. a locale the Dark Factory requires with no copy at all (en-US default, ru-RU additional);
 *   g. `contactEmail` that is not the developer account's address, and `privacyPolicyUrl` on a
 *      reserved host or off https, each only when the field exists;
 *   h. a title that differs from the one `naming.json` recorded, both values reported.
 */
export function listingProblems(listing, options = {}) {
  const limits = playAssets().listing
  const required = Array.isArray(options.locales) && options.locales.length > 0
    ? options.locales.map(canonicalLocale)
    : ['en-US', 'ru-RU']
  const normalized = normalizeListing(listing)
  const problems = []

  for (const locale of required) {
    const copy = normalized.locales[locale]
    if (!copy || !(copy.title || copy.shortDescription || copy.fullDescription)) {
      problems.push(`${locale}: no listing copy at all${locale === 'ru-RU' ? ' (ru is required by the born-multilingual rule)' : ''}`)
      continue
    }
    const title = copy.title || ''
    const short = copy.shortDescription || ''
    const full = copy.fullDescription || ''

    for (const [field, value, limit] of [
      ['title', title, limits.title],
      ['shortDescription', short, limits.shortDescription],
      ['fullDescription', full, limits.fullDescription]
    ]) {
      if (!value.trim()) {
        problems.push(`${locale} ${field}: required and empty`)
        continue
      }
      const length = charCount(value)
      if (length > limit) problems.push(`${locale} ${field}: ${length} characters over ${limit}`)
      if (isPlaceholderText(value)) {
        problems.push(`${locale} ${field}: placeholder text, not copy (${clip(value)})`)
      }
    }

    if (title) {
      const symbols = symbolCharsIn(title)
      if (symbols.length > 0) {
        problems.push(`${locale} title: carries symbol(s) Play's Metadata policy bans, e.g. ${symbols.map((s) => `"${s}"`).join(' ')} (${clip(title)})`)
      }
      const caps = allCapsWordsIn(title, options.brand)
      if (caps.length > 0) {
        const exempt = typeof options.brand === 'string' && options.brand.trim()
          ? `the brand ${options.brand.trim()}${options.brandInferred ? ' (inferred from the listing title: no naming.json recorded it)' : ''}`
          : 'the brand (none declared for this slot)'
        problems.push(`${locale} title: ALL CAPS word(s) that are not ${exempt}: ${caps.map((w) => `"${w}"`).join(', ')} (${clip(title)})`)
      }
      const lower = title.toLowerCase()
      const promos = TITLE_PROMO_TERMS.filter((term) => {
        if (/^[a-z0-9$%# ]+$/.test(term)) {
          const escaped = term.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
          return new RegExp(`(?<![\\p{L}\\p{N}])${escaped}(?![\\p{L}\\p{N}])`, 'u').test(lower)
        }
        return lower.includes(term)
      })
      if (promos.length > 0) {
        problems.push(`${locale} title: promotional or ranking text Play forbids: ${promos.map((t) => `"${t}"`).join(', ')} (${clip(title)})`)
      }
    }

    for (const [field, value] of [['shortDescription', short], ['fullDescription', full]]) {
      const hit = toneProblemIn(value)
      if (hit) {
        problems.push(`${locale} ${field}: unfinished-product tone "${hit}"; describe what the user can do now (.cursor/rules/store-copy.mdc)`)
      }
    }
  }

  if (normalized.contactEmail !== undefined && normalized.contactEmail.trim() !== playAssets().contactEmail) {
    problems.push(`contactEmail: "${normalized.contactEmail}" is not the developer account's address ${playAssets().contactEmail}`)
  }

  const url = normalized.privacyPolicyUrl
  if (url !== undefined) {
    if (!url.trim()) {
      problems.push('privacyPolicyUrl: declared but empty; publish one with `node scripts/publish-privacy.mjs --slot <slug>`')
    } else if (explicitScheme(url) !== 'https:') {
      problems.push(`privacyPolicyUrl: ${url} is not https`)
    } else {
      const host = hostOf(url)
      if (!host) problems.push(`privacyPolicyUrl: ${url} has no usable host`)
      else if (isPlaceholderHost(host, playAssets().placeholderHosts)) {
        problems.push(`privacyPolicyUrl: ${url} points at the reserved host ${host}`)
      }
    }
  }

  if (typeof options.titleFromNaming === 'string' && options.titleFromNaming.trim()) {
    // One recorded title can only be compared with the default locale's: a localised title is
    // deliberately a different string (`BarStock: Раскрой и склад` is not `BarStock: Cut Planner`),
    // so comparing it against every locale would fail a correct pack.
    const locale = normalized.defaultLocale ? canonicalLocale(normalized.defaultLocale) : 'en-US'
    const shipped = normalized.locales[locale]?.title
    if (shipped && shipped.trim() !== options.titleFromNaming.trim()) {
      problems.push(
        `${locale} title: the listing ships "${shipped}" but the naming contract recorded ` +
          `"${options.titleFromNaming}"`
      )
    }
  }

  return problems
}

/**
 * The title `naming.json` recorded, or `null` when the slot has no naming contract.
 *
 * An unreadable or malformed file yields `null` rather than throwing: `slot.naming` is the check
 * that reports a broken contract, and this one must not fail a slot twice for one defect.
 */
function recordedTitle(slotDir) {
  const file = path.join(slotDir, 'naming.json')
  if (!existsSync(file)) return null
  try {
    const parsed = JSON.parse(readText(file))
    return typeof parsed.title === 'string' && parsed.title.trim() ? parsed.title.trim() : null
  } catch {
    return null
  }
}

/**
 * The brand the ALL-CAPS rule exempts for one slot, and whether it had to be inferred.
 *
 * The naming contract is the source of truth: the brand is the part of its recorded title before
 * `:` (or the whole title when there is no colon), so `Plinth AI: Product Photos` exempts
 * `Plinth AI`. A slot with no naming contract falls back to the first word of its listing title,
 * and `inferred` is reported so the failure message can say the brand was not recorded rather than
 * pretend it was. No brand is a Dark Factory constant: a slot's brand must never be exempt in another
 * slot's check.
 */
export function brandOf(slotDir, listing) {
  const recorded = recordedTitle(slotDir)
  if (recorded) {
    const brand = recorded.split(':')[0].trim()
    if (brand) return { brand, inferred: false }
  }
  const normalized = normalizeListing(listing)
  const locale = normalized.defaultLocale ? canonicalLocale(normalized.defaultLocale) : 'en-US'
  const title = normalized.locales[locale]?.title || Object.values(normalized.locales)[0]?.title || ''
  const first = (title.trim().split(/\s+/)[0] || '').replace(/[^\p{L}\p{N}]+$/gu, '')
  return first ? { brand: first, inferred: true } : { brand: undefined, inferred: false }
}

/**
 * The ASO check over every slot: the listing copy of each slot that has a pack, measured.
 *
 * A slot with no `store/listing.json` and no `store/listing.md` is a **note**, not a failure: a slot
 * in development has no pack yet, and failing it would teach the operator to read past this row
 * before the pack they will actually need it for exists. `store/listing.json` is preferred when both
 * exist, because it is the pack's source of truth and the markdown is regenerated from it.
 */
export function checkAso() {
  return guard('aso.listing', () => {
    const appsDir = path.join(ROOT, 'apps')
    if (!existsSync(appsDir)) return pass('aso.listing', 'no apps/ directory, so no listing to measure')
    const slots = readdirSync(appsDir, { withFileTypes: true })
      .filter((entry) => entry.isDirectory())
      .map((entry) => path.join(appsDir, entry.name))
      .sort()

    const problems = []
    const measured = []
    const notes = []
    for (const slotDir of slots) {
      const jsonFile = path.join(slotDir, 'store', 'listing.json')
      const markdownFile = path.join(slotDir, 'store', 'listing.md')
      let listing = null
      let file = null
      if (existsSync(jsonFile)) {
        file = jsonFile
        try {
          listing = JSON.parse(readText(jsonFile))
        } catch (error) {
          problems.push(`${rel(jsonFile)}: not valid JSON (${error.message})`)
          continue
        }
      } else if (existsSync(markdownFile)) {
        file = markdownFile
        listing = { text: readText(markdownFile) }
      }
      if (listing === null) {
        notes.push(`${rel(slotDir)} has no listing`)
        continue
      }
      measured.push(rel(file))
      const titleFromNaming = recordedTitle(slotDir)
      const { brand, inferred } = brandOf(slotDir, listing)
      const found = listingProblems(listing, {
        locales: ['en-US', 'ru-RU'],
        ...(brand ? { brand, brandInferred: inferred } : {}),
        ...(titleFromNaming ? { titleFromNaming } : {})
      })
      for (const problem of found) problems.push(`${rel(file)}: ${problem}`)
    }

    if (problems.length > 0) {
      return fail('aso.listing', `${problems.length} problem(s): ${problems.join('; ')}`)
    }
    const noteText = notes.length > 0 ? `; note: ${notes.join('; ')}` : ''
    return pass('aso.listing', `${measured.length} listing(s) measured against the ASO rules${noteText}`)
  })
}

/**
 * Barstock's real pack, read as the Dark Factory has it today: `store/listing.md` is a stub whose short
 * and full descriptions are TODO, and it has no `store/listing.json` at all.
 *
 * Exported so the fixture below is the same reading `checkAso` makes, not a copy of it that can
 * drift from the file on disk.
 */
export function barstockListing() {
  const file = path.join(ROOT, 'apps', '2026-10-26-barstock', 'store', 'listing.md')
  return existsSync(file) ? { text: readText(file) } : null
}

/**
 * The sensor driven with listings whose verdict is known, one broken thing per leg.
 *
 * Every failing fixture is the same valid bilingual listing with exactly one rule broken, so a
 * failure names the rule and not the fixture's shape. The negative control at the end is the reason
 * the set is trustworthy: a sensor that fires on everything is as useless as one that fires on
 * nothing.
 */
export function asoFixtures() {
  const valid = () => ({
    defaultLocale: 'en-US',
    contactEmail: playAssets().contactEmail,
    privacyPolicyUrl: 'https://telegra.ph/BarStock--privacy-policy-12-11',
    locales: {
      'en-US': {
        title: 'BarStock: Cut Planner',
        shortDescription: 'Plan cuts from stock you own, cut at the saw, keep every offcut.',
        fullDescription:
          'BarStock plans the cuts a small shop actually makes.\n\nEnter the parts a job needs and ' +
          'the bars on the rack, and it lays out every cut with kerf and end trim, then prints a ' +
          'numbered cut ticket for the saw. Offcuts stay on the ledger and are reused next time. ' +
          'No account, no ads, one purchase.'
      },
      'ru-RU': {
        title: 'BarStock: Раскрой и склад',
        shortDescription: 'Раскрой из своего склада, порезка по билету, обрезки в учёте.',
        fullDescription:
          'BarStock планирует раскрой для небольшой мастерской.\n\nВведите детали задания и ' +
          'прутки на стеллаже — приложение разложит порезку с пропилом и торцовкой и выдаст ' +
          'нумерованный билет на порезку. Обрезки остаются в учёте и идут в следующее задание. ' +
          'Без аккаунта, без рекламы, одна покупка.'
      }
    }
  })

  const problemsOf = (listing, options = {}) => listingProblems(listing, options)

  return runFixtures('aso.fixtures', [
    [
      'a valid bilingual listing produces no problems',
      () => {
        expectEqual(problemsOf(valid()), [], 'problems of a clean listing')
      }
    ],
    [
      'a 31-character title fails, and the measured number is reported',
      () => {
        const listing = valid()
        const long = 'BarStock: Cut Planner Tool 1'.padEnd(31, 'x')
        expectEqual(charCount(long), 31, 'fixture title length')
        listing.locales['en-US'].title = long
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('31 characters over 30')), `length rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'an emoji title fails',
      () => {
        const listing = valid()
        listing.locales['en-US'].title = 'BarStock: Cut Planner ✂️'
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('symbol')), `emoji rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'an ALL-CAPS title word fails, but the brand does not',
      () => {
        const listing = valid()
        listing.locales['en-US'].title = 'BarStock: CUT Planner'
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('ALL CAPS') && p.includes('CUT')), `caps rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'a TODO short description fails',
      () => {
        const listing = valid()
        listing.locales['en-US'].shortDescription = 'TODO: ≤80 characters'
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('placeholder')), `placeholder rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'a missing ru-RU copy fails, named as required',
      () => {
        const listing = valid()
        delete listing.locales['ru-RU']
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('ru-RU') && p.includes('required')), `missing-locale rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'an example.com privacy URL fails',
      () => {
        const listing = valid()
        listing.privacyPolicyUrl = 'https://example.com/privacy'
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('reserved host')), `placeholder-host rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'a wrong contact email fails, and the right one is named',
      () => {
        const listing = valid()
        listing.contactEmail = 'support@example.org'
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes(playAssets().contactEmail)), `contact rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'a "coming soon" description fails',
      () => {
        const listing = valid()
        listing.locales['en-US'].fullDescription += '\n\nMore cutting features coming soon.'
        const problems = problemsOf(listing)
        expectTrue(problems.some((p) => p.includes('unfinished-product tone')), `tone rule did not fire: ${problems.join(' | ')}`)
      }
    ],
    [
      'a title that disagrees with naming.json fails, and both values are reported',
      () => {
        const problems = problemsOf(valid(), { titleFromNaming: 'BarStock: Kerf Planner' })
        expectTrue(
          problems.some((p) => p.includes('BarStock: Cut Planner') && p.includes('BarStock: Kerf Planner')),
          `naming-agreement rule did not fire: ${problems.join(' | ')}`
        )
      }
    ],
    [
      'a markdown listing is read by the same rules: its TODO stub fails',
      () => {
        const problems = problemsOf({ text: '# listing\n\n## Title\nBarStock: Cut Planner\n\n## Short description\nTODO: ≤80 characters\n' })
        expectTrue(problems.some((p) => p.includes('placeholder')), `markdown reading lost the TODO: ${problems.join(' | ')}`)
      }
    ],
    [
      // The real pack. It MUST FAIL today because barstock is still a scaffolded slot whose
      // listing.md is a stub (TODO descriptions, no ru-RU section, no listing.json). It must PASS
      // once the pack is real: a listing.json with bilingual copy inside every limit, the recorded
      // title, a published https privacyPolicyUrl and the developer account's contactEmail.
      'the real barstock listing fails today, and must pass once its pack is real',
      () => {
        const listing = barstockListing()
        expectTrue(listing !== null, 'apps/2026-10-26-barstock/store/listing.md is missing')
        const titleFromNaming = recordedTitle(path.join(ROOT, 'apps', '2026-10-26-barstock'))
        const problems = problemsOf(listing, titleFromNaming ? { titleFromNaming } : {})
        expectTrue(problems.length > 0, 'the barstock stub was accepted as a finished listing')
        expectTrue(problems.some((p) => p.includes('placeholder')), `the TODO fields were not named: ${problems.join(' | ')}`)
        expectTrue(problems.some((p) => p.includes('ru-RU')), `the missing ru copy was not named: ${problems.join(' | ')}`)
      }
    ],
    [
      'a slot\'s own brand in caps passes, and the brand is named in the rule',
      () => {
        const listing = valid()
        listing.locales['en-US'].title = 'Plinth AI: Product Photos'
        const problems = problemsOf(listing, { brand: 'Plinth AI' })
        expectTrue(
          !problems.some((p) => p.includes('ALL CAPS')),
          `the slot's own brand caps were failed: ${problems.join(' | ')}`
        )
      }
    ],
    [
      'a non-brand caps word still fails when the slot has a brand',
      () => {
        const listing = valid()
        listing.locales['en-US'].title = 'Plinth AI: PRODUCT Photos'
        const problems = problemsOf(listing, { brand: 'Plinth AI' })
        expectTrue(
          problems.some((p) => p.includes('ALL CAPS') && p.includes('PRODUCT') && p.includes('Plinth AI')),
          `the caps rule did not fire, or did not name the slot's brand: ${problems.join(' | ')}`
        )
        expectTrue(
          !problems.some((p) => p.includes('"AI"')),
          `the slot's own brand word was reported: ${problems.join(' | ')}`
        )
      }
    ],
    [
      'a missing naming.json infers the brand from the first word of the listing title, and says so',
      () => {
        const listing = valid()
        listing.locales['en-US'].title = 'BarStock: Cut Planner'
        const inferred = brandOf(path.join(ROOT, 'apps', '__fixture-no-naming__'), listing)
        expectEqual(inferred.brand, 'BarStock', 'inferred brand')
        expectTrue(inferred.inferred, 'the inference was not reported as inferred')
        listing.locales['en-US'].title = 'BarStock: CUT Planner'
        const problems = problemsOf(listing, { brand: inferred.brand, brandInferred: inferred.inferred })
        expectTrue(
          problems.some((p) => p.includes('ALL CAPS') && p.includes('BarStock') && p.includes('inferred')),
          `the inferred brand was not named as inferred: ${problems.join(' | ')}`
        )
      }
    ],
    [
      'NEGATIVE CONTROL: a title carrying ordinary punctuation is not a symbol finding',
      () => {
        const listing = valid()
        listing.locales['en-US'].title = "BarStock: Cut & Stock (Pro's Planner)"
        const problems = problemsOf(listing)
        expectTrue(!problems.some((p) => p.includes('symbol')), `the symbol rule fired on ordinary punctuation: ${problems.join(' | ')}`)
      }
    ]
  ])
}
