package com.gexetr.teachergradebook.monetization

import android.content.Context
import com.gexetr.teachergradebook.R
import com.gexetr.teachergradebook.data.DocumentFailure
import com.gexetr.teachergradebook.data.DocumentStoreException
import com.gexetr.teachergradebook.data.ReportLabels
import com.gexetr.teachergradebook.data.ReportPdf
import com.gexetr.teachergradebook.domain.model.Classroom

/** Platform report and document-error adapter kept outside the UI layer. */
class ReportService {
    fun classReport(context: Context, classroom: Classroom): ByteArray =
        ReportPdf.classReport(classroom, ReportLabels.from(context, classroom.rounding))

    fun studentReport(context: Context, classroom: Classroom, studentId: String): ByteArray =
        ReportPdf.studentReport(classroom, studentId, ReportLabels.from(context, classroom.rounding))

    fun documentFailureText(context: Context, throwable: Throwable): String? =
        (throwable as? DocumentStoreException)?.let { failure ->
            when (failure.reason) {
                DocumentFailure.CouldNotOpen -> context.getString(R.string.document_could_not_open)
                DocumentFailure.CouldNotOpenForWriting -> context.getString(R.string.document_could_not_open_for_writing)
            }
        }
}
