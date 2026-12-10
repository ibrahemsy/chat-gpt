package com.example.core.handoff

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.net.URISyntaxException

data class OpenChatGptResult(
  val launched: Boolean,
  val usedNativeApp: Boolean,
)

object ChatGptHandoffManager {
  private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
  private const val CHATGPT_WEB_URL = "https://chatgpt.com"

  fun copyToClipboard(context: Context, label: String, text: String): Boolean {
    return try {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return false
      clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
      true
    } catch (_: Exception) {
      false
    }
  }

  fun shareViaSheet(context: Context, text: String, chooserTitle: String): Boolean {
    return try {
      val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, text)
        }
      val chooser =
        Intent.createChooser(sendIntent, chooserTitle).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(chooser)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun openChatGpt(context: Context): OpenChatGptResult {
    return try {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(CHATGPT_PACKAGE)
      if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        OpenChatGptResult(launched = true, usedNativeApp = true)
      } else {
        val webIntent =
          Intent(Intent.ACTION_VIEW, Uri.parse(CHATGPT_WEB_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(webIntent)
        OpenChatGptResult(launched = true, usedNativeApp = false)
      }
    } catch (_: Exception) {
      OpenChatGptResult(launched = false, usedNativeApp = false)
    }
  }

  fun openExternalUrl(context: Context, url: String): Boolean {
    val safeUri = parseSafeHttpsUri(url) ?: return false
    return try {
      val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(safeUri.toASCIIString())).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }
}

/**
 * Accept only syntactically valid absolute HTTPS URLs with a DNS/IP host.
 * Reject credentials, malformed ports, opaque URIs, and control characters.
 */
internal fun parseSafeHttpsUri(value: String): URI? {
  if (value.isBlank() || value.any { it.isISOControl() }) return null

  return try {
    val parsed = URI(value)
    if (!parsed.isAbsolute ||
      !parsed.scheme.equals("https", ignoreCase = true) ||
      parsed.isOpaque ||
      parsed.rawUserInfo != null ||
      parsed.host.isNullOrBlank() ||
      parsed.port !in -1..65535
    ) return null

    parsed
  } catch (_: URISyntaxException) {
    null
  } catch (_: IllegalArgumentException) {
    null
  }
}
