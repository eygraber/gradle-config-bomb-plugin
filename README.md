# Gradle Config Bomb Plugin

A Gradle settings plugin that registers a `configurationBomb` task in every project.
The task fails the build if it is ever configured.

Aurimas Liutikas described the idea in [Configuration Bomb for Eager Task Realization].
This plugin packages it so one line in `settings.gradle.kts` applies it to every project in a build.

## Why

A task added with `tasks.register` is configured only when a build needs it.
Some Gradle APIs undo that laziness and configure every task in the project:

- `tasks.all {}`
- `tasks.getByName`
- `tasks.withType<T> {}` without `configureEach`
- Kotlin collection functions such as `tasks.map {}`

Gradle documents more of them in [Task Configuration Avoidance].

The `configurationBomb` task is never requested, so a lazy build never configures it.
When a build configures it, the build fails, and the stacktrace points at the code that realized every task.

## Usage

Apply the plugin in `settings.gradle.kts`:

```kotlin
plugins {
  id("com.eygraber.gradle-config-bomb") version "0.1.0"
}
```

The plugin registers the task in every project of the build.
No further configuration is needed.

## When the task is not registered

The plugin does not register the task in these cases:

- The requested task is `tasks` or `<path>:tasks`. The task report configures every task by design.
- The `idea.sync.active` system property is set. IDE sync configures every task.

## Compatibility

The plugin is compatible with the [configuration cache] and [isolated projects].

## Credit

The idea and the name come from [Aurimas Liutikas].

[Aurimas Liutikas]: https://www.liutikas.net
[Configuration Bomb for Eager Task Realization]: https://www.liutikas.net/2026/08/25/Configuration-Bomb.html
[configuration cache]: https://docs.gradle.org/current/userguide/configuration_cache.html
[isolated projects]: https://docs.gradle.org/current/userguide/isolated_projects.html
[Task Configuration Avoidance]: https://docs.gradle.org/current/userguide/task_configuration_avoidance.html
