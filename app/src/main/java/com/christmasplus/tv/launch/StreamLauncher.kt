package com.christmasplus.tv.launch

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import com.christmasplus.tv.data.Source
import com.christmasplus.tv.data.youTubeId

sealed interface LaunchResult {
    /** The service app opened straight to the title. */
    data object DeepLinked : LaunchResult
    /** The service app opened, but on its home screen (it ignored the link). */
    data class OpenedApp(val service: StreamingService) : LaunchResult
    /** The service's app isn't on this device. */
    data class NotInstalled(val service: StreamingService) : LaunchResult
    data class Failed(val service: StreamingService) : LaunchResult
}

/**
 * Hands a title off to the right streaming app. Nothing is played inside Christmas+;
 * every link goes to the official app on the TV.
 */
class StreamLauncher(private val context: Context) {

    private val pm: PackageManager get() = context.packageManager

    fun installedPackage(service: StreamingService): String? =
        service.packages.firstOrNull { isPackageInstalled(it) }

    fun isInstalled(service: StreamingService): Boolean = installedPackage(service) != null

    private fun isPackageInstalled(pkg: String): Boolean = try {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(pkg, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun launch(source: Source): LaunchResult {
        val service = Services[source.service]
        val pkg = installedPackage(service) ?: return LaunchResult.NotInstalled(service)

        for (intent in deepLinkIntents(source, pkg)) {
            if (tryStart(intent)) return LaunchResult.DeepLinked
        }
        // The app is installed but didn't accept the link: open it so the user can search.
        val launch = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        if (launch != null && tryStart(launch)) return LaunchResult.OpenedApp(service)
        return LaunchResult.Failed(service)
    }

    fun openInAppstore(service: StreamingService) {
        val pkg = service.appstoreId
        val tries = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("amzn://apps/android?p=$pkg")),
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")),
        )
        tries.firstOrNull { tryStart(it) }
    }

    private fun deepLinkIntents(source: Source, pkg: String): List<Intent> {
        val url = source.url
        val list = mutableListOf<Intent>()
        when (source.service) {
            "netflix" -> {
                if ("/watch/" in url) {
                    // An episode link: hand the exact episode to the Netflix app.
                    list += Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg).putExtra("source", "30")
                }
                val id = Regex("""netflix\.com/(?:[a-z-]+/)?(?:title|watch)/(\d+)""").find(url)?.groupValues?.get(1)
                if (id != null) {
                    // Format used by Netflix's own TV app (as used by universal remotes).
                    list += Intent(Intent.ACTION_VIEW, Uri.parse("netflix://title/$id"))
                        .setComponent(ComponentName(pkg, "com.netflix.ninja.MainActivity"))
                        .putExtra("source", "30")
                    list += Intent(Intent.ACTION_VIEW, Uri.parse("netflix://title/$id"))
                        .setPackage(pkg).putExtra("source", "30")
                    list += Intent(Intent.ACTION_VIEW, Uri.parse("https://www.netflix.com/title/$id"))
                        .setPackage(pkg).putExtra("source", "30")
                }
            }
            "youtube" -> {
                val id = youTubeId(url)
                list += Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg)
                if (id != null) {
                    list += Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$id")).setPackage(pkg)
                    list += Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$id")).setPackage(pkg)
                }
            }
        }
        list += Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg)
        return list.map { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    }

    private fun tryStart(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            if (intent.component == null && intent.resolveActivity(pm) == null) return false
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            Log.w("StreamLauncher", "Not allowed to start $intent", e)
            false
        }
    }
}
