package io.github.lucasbeluccibellini.nexora.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class AppEntry(
    val component: ComponentName,
    val label: String,
    val icon: ImageBitmap,
) {
    val id: String = component.flattenToString()
}

/** Lê e abre os apps instalados no perfil atual. Perfis de trabalho ainda não aparecem. */
class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val user: UserHandle = Process.myUserHandle()
    private val iconSize =
        (ICON_DP * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

    /** Leitura pesada: chamar fora da thread principal. */
    fun load(): List<AppEntry> {
        val byLabel = Collator.getInstance()
        return launcherApps.getActivityList(null, user)
            .filter { it.componentName.packageName != context.packageName }
            .map { AppEntry(it.componentName, it.label.toString(), it.getBadgedIcon(0).render()) }
            .sortedWith { a, b -> byLabel.compare(a.label, b.label) }
    }

    /** Emite sempre que um app é instalado, atualizado ou removido. */
    fun changes(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) = notifyChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = notifyChange()
            override fun onPackageRemoved(packageName: String, user: UserHandle) = notifyChange()
            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) = notifyChange()

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) = notifyChange()

            private fun notifyChange() {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    fun open(app: AppEntry): Boolean = attempt {
        launcherApps.startMainActivity(app.component, user, null, null)
    }

    fun openInfo(app: AppEntry): Boolean = attempt {
        launcherApps.startAppDetailsActivity(app.component, user, null, null)
    }

    /** O app pode ter sido removido ou desativado entre a listagem e o toque. */
    private fun attempt(action: () -> Unit): Boolean =
        try {
            action()
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }

    private fun Drawable.render(): ImageBitmap {
        val bitmap = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888)
        setBounds(0, 0, iconSize, iconSize)
        draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }

    private companion object {
        const val ICON_DP = 56
    }
}
