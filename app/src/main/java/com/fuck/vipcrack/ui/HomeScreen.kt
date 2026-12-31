@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.fuck.vipcrack.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.rememberScrollState
import com.moriafly.salt.ui.screen.ScreenCard
import com.moriafly.salt.ui.verticalScroll

@Composable
fun HomeScreen(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(contentPadding.calculateTopPadding()))
        Spacer(Modifier.height(14.dp))
        InfoBanner()
        Text(
            text = "适配软件",
            style = SaltTheme.textStyles.sub,
            color = SaltTheme.colors.subText,
            modifier = Modifier.padding(
                start = SaltTheme.dimens.padding * 2,
                end = SaltTheme.dimens.padding * 2,
                top = SaltTheme.dimens.subPadding,
                bottom = SaltTheme.dimens.padding * 0.5f
            )
        )
        AdaptedApps.forEach { app ->
            AdaptedAppCard(app)
        }
        Spacer(Modifier.height(contentPadding.calculateBottomPadding()))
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
