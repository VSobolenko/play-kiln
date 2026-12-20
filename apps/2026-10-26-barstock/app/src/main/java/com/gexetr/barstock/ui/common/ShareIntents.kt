package com.gexetr.barstock.ui.common

import android.content.Intent
import android.net.Uri

/**
 * The three `Intent`s this app hands the system, built and not launched.
 *
 * ## Why construction lives in the domain layer
 *
 * The UI could build these inline, and then the MIME type of a JSON backup and the extension of the
 * file it names would be decided twice — once by the notebook screen and once by the plan screen —
 * and one of them would be wrong in a way nobody notices until a shop cannot re-import its own
 * export. The type and the suggested name are part of the file format, so they live beside the
 * encoders, and the screens only call `startActivity`.
 *
 * ## `ACTION_CREATE_DOCUMENT`, not a path
 *
 * Every export goes through the system's document picker: the shop chooses where the file lives,
 * the app gets a `content://` write target, and nothing needs a storage permission. The app never
 * writes into a shared folder of its own choosing — a factory that invents a directory has invented
 * a permission and a privacy claim to go with it.
 *
 * ## The authority is derived, never restated
 *
 * [fileProviderAuthority] appends [FILE_PROVIDER_SUFFIX] to the application id the caller passes.
 * The release build therefore gets `com.gexetr.barstock.fileprovider` and the debug build — which
 * carries the `.debug` id suffix — gets `com.gexetr.barstock.debug.fileprovider`. A single hardcoded
 * authority string is correct in exactly one of those two builds and throws `IllegalArgumentException`
 * in the other, which is how a file share that works in development fails in the release the shop
 * installs. The matching `<provider>` entry must declare
 * `android:authorities="${applicationId}.fileprovider"` so the two cannot drift.
 */
object ShareIntents {

    const val MIME_TEXT: String = "text/plain"
    const val MIME_PDF: String = "application/pdf"
    const val MIME_CSV: String = "text/csv"
    const val MIME_JSON: String = "application/json"

    /** What `FileProvider` appends to the application id; see the class documentation. */
    const val FILE_PROVIDER_SUFFIX: String = ".fileprovider"

    /** Long enough for a job title, short enough that no filesystem truncates the extension away. */
    private const val MAX_NAME_LENGTH = 80

    private val ILLEGAL_NAME_CHARS = Regex("""[\\/:*?"<>|\u0000-\u001F]""")
    private val WHITESPACE_RUN = Regex("""\s+""")

    /** The `FileProvider` authority for [applicationId] — `com.gexetr.barstock.fileprovider`. */
    fun fileProviderAuthority(applicationId: String): String = applicationId + FILE_PROVIDER_SUFFIX

    /**
     * `ACTION_SEND` for the plain-text report, wrapped in a chooser.
     *
     * Text and not a file: the most useful thing a shop does with this report is paste it into a
     * message, and a `text/plain` share reaches every messaging app without a provider, a URI grant
     * or a permission.
     *
     * @param subject the job title, shown by clients that put a subject on the message. `null` omits
     *   the extra rather than sending an empty subject a mail client would render as a blank line.
     */
    fun shareText(text: String, subject: String?, chooserTitle: String?): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME_TEXT
            putExtra(Intent.EXTRA_TEXT, text)
            subject?.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
        }
        return chooser(send, chooserTitle)
    }

    /**
     * `ACTION_SEND` for a file the app already wrote into its own `FileProvider` tree.
     *
     * [uri] must come from `FileProvider.getUriForFile(context, fileProviderAuthority(...), file)`;
     * a `file://` URI is refused by every modern target and would throw `FileUriExposedException`.
     * The read grant is set on the chooser as well as on the inner intent, because the grant is
     * consumed by the app the chooser launches and not by the chooser itself.
     */
    fun shareFile(uri: Uri, mimeType: String, subject: String?, chooserTitle: String?): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            subject?.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
        }
        return chooser(send, chooserTitle).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** `ACTION_CREATE_DOCUMENT` for [mimeType], suggesting [suggestedName] to the picker. */
    fun createDocument(mimeType: String, suggestedName: String): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, suggestedName)
        }

    /** A PDF of the cutting report; read back by no program, so the type is the whole contract. */
    fun createPdf(suggestedName: String): Intent = createDocument(MIME_PDF, suggestedName)

    /** The Pro CSV transfer; the type matters because some pickers offer it to spreadsheet apps. */
    fun createCsv(suggestedName: String): Intent = createDocument(MIME_CSV, suggestedName)

    /** The notebook backup, which is this app's own format and no other app's file. */
    fun createJson(suggestedName: String): Intent = createDocument(MIME_JSON, suggestedName)

    /**
     * A safe file name for [base] with [extension].
     *
     * A job title is user data: it may contain `/`, `:` and newlines, and a name derived from it
     * without this step produces a picker entry that some document providers reject. The characters
     * removed here are illegal in a file name on at least one filesystem the shop may export to;
     * nothing is transliterated, because a renamed job in the picker is a file nobody recognises.
     */
    fun suggestedName(base: String, extension: String): String {
        val cleaned = base
            .replace(ILLEGAL_NAME_CHARS, " ")
            .replace(WHITESPACE_RUN, " ")
            .trim()
            .trim('.')
            .take(MAX_NAME_LENGTH)
            .ifBlank { "barstock" }
        val suffix = extension.removePrefix(".")
        return if (suffix.isEmpty()) cleaned else "$cleaned.$suffix"
    }

    private fun chooser(target: Intent, title: String?): Intent =
        if (title.isNullOrBlank()) {
            Intent.createChooser(target, null)
        } else {
            Intent.createChooser(target, title)
        }
}
