package com.cinntra.ledurecare.feature.audit.ui

import android.annotation.SuppressLint
import android.print.WebViewPdfWriter
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.PlanGreen
import java.io.File

/**
 * The server's challan page for a DLI (its audit PDF), with **Download PDF** and **Share** under it.
 * Both write the page to a PDF file first; Share then offers WhatsApp and the other messaging apps.
 *
 * @param fileName name of the PDF, without ".pdf".
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChallanViewer(url: String, fileName: String, modifier: Modifier = Modifier, pageHeight: Dp = 520.dp) {
    val context = LocalContext.current
    val page = remember { mutableStateOf<WebView?>(null) }
    var loaded by remember(url) { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }

    fun toast(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    /** Writes the page to a PDF in the cache, then runs [then] with it. */
    fun export(then: (File) -> Unit) {
        val webView = page.value
        if (webView == null || !loaded || working) {
            toast(R.string.challan_not_ready)
            return
        }
        working = true
        val file = File(File(context.cacheDir, "exports").apply { mkdirs() }, "$fileName.pdf")
        WebViewPdfWriter.write(webView, fileName, file) { ok ->
            working = false
            if (ok) then(file) else toast(R.string.viewer_save_failed)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().height(pageHeight).border(1.dp, FieldBorder, RoundedCornerShape(10.dp))) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(pageHeight),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        // Fit the whole page to the screen width at first; the user can still pinch to zoom in.
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                loaded = true
                                // The challan is a fixed-width page: tell the browser to lay it out at its own width,
                                // so the whole page fits the screen instead of opening zoomed in. Run again once it has rendered.
                                view?.evaluateJavascript(FIT_PAGE_JS, null)
                                view?.postDelayed({ view.evaluateJavascript(FIT_PAGE_JS, null) }, 600)
                            }
                        }
                        loadUrl(url)
                        page.value = this
                    }
                },
                onRelease = {
                    page.value = null
                    it.destroy()
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ViewerButton(
                text = stringResource(R.string.viewer_download_pdf),
                icon = Icons.Outlined.FileDownload,
                filled = true,
                busy = working,
                modifier = Modifier.weight(1f),
            ) {
                export { file -> toast(if (context.savePdfToDownloads(file, "$fileName.pdf")) R.string.viewer_saved else R.string.viewer_save_failed) }
            }
            ViewerButton(
                text = stringResource(R.string.viewer_share),
                icon = Icons.Outlined.Share,
                filled = false,
                busy = working,
                modifier = Modifier.weight(1f),
            ) {
                export { file -> if (!context.sharePdfFile(file)) toast(R.string.viewer_share_failed) }
            }
        }
    }
}

@Composable
private fun ViewerButton(
    text: String,
    icon: ImageVector,
    filled: Boolean,
    busy: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = !busy,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (filled) PlanGreen else Color.White,
        border = if (filled) null else BorderStroke(1.dp, PlanGreen),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(18.dp), color = if (filled) Color.White else PlanGreen, strokeWidth = 2.dp)
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (filled) Color.White else PlanGreen)
            }
            Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (filled) Color.White else PlanGreen)
        }
    }
}

/** Sets the viewport to the page's real width so the WebView scales the whole page to the screen. */
private const val FIT_PAGE_JS = """
(function () {
  var w = Math.max(document.documentElement.scrollWidth, document.body ? document.body.scrollWidth : 0);
  if (!w) return;
  var m = document.querySelector('meta[name=viewport]');
  if (!m) { m = document.createElement('meta'); m.name = 'viewport'; document.head.appendChild(m); }
  m.content = 'width=' + w + ', user-scalable=yes';
})();
"""
