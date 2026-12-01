package com.silva.nexvue.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException

/**
 * googlevideo.com frena las descargas que piden el archivo entero: el video arranca y se detiene a
 * los pocos segundos. Aquí cada lectura se hace en fragmentos con el parámetro `range`, como los
 * clientes oficiales, y se encadenan de forma transparente para el reproductor.
 */
@OptIn(UnstableApi::class)
internal class ChunkedDataSource(private val upstream: DataSource) : DataSource {
    class Factory(private val upstream: DataSource.Factory) : DataSource.Factory {
        override fun createDataSource(): DataSource = ChunkedDataSource(upstream.createDataSource())
    }

    private var spec: DataSpec? = null
    private var passthrough = false
    private var chunkOpen = false
    private var position = 0L
    private var end = 0L
    private var chunkRemaining = 0L
    private var chunkRead = 0L

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val total = dataSpec.uri.takeIf { it.host?.endsWith(".googlevideo.com") == true }
            ?.getQueryParameter("clen")?.toLongOrNull()
        if (total == null || total <= 0 || dataSpec.uri.getQueryParameter("range") != null) {
            passthrough = true
            return upstream.open(dataSpec)
        }
        passthrough = false
        spec = dataSpec
        position = dataSpec.position
        end = if (dataSpec.length != C.LENGTH_UNSET.toLong()) minOf(total, position + dataSpec.length) else total
        if (position > end) throw IOException("Posición fuera del archivo.")
        if (position < end) openChunk()
        return end - position
    }

    private fun openChunk() {
        val base = spec ?: throw IOException("Fuente cerrada.")
        val last = minOf(position + CHUNK_BYTES, end) - 1
        val address = base.uri.toString()
        val uri = Uri.parse(address + (if ('?' in address) "&" else "?") + "range=$position-$last")
        upstream.open(base.buildUpon().setUri(uri).setPosition(0).setLength(C.LENGTH_UNSET.toLong()).build())
        chunkOpen = true
        chunkRemaining = last - position + 1
        chunkRead = 0
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (passthrough) return upstream.read(buffer, offset, length)
        if (length == 0) return 0
        while (true) {
            if (position >= end) return C.RESULT_END_OF_INPUT
            if (!chunkOpen) openChunk()
            val read = upstream.read(buffer, offset, minOf(length.toLong(), chunkRemaining).toInt())
            if (read == C.RESULT_END_OF_INPUT) {
                closeChunk()
                // El servidor cortó antes de tiempo: se pide el resto, salvo que no entregue nada.
                if (chunkRead == 0L) throw IOException("El servidor no entregó el fragmento.")
                continue
            }
            position += read
            chunkRemaining -= read
            chunkRead += read
            if (chunkRemaining <= 0L) closeChunk()
            return read
        }
    }

    private fun closeChunk() {
        if (chunkOpen) {
            chunkOpen = false
            upstream.close()
        }
    }

    override fun getUri(): Uri? = if (passthrough) upstream.uri else spec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        try {
            if (passthrough) upstream.close() else closeChunk()
        } finally {
            passthrough = false
            spec = null
        }
    }

    private companion object {
        const val CHUNK_BYTES = 4L * 1024 * 1024
    }
}
