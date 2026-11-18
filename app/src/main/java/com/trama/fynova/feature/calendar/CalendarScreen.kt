package com.trama.fynova.feature.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.ComingSoon
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

@Composable
fun CalendarScreen() {
    Column {
        FynovaHeader(
            title = stringResource(R.string.nav_calendar),
            leading = { HeaderIconButton(FynovaIcons.Layers, stringResource(R.string.cd_logo)) },
            actions = { HeaderIconButton(FynovaIcons.Calendar, stringResource(R.string.cd_calendar_today)) },
        )
        ComingSoon()
    }
}
