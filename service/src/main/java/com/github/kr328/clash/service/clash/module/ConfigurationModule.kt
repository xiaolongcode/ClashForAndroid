package com.github.kr328.clash.service.clash.module

import android.app.Service
import android.system.Os
import com.github.kr328.clash.service.CustomDirectRules
import java.io.File
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.service.StatusProvider
import com.github.kr328.clash.service.data.ImportedDao
import com.github.kr328.clash.service.data.SelectionDao
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.util.sendProfileLoaded
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.selects.select
import java.util.*

class ConfigurationModule(service: Service) : Module<ConfigurationModule.LoadException>(service) {
    data class LoadException(val message: String)

    private val store = ServiceStore(service)
    private val reload = Channel<Unit>(Channel.CONFLATED)

    private fun removeRuntimeDirectory(dir: File) {
        // Children are only a generated config file and symlinks; never recurse into links.
        dir.listFiles()?.forEach { it.delete() }
        dir.delete()
    }

    override suspend fun run() {
        val broadcasts = receiveBroadcast {
            addAction(Intents.ACTION_PROFILE_CHANGED)
            addAction(Intents.ACTION_OVERRIDE_CHANGED)
        }

        var loaded: UUID? = null
        var activeRuntime: File? = null

        reload.trySend(Unit)

        while (true) {
            val changed: UUID? = select {
                broadcasts.onReceive {
                    if (it.action == Intents.ACTION_PROFILE_CHANGED)
                        UUID.fromString(it.getStringExtra(Intents.EXTRA_UUID))
                    else
                        null
                }
                reload.onReceive {
                    null
                }
            }

            try {
                val current = store.activeProfile
                    ?: throw NullPointerException("No profile selected")

                if (current == loaded && changed != null && changed != loaded)
                    continue

                loaded = current

                val active = ImportedDao().queryByUUID(current)
                    ?: throw NullPointerException("No profile selected")

                Clash.setAgeSecretKey(active.ageSecretKey?.takeIf { it.isNotBlank() })

                val original = service.importedDir.resolve(active.uuid.toString())
                val rules = store.directRulesText.lineSequence().filter { it.isNotBlank() }.toList()
                var nextRuntime: File? = null
                try {
                    val loadDir = if (rules.isEmpty()) original else {
                        val base = service.filesDir.resolve("direct-rule-runtime")
                        check(base.exists() || base.mkdirs()) { "Cannot create rules runtime directory" }
                        val dir = File(base, UUID.randomUUID().toString())
                        check(dir.mkdir()) { "Cannot create rules runtime profile" }
                        nextRuntime = dir
                        val yaml = original.resolve("config.yaml").readText(Charsets.UTF_8)
                        dir.resolve("config.yaml").writeText(CustomDirectRules.prepend(yaml, rules), Charsets.UTF_8)
                        val children = original.listFiles() ?: error("Cannot read profile files")
                        children.filter { it.name != "config.yaml" }.forEach {
                            Os.symlink(it.absolutePath, dir.resolve(it.name).absolutePath)
                        }
                        dir
                    }
                    Clash.load(loadDir).await()
                } catch (e: Exception) {
                    nextRuntime?.let(::removeRuntimeDirectory)
                    throw e
                }
                activeRuntime?.let(::removeRuntimeDirectory)
                activeRuntime = nextRuntime

                val remove = SelectionDao().querySelections(active.uuid)
                    .filterNot { Clash.patchSelector(it.proxy, it.selected) }
                    .map { it.proxy }

                SelectionDao().removeSelections(active.uuid, remove)

                StatusProvider.currentProfile = active.name

                service.sendProfileLoaded(current)

                Log.d("Profile ${active.name} loaded")
            } catch (e: Exception) {
                return enqueueEvent(LoadException(e.message ?: "Unknown"))
            }
        }
    }
}
