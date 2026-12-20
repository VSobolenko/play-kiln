package com.gexetr.teachergradebook.domain

import com.gexetr.teachergradebook.domain.model.RecordBook

/** The record store boundary; platform file storage implements it in the data layer. */
interface RecordBookRepository {
    /** Reads the stored record, or an empty one on a first run. Never throws. */
    fun load(): RecordBook

    /** Writes the record. Returns false when the write did not reach the disk. */
    fun save(book: RecordBook): Boolean
}
