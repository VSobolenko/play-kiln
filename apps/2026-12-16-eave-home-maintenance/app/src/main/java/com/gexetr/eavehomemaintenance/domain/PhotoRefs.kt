package com.gexetr.eavehomemaintenance.domain

/**
 * Single source of truth for what counts as a safe bare photo reference.
 *
 * A photo ref is a filename inside the app-private `photos/` directory, never a path. Allowing
 * only a bounded `[A-Za-z0-9._-]` name (and rejecting `..`, separators and NUL) keeps a stored or
 * imported ref from escaping that directory when resolved or archived.
 */
object PhotoRefs {
    const val MAX_REF_LENGTH: Int = 128

    private val SAFE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]*$")

    fun isSafe(ref: String): Boolean {
        if (ref.isEmpty() || ref.length > MAX_REF_LENGTH) return false
        if (ref == "." || ref == "..") return false
        if (ref.contains("..")) return false
        if (ref.contains('/') || ref.contains('\\') || ref.contains('\u0000')) return false
        return SAFE_NAME.matches(ref)
    }
}
