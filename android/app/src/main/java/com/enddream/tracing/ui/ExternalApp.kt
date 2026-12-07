package com.enddream.tracing.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

object ExternalApp {

    fun openUrl(ctx: Context, url: String): Boolean {
        if (url.isBlank()) return false
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = ctx.packageManager
        val handled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                view,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            ).isNotEmpty()
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(view, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
        }
        if (!handled) return false
        return runCatching { ctx.startActivity(view) }.isSuccess
    }
}
