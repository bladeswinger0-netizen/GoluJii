package com.yadavjii.vidplus.extractor

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.net.HttpURLConnection
import java.net.URL

class AndroidNewPipeDownloader : Downloader() {

    override fun execute(request: Request): Response {
        val connection = URL(request.url()).openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.instanceFollowRedirects = true
            connection.requestMethod = request.httpMethod()

            connection.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            connection.setRequestProperty("Accept", "*/*")

            request.headers()?.forEach { (name, values) ->
                values.forEach { value ->
                    connection.addRequestProperty(name, value)
                }
            }

            val body = request.dataToSend()
            if (body != null && request.httpMethod() != "GET" &&
                request.httpMethod() != "HEAD"
            ) {
                connection.doOutput = true
                connection.outputStream.use { it.write(body) }
            }

            val status = connection.responseCode
            val message = connection.responseMessage ?: ""
            val responseStream = if (status >= 400) {
                connection.errorStream
            } else {
                connection.inputStream
            }

            val responseBody = if (
                request.httpMethod() == "HEAD" || responseStream == null
            ) {
                ""
            } else {
                responseStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }

            val responseHeaders = connection.headerFields
                .filterKeys { it != null }
                .mapKeys { it.key!! }
                .mapValues { it.value ?: emptyList() }

            return Response(
                status,
                message,
                responseHeaders,
                responseBody,
                connection.url.toString()
            )
        } finally {
            connection.disconnect()
        }
    }
}
