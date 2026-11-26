import org.jetbrains.intellij.platform.gradle.tasks.PrepareSandboxTask
import org.jetbrains.intellij.platform.gradle.tasks.aware.SplitModeAware

plugins {
    id("org.jetbrains.intellij.platform")
}

group = "org.jetbrains.lsp.samples.nix"
version = "1.0.0"

dependencies {
    intellijPlatform {
        intellijIdea("2026.3") {
            useInstaller = true
        }
        bundledPlugin("org.jetbrains.plugins.textmate")
        pluginModule(implementation(project(":frontend")))
    }
}

tasks.withType<PrepareSandboxTask>().configureEach {
    from(layout.projectDirectory.dir("bundles")) {
        into(pluginName.map { "$it/bundles" })
    }
}

intellijPlatform {
    pluginInstallationTarget = SplitModeAware.PluginInstallationTarget.FRONTEND

    pluginConfiguration {
        ideaVersion {
            sinceBuild = "263.7307"
        }
    }
}
