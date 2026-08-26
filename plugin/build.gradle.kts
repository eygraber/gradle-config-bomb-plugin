import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

// The `kotlin-dsl` plugin pins the Kotlin Gradle plugin on this project's buildscript classpath to
// Gradle's embedded Kotlin version, which lags behind the version we run. Align it with the project's
// Kotlin version so this build script compiles against the same API the plugin uses at runtime
// (the `abiValidation` DSL below only exists in the newer API).
buildscript {
  configurations.classpath {
    resolutionStrategy.eachDependency {
      if(requested.group == "org.jetbrains.kotlin" && requested.name.startsWith("kotlin-gradle-plugin")) {
        useVersion(libs.versions.kotlin.get())
      }
    }
  }
}

plugins {
  `kotlin-dsl`
  alias(libs.plugins.conventionsKotlin)
  alias(libs.plugins.conventionsDetekt)
  alias(libs.plugins.conventionsPublishToMavenCentral)
  alias(libs.plugins.dependencyAnalysis)
}

kotlin {
  @OptIn(ExperimentalAbiValidation::class)
  abiValidation()
}

gradlePlugin {
  plugins {
    create("configBomb") {
      id = "com.eygraber.gradle-config-bomb"
      implementationClass = "com.eygraber.config.bomb.ConfigBombPlugin"
    }
  }
}

dependencies {
  testImplementation(gradleTestKit())
  testImplementation(libs.test.junit)
  testImplementation(libs.test.kotest.assertions.core)
}
