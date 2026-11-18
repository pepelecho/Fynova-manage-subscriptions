package com.trama.fynova.feature.subscriptions

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.ComingSoon
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

@Composable
fun SubscriptionsScreen() {
    Column {
        FynovaHeader(
            title = stringResource(R.string.nav_subscriptions),
            leading = { HeaderIconButton(FynovaIcons.Layers, stringResource(R.string.cd_logo)) },
            actions = {
                HeaderIconButton(FynovaIcons.Search, stringResource(R.string.cd_search))
                HeaderIconButton(FynovaIcons.Tune, stringResource(R.string.cd_filters))
            },
        )
        ComingSoon()
    }
}
