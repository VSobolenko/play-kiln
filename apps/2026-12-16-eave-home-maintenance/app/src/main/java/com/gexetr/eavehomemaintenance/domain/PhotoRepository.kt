package com.gexetr.eavehomemaintenance.domain

import java.io.File

/**
 * App-private storage boundary for asset and receipt photos.
 *
 * The domain contract speaks in bare refs, file handles and opaque URI strings rather than Android
 * types, so the UI depends only on this interface and the data layer owns the platform plumbing.
 */
interface PhotoRepository {
    /** Creates a new empty photo target and returns its opaque content URI string. */
    fun newCameraUriString(): String?

    /**
     * Copies the content behind [uriString] into a new app-private photo file and returns its bare
     * filename, or null on any failure.
     */
    fun importFromUriString(uriString: String): String?

    /** Resolves a safe ref to its File in the photos directory; null for unsafe refs. */
    fun fileFor(ref: String): File?

    /** Deletes the photo file for [ref], ignoring missing or unsafe refs. */
    fun delete(ref: String)

    /**
     * Deletes files in the photo directory that are not referenced by [ledger] and are older than
     * the orphan grace window. Newly captured or imported photos are never touched while a form
     * still holds them without having saved yet.
     */
    fun cleanupOrphans(ledger: Ledger)
}
