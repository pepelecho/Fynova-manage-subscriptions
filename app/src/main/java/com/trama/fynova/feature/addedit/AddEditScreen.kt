package com.trama.fynova.feature.addedit

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.ComingSoon
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

@Composable
fun AddEditScreen(onBack: () -> Unit) {
    Column {
        FynovaHeader(
            title = stringResource(R.string.title_add_subscription),
            leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) },
        )
        ComingSoon()
    }
}
