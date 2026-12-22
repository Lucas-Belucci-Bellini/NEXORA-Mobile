package io.github.lucasbeluccibellini.nexora.launcher

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date

/** O que se pode fazer com um app, na tela inicial ou na lista. */
private class AppActions(
    val open: (AppEntry) -> Unit,
    val info: (AppEntry) -> Unit,
    val toggleFavorite: (AppEntry) -> Unit,
)

@Composable
fun LauncherScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openFailed = stringResource(R.string.open_failed)
    val favoritesFull = stringResource(R.string.favorites_full, MAX_FAVORITES)
    fun report(success: Boolean, message: String) {
        if (!success) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val actions = AppActions(
        open = { report(viewModel.open(it), openFailed) },
        info = { report(viewModel.openInfo(it), openFailed) },
        toggleFavorite = { report(viewModel.toggleFavorite(it), favoritesFull) },
    )

    // O papel de parede aparece por trás; o véu escuro mantém o texto legível.
    val veil = MaterialTheme.colorScheme.background.copy(alpha = if (state.drawerOpen) 0.94f else 0.55f)
    Box(Modifier.fillMaxSize().background(veil)) {
        if (state.drawerOpen) {
            AppDrawer(state, actions, viewModel::search, viewModel::closeDrawer)
        } else {
            Home(state, actions, viewModel::openDrawer)
        }
    }
}

@Composable
private fun Home(state: HomeState, actions: AppActions, openDrawer: () -> Unit) {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(true) }
    LifecycleResumeEffect(context) {
        isDefault = context.isDefaultHome()
        onPauseOrDispose { }
    }
    // Na tela inicial de verdade não há para onde voltar.
    BackHandler(enabled = isDefault) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -SWIPE_DISTANCE.toPx()) openDrawer() },
                ) { _, amount -> dragged += amount }
            }
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Clock()
        if (!isDefault) {
            TextButton(onClick = { context.openHomeSettings() }) {
                Text(stringResource(R.string.set_default))
            }
        }
        Spacer(Modifier.weight(1f))
        if (state.favorites.isEmpty()) {
            if (!state.loading) {
                Text(
                    text = stringResource(R.string.favorites_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                state.favorites.forEach { app ->
                    AppTile(app, isFavorite = true, actions = actions, modifier = Modifier.weight(1f, fill = false))
                }
            }
        }
        TextButton(onClick = openDrawer, modifier = Modifier.padding(top = 16.dp)) {
            Text(stringResource(R.string.all_apps))
        }
    }
}

@Composable
private fun Clock() {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = Date()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        context.registerReceiver(receiver, filter)
        onDispose { context.unregisterReceiver(receiver) }
    }
    val locale = LocalConfiguration.current.locales[0]
    val datePattern = remember(locale) { DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM") }
    Column(
        modifier = Modifier.padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = DateFormat.getTimeFormat(context).format(now),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = SimpleDateFormat(datePattern, locale).format(now),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AppDrawer(
    state: HomeState,
    actions: AppActions,
    search: (String) -> Unit,
    close: () -> Unit,
) {
    BackHandler(onBack = close)
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = state.query,
            onValueChange = search,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            label = { Text(stringResource(R.string.search_apps)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(
                onGo = { if (state.query.isNotBlank()) state.results.firstOrNull()?.let(actions.open) },
            ),
        )
        if (state.results.isEmpty()) {
            Text(
                text = stringResource(if (state.loading) R.string.loading_apps else R.string.no_results),
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        LazyVerticalGrid(columns = GridCells.Adaptive(88.dp), modifier = Modifier.fillMaxSize()) {
            items(state.results, key = { it.id }) { app ->
                AppTile(app, isFavorite = app.id in state.favoriteIds, actions = actions)
            }
        }
    }
}

@Composable
private fun AppTile(
    app: AppEntry,
    isFavorite: Boolean,
    actions: AppActions,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.app_options),
                    onLongClick = { menuOpen = true },
                    onClick = { actions.open(app) },
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // O nome logo abaixo já é lido pelo leitor de tela.
            Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(52.dp))
            Text(
                text = app.label,
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (isFavorite) R.string.unpin else R.string.pin)) },
                onClick = {
                    menuOpen = false
                    actions.toggleFavorite(app)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_info)) },
                onClick = {
                    menuOpen = false
                    actions.info(app)
                },
            )
        }
    }
}

private val SWIPE_DISTANCE = 64.dp

private fun Context.isDefaultHome(): Boolean {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val current = packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
    return current?.activityInfo?.packageName == packageName
}

private fun Context.openHomeSettings() {
    try {
        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
