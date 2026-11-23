package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.webkit.WebView
import java.io.File
import java.io.IOException

/**
 * Writes what a [WebView] shows into a PDF file, without the system print dialog.
 *
 * This lives in the `android.print` package because the callbacks the print framework hands out have
 * package-private constructors; a class in that package can create them. It is the usual way to get a
 * WebView page into a file.
 */
object WebViewPdfWriter {

    /** Calls [onDone] on the main thread with whether [file] now holds the PDF. */
    fun write(webView: WebView, jobName: String, file: File, onDone: (Boolean) -> Unit) {
        val adapter = webView.createPrintDocumentAdapter(jobName)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        adapter.onStart()
        adapter.onLayout(null, attributes, CancellationSignal(), object : PrintDocumentAdapter.LayoutResultCallback() {
            override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                val descriptor = try {
                    ParcelFileDescriptor.open(
                        file,
                        ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE,
                    )
                } catch (_: IOException) {
                    adapter.onFinish()
                    onDone(false)
                    return
                }
                adapter.onWrite(
                    arrayOf(PageRange.ALL_PAGES),
                    descriptor,
                    CancellationSignal(),
                    object : PrintDocumentAdapter.WriteResultCallback() {
                        override fun onWriteFinished(pages: Array<out PageRange>?) {
                            runCatching { descriptor.close() }
                            adapter.onFinish()
                            onDone(true)
                        }

                        override fun onWriteFailed(error: CharSequence?) {
                            runCatching { descriptor.close() }
                            adapter.onFinish()
                            onDone(false)
                        }
                    },
                )
            }

            override fun onLayoutFailed(error: CharSequence?) {
                adapter.onFinish()
                onDone(false)
            }
        }, null)
    }
}
