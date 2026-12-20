package com.dosei.music.repertoire.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.data.pdf.SongbookPdfWriter
import com.dosei.music.repertoire.domain.model.Songbook
import com.dosei.music.repertoire.domain.repository.SongbookRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SongbookRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : SongbookRepository {

    override suspend fun savePdf(songbook: Songbook, destination: String) = withContext(Dispatchers.IO) {
        val uri = Uri.parse(destination)
        val writer = SongbookPdfWriter { title -> context.getString(R.string.str_pdf_continuation_format, title) }
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "Cannot open $destination" }
            .use { writer.write(songbook, it) }
    }
}
