package com.carbonvpn.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.logs_title
import com.carbonvpn.app.shared.resources.subs_title
import com.carbonvpn.app.ui.home.LogPanel
import com.carbonvpn.app.ui.servers.SubscriptionsPanel
import com.carbonvpn.app.ui.settings.SettingsArts
import com.carbonvpn.app.ui.settings.SettingsHeader
import com.carbonvpn.app.ui.settings.SettingsPageScaffold
import org.jetbrains.compose.resources.stringResource

@Composable
fun SubscriptionsTabPage(
    repository: ConfigRepository,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    delayTestUrl: String = "",
    detectServerLocation: Boolean = false,
) {
    if (com.carbonvpn.app.ui.noir.Noir.active) {
        Column(modifier.fillMaxSize().padding(contentPadding)) {
            // Title directly under the status bar, like Home (Amir
            // 2026-12-29): NoirTopBar reserves an empty 48dp back/actions
            // row that left this page's top blank.
            androidx.compose.material3.Text(
                stringResource(Res.string.subs_title),
                style = com.carbonvpn.app.ui.noir.NoirType.hero(24.sp),
                color = com.carbonvpn.app.ui.noir.Noir.colors.text,
                maxLines = 1,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
            )
            Column(
                Modifier.fillMaxWidth().weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 120.dp),
            ) {
                SubscriptionsPanel(
                    repository = repository,
                    onImported = {},
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    delayTestUrl = delayTestUrl,
                    detectServerLocation = detectServerLocation,
                )
            }
        }
        return
    }
    SettingsPageScaffold(
        title = stringResource(Res.string.subs_title),
        art = SettingsArts.Update,
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        SubscriptionsPanel(
            repository = repository,
            onImported = {},
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            delayTestUrl = delayTestUrl,
            detectServerLocation = detectServerLocation,
        )
    }
}

@Composable
fun LogsTabPage(contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    if (com.carbonvpn.app.ui.noir.Noir.active) {
        Column(modifier.fillMaxSize().padding(contentPadding)) {
            com.carbonvpn.app.ui.noir.NoirTopBar(title = stringResource(Res.string.logs_title))
            Spacer(Modifier.height(10.dp))
            LogPanel(Modifier.fillMaxWidth().weight(1f).padding(start = 16.dp, end = 16.dp, bottom = 12.dp), fill = true, showTitle = false)
        }
        return
    }
    Column(modifier.fillMaxSize().padding(contentPadding)) {
        Spacer(Modifier.height(8.dp))
        SettingsHeader(title = stringResource(Res.string.logs_title), art = SettingsArts.Ssh, scroll = rememberScrollState())
        Spacer(Modifier.height(6.dp))
        LogPanel(Modifier.fillMaxWidth().weight(1f).padding(start = 16.dp, end = 16.dp, bottom = 12.dp), fill = true, showTitle = false)
    }
}
