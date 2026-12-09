package com.example.core.handoff

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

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
    } catch (_: Throwable) {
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
    } catch (_: Throwable) {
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
    } catch (_: Throwable) {
      OpenChatGptResult(launched = false, usedNativeApp = false)
    }
  }

  fun openExternalUrl(context: Context, url: String): Boolean {
    // Only launch absolute HTTPS URLs with a host; reject cleartext and malformed URLs.
    val uri = Uri.parse(url)
    if (!uri.scheme.equals("https", ignoreCase = true) ||
      uri.host.isNullOrBlank() ||
      uri.userInfo != null
    ) return false

    return try {
      val intent =
        Intent(Intent.ACTION_VIEW, uri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
      true
    } catch (_: Throwable) {
      false
    }
  }
}
