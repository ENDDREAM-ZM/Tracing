package com.enddream.tracing.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.enddream.tracing.R

private const val PROJECT_URL = "https://github.com/ENDDREAM-ZM/Tracing"

private data class LicenseEntry(
    val name: String,
    val version: String,
    val license: String,
    val url: String
)

private val projectLicense = LicenseEntry(
    "追迹 Tracing",
    "本应用",
    "GPL-3.0",
    "https://www.gnu.org/licenses/gpl-3.0.txt"
)

private val licenseList = listOf(
    LicenseEntry("Miuix", "0.9.3", "Apache-2.0", "https://github.com/compose-miuix-ui/miuix"),
    LicenseEntry("KernelSU", "main 分支", "GPL-3.0", "https://github.com/tiann/KernelSU"),
    LicenseEntry("AndroidLiquidGlass", "2.0.0", "Apache-2.0", "https://github.com/Kyant0/AndroidLiquidGlass"),
    LicenseEntry("Jetpack Compose", "2026.02.01", "Apache-2.0", "https://developer.android.com/jetpack/compose"),
    LicenseEntry("AndroidX Core KTX", "1.15.0", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/core"),
    LicenseEntry("AndroidX Activity Compose", "1.10.0", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/activity"),
    LicenseEntry("AndroidX Lifecycle", "2.8.7", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/lifecycle"),
    LicenseEntry("AndroidX DataStore", "1.1.2", "Apache-2.0", "https://developer.android.com/jetpack/androidx/releases/datastore"),
    LicenseEntry("Material Icons", "随 Compose 提供", "Apache-2.0", "https://fonts.google.com/icons"),
    LicenseEntry("Kotlin", "2.3.21", "Apache-2.0", "https://kotlinlang.org"),
    LicenseEntry("kotlinx.coroutines", "1.10.2", "Apache-2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    LicenseEntry("kotlinx.serialization", "1.9.0", "Apache-2.0", "https://github.com/Kotlin/kotlinx.serialization"),
    LicenseEntry("OkHttp", "4.12.0", "Apache-2.0", "https://square.github.io/okhttp"),
    LicenseEntry("Okio", "3.6.0", "Apache-2.0", "https://square.github.io/okio"),
    LicenseEntry("高德开放平台定位 SDK", "11.3.101", "高德开放平台许可", "https://lbs.amap.com")
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var showLicense by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty() }
            .getOrDefault("")
    }
    val appIcon = remember {
        runCatching {
            ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap().asImageBitmap()
        }.getOrNull()
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(
            Modifier.height(
                androidx.compose.foundation.layout.WindowInsets.statusBars
                    .asPaddingValues().calculateTopPadding()
            )
        )
        Row(
            Modifier.fillMaxWidth().height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    modifier = Modifier.size(20.dp),
                    tint = TextPrimary
                )
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "关于追迹",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Box(Modifier.width(48.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(18.dp))
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "追迹",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    "版本 $versionName",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "项目",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp, bottom = 7.dp)
            )
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column {
                    Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { ExternalApp.openUrl(ctx, PROJECT_URL) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "项目地址",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            "github.com/ENDDREAM-ZM/Tracing",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMuted
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showLicense = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "开源许可",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            "${projectLicense.license} · 点击查看全文",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Text(
                        "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextMuted
                    )
                }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "引用",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp, bottom = 7.dp)
            )
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    licenseList.forEachIndexed { index, item ->
                        if (index > 0) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(0.5.dp)
                                    .background(
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                            )
                        }
                        LicenseRow(item)
                    }
                }
            }
            Spacer(
                Modifier.height(
                    androidx.compose.foundation.layout.WindowInsets.navigationBars
                        .asPaddingValues().calculateBottomPadding() + 30.dp
                )
            )
        }
    }

    if (showLicense) {
        LicenseTextDialog(onClose = { showLicense = false })
    }
}

@Composable
private fun LicenseTextDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val text = remember {
        runCatching {
            ctx.resources.openRawResource(R.raw.gpl3)
                .bufferedReader().use { it.readText() }
        }.getOrDefault("")
    }
    GlassDialog(
        onDismissRequest = onClose,
        title = "GNU General Public License v3.0",
        buttons = {
            GlassDialogButton("关闭") { onClose() }
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun LicenseRow(item: LicenseEntry) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { ExternalApp.openUrl(ctx, item.url) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                "${item.version} · ${item.license}",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Text(
            "›",
            style = MaterialTheme.typography.titleMedium,
            color = TextMuted
        )
    }
}
