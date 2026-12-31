@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.fuck.vipcrack.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.fuck.vipcrack.BuildConfig
import com.fuck.vipcrack.core.ScopePolicy
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemLabelValueContainer
import com.moriafly.salt.ui.ItemOuterLargeTitle
import com.moriafly.salt.ui.LabelValue
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.rememberScrollState
import com.moriafly.salt.ui.screen.BasicScreen
import com.moriafly.salt.ui.screen.ScreenCard
import com.moriafly.salt.ui.verticalScroll

@Composable
fun HomeScreen(contentPadding: PaddingValues) {
    BasicScreen(
        actionButton = null,
        title = "VIPCrack",
        contentPadding = contentPadding
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(padding.calculateTopPadding()))
            ItemOuterLargeTitle(
                text = "VIPCrack",
                sub = "v${BuildConfig.VERSION_NAME} · LSPosed 本地模块"
            )
            ScreenCard(header = "模块概览") {
                Text(
                    text = "所有能力仅为客户端本地状态改写，不提供服务端权益，不修改远程接口。",
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.innerPadding()
                )
                ItemLabelValueContainer {
                    LabelValue(label = "适配软件", value = "${AdaptedApps.size} 个")
                    LabelValue(
                        label = "静态作用域",
                        value = "${ScopePolicy.PACKAGES.size} 个固定包名"
                    )
                    LabelValue(label = "框架", value = "libxposed API 102")
                }
            }
            AdaptedApps.forEach { app ->
                AdaptedAppCard(app)
            }
            Spacer(Modifier.height(padding.calculateBottomPadding()))
        }
    }
}

@Composable
private fun AdaptedAppCard(app: AdaptedApp) {
    ScreenCard(header = app.name) {
        Column(modifier = Modifier.innerPadding()) {
            Text(
                text = app.name,
                style = SaltTheme.textStyles.main
            )
            Spacer(Modifier.height(SaltTheme.dimens.subPadding / 2))
            Text(
                text = app.packageName,
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(SaltTheme.dimens.subPadding))
            Text(
                text = "适配版本 ${app.version}",
                style = SaltTheme.textStyles.main,
                color = SaltTheme.colors.highlight
            )
        }
        ItemDivider()
        Column(modifier = Modifier.innerPadding()) {
            Text(
                text = "已破解功能",
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText
            )
        }
        app.features.forEachIndexed { index, feature ->
            Text(
                text = feature,
                style = SaltTheme.textStyles.main,
                modifier = Modifier.innerPadding()
            )
            if (index != app.features.lastIndex) {
                ItemDivider()
            }
        }
    }
}
