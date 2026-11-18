package com.trama.fynova.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.ComingSoon
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

@Composable
fun SettingsScreen() {
    Column {
        FynovaHeader(
            title = stringResource(R.string.nav_settings),
            leading = { HeaderIconButton(FynovaIcons.Layers, stringResource(R.string.cd_logo)) },
        )
        ComingSoon()
    }
}
