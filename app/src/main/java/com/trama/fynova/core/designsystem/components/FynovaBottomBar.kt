package com.trama.fynova.core.designsystem.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.ContentMaxWidth
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.LimitFontScale
import com.trama.fynova.core.designsystem.icons.FynovaIcons

/** Las cuatro secciones con pestaña propia. "Añadir" no es una pestaña: abre el formulario. */
enum class MainTab(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.nav_home, FynovaIcons.Home),
    Subscriptions("subscriptions", R.string.nav_subscriptions, FynovaIcons.Layers),
    Calendar("calendar", R.string.nav_calendar, FynovaIcons.Calendar),
    Settings("settings", R.string.nav_settings, FynovaIcons.Settings);

    companion object {
        fun fromRoute(route: String?): MainTab? = entries.firstOrNull { it.route == route }
    }
}

private val BarShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val AddButtonSize = 58.dp
private val AddButtonLift = 20.dp

@Composable
fun FynovaBottomBar(
    selected: MainTab?,
    onTabClick: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Letra limitada y ancho máximo: en una tablet la barra no reparte las pestañas por toda la pantalla.
    LimitFontScale(1.0f) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    Box(Modifier.widthIn(max = ContentMaxWidth)) {
        Row(
            Modifier
                .padding(top = AddButtonLift)
                .shadow(10.dp, BarShape, ambientColor = Color(0x330A3BE8), spotColor = Color(0x330A3BE8))
                .background(MaterialTheme.colorScheme.surface, BarShape)
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(MainTab.Home, selected, onTabClick, Modifier.weight(0.95f))
            TabItem(MainTab.Subscriptions, selected, onTabClick, Modifier.weight(1.45f))
            Box(Modifier.weight(0.85f)) // hueco del botón central
            TabItem(MainTab.Calendar, selected, onTabClick, Modifier.weight(1.1f))
            TabItem(MainTab.Settings, selected, onTabClick, Modifier.weight(1.3f))
        }
        AddButton(onAddClick, Modifier.align(Alignment.TopCenter))
    }
    }
    }
}

@Composable
private fun RowScope.TabItem(
    tab: MainTab,
    selected: MainTab?,
    onClick: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSelected = tab == selected
    val color = if (isSelected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.textSecondary
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(if (isSelected) FynovaTheme.colors.accentContainer else Color.Transparent)
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onClick(tab) }
                .semantics { this.selected = isSelected }
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
            Text(
                stringResource(tab.label),
                color = color,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.nav_add)
    Column(
        modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(AddButtonSize)
                .shadow(10.dp, CircleShape, ambientColor = Color(0x660A3BE8), spotColor = Color(0x660A3BE8))
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(FynovaIcons.Add, contentDescription = label, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
        }
        Text(label, color = FynovaTheme.colors.textSecondary, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp)
    }
}
