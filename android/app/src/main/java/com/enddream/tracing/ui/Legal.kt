package com.enddream.tracing.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val TERMS_URL = "https://enddream-zm.github.io/legal/tracing/terms"
const val PRIVACY_URL = "https://enddream-zm.github.io/legal/tracing/privacy"

fun openUrl(ctx: Context, url: String) {
    runCatching {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
fun LegalConsentScreen(
    onAgree: () -> Unit,
    onDecline: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    "用户协议与隐私政策",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .height(300.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "欢迎使用追迹。在使用前，请阅读并同意以下条款：\n\n" +
                            "1. 追迹是公交与地铁信息查询工具，实时到站、首末班、票价等数据仅供出行参考，不作为出行决策的唯一依据。\n\n" +
                            "2. 附近站点等功能需要定位权限，位置信息仅用于查询附近站点与计算距离；你可以拒绝授权，线路查询、时刻表、收藏等功能仍可正常使用。\n\n" +
                            "3. 定位由高德开放平台定位 SDK 提供，其收集的信息范围见《隐私政策》。\n\n" +
                            "4. 导航由你设备上已安装的第三方地图应用提供，追迹只负责跳转。\n\n" +
                            "5. 数据来自掌上公交、高德地图等第三方，开发者不对数据的准确性、完整性作出保证。\n\n" +
                            "点击下方链接可查看完整条款。",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(ctx, TERMS_URL) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "《用户协议》",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "查看 ›",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(ctx, PRIVACY_URL) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "《隐私政策》",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "查看 ›",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassDialogButton("不同意") { onDecline() }
                    Spacer(Modifier.weight(1f))
                    GlassDialogButton("同意并继续") { onAgree() }
                }
            }
        }
    }
}
