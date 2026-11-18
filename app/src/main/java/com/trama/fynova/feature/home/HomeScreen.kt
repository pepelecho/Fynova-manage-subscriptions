package com.trama.fynova.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.ComingSoon
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

@Composable
fun HomeScreen() {
    Column {
        FynovaHeader(
            title = stringResource(R.string.nav_home),
            leading = { HeaderIconButton(FynovaIcons.Layers, stringResource(R.string.cd_logo)) },
            actions = { HeaderIconButton(FynovaIcons.Bell, stringResource(R.string.cd_notifications)) },
        )
        ComingSoon()
    }
}
