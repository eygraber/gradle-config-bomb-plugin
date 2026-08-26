package com.eygraber.config.bomb

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.gradle.testkit.runner.GradleRunner
import org.intellij.lang.annotations.Language
import org.junit.ClassRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Properties

class ConfigBombPluginTest {
  @get:Rule
  val testProjectDir = TemporaryFolder()

  @Test
  fun `a lazy build succeeds`() {
    writeBuildFiles(
      """
      |tasks.register("lazy") {
      |  doLast { println("lazy ran") }
      |}
      |
      |tasks.withType<Task>().configureEach {}
      """.trimMargin(),
    )

    val result = runGradle("lazy")

    result.output shouldContain "lazy ran"
    result.output shouldNotContain "This task should never be configured"

    ensureConfigurationCacheReuse("lazy")
  }

  @Test
  fun `eager realization fails the build`() {
    writeBuildFiles("tasks.all {}")

    val result = runGradleAndFail("help")

    result.output shouldContain "This task should never be configured"
  }

  @Test
  fun `eager realization in a subproject fails the build`() {
    writeBuildFiles(
      subprojectBuildGradleContent = "tasks.map { it.name }",
    )

    val result = runGradleAndFail("help")

    result.output shouldContain "This task should never be configured"
  }

  @Test
  fun `eager realization fails the build with isolated projects`() {
    writeBuildFiles(
      subprojectBuildGradleContent = "tasks.all {}",
      isolatedProjects = true,
    )

    val result = runGradleAndFail("help")

    result.output shouldContain "This task should never be configured"
  }

  @Test
  fun `a lazy build succeeds with isolated projects`() {
    writeBuildFiles(isolatedProjects = true)

    runGradle("help")

    ensureConfigurationCacheReuse("help")
  }

  @Test
  fun `the task report does not fail`() {
    writeBuildFiles()

    val result = runGradle("tasks", "--all")

    result.output shouldNotContain "configurationBomb"
  }

  @Test
  fun `the task report in a subproject does not fail`() {
    writeBuildFiles()

    val result = runGradle(":sub:tasks", "--all")

    result.output shouldNotContain "configurationBomb"
  }

  @Test
  fun `ide sync does not fail`() {
    writeBuildFiles("tasks.all {}")

    val result = runGradle("help", "-Didea.sync.active=true")

    result.output shouldNotContain "This task should never be configured"
  }

  private fun ensureConfigurationCacheReuse(task: String) {
    val result = runGradle(task)

    result.output shouldContain "Reusing configuration cache."
  }

  private fun runGradle(vararg args: String) = gradleRunner(*args).build()

  private fun runGradleAndFail(vararg args: String) = gradleRunner(*args).buildAndFail()

  private fun gradleRunner(vararg args: String) =
    GradleRunner
      .create()
      .withProjectDir(testProjectDir.root)
      .withArguments(*arrayOf(*args, "--info"))
      .withPluginClasspath()
      .withTestKitDir(testKitDir.root)

  @Suppress("UnnamedParameterUse")
  private fun writeBuildFiles(
    @Language("kotlin")
    buildGradleContent: String = "",
    @Language("kotlin")
    subprojectBuildGradleContent: String = "",
    isolatedProjects: Boolean = false,
  ) {
    Properties().apply {
      set("org.gradle.caching", "false")
      set("org.gradle.parallel", "true")
      set("org.gradle.configuration-cache", "true")
      set("org.gradle.configuration-cache.parallel", "true")
      if(isolatedProjects) {
        set("org.gradle.unsafe.isolated-projects", "true")
      }
      testProjectDir.newFile("gradle.properties").outputStream().use {
        store(it, null)
      }
    }

    testProjectDir.newFile("settings.gradle.kts").writeText(
      """
      |plugins {
      |  id("com.eygraber.gradle-config-bomb")
      |}
      |
      |rootProject.name = "test-project"
      |
      |include(":sub")
      """.trimMargin(),
    )

    testProjectDir.newFile("build.gradle.kts").writeText(buildGradleContent)

    val subprojectDir = testProjectDir.newFolder("sub")
    File(subprojectDir, "build.gradle.kts").writeText(subprojectBuildGradleContent)
  }

  companion object {
    @get:ClassRule
    @JvmStatic
    val testKitDir = TemporaryFolder()
  }
}
