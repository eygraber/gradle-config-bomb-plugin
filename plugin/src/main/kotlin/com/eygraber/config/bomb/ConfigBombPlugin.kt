package com.eygraber.config.bomb

import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.initialization.Settings

class ConfigBombPlugin : Plugin<Settings> {
  override fun apply(target: Settings) {
    val isTaskReport = target.gradle.startParameter.taskNames.any { it == "tasks" || it.endsWith(":tasks") }
    if(isTaskReport) return

    val isIdeSync = target.providers.systemProperty("idea.sync.active").isPresent
    if(isIdeSync) return

    target.gradle.lifecycle.beforeProject {
      tasks.register("configurationBomb") {
        throw GradleException(
          "This task should never be configured. If this is thrown, some code in the build " +
            "eagerly realized all tasks via a non-lazy API. Check the stacktrace for the culprit.",
        )
      }
    }
  }
}
