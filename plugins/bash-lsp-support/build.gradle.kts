import org.jetbrains.intellij.platform.gradle.tasks.PrepareSandboxTask
import org.jetbrains.intellij.platform.gradle.tasks.aware.SplitModeAware

plugins {
    id("org.jetbrains.intellij.platform")
}

group = "org.jetbrains.lsp.samples.bash"
version = "0.0.1"

dependencies {
    intellijPlatform {
        intellijIdea("2026.3") {
            useInstaller = true
        }
        pluginModule(implementation(project(":frontend")))
    }
}

val serverDirectory = "bash-language-server"
val serverSources = layout.projectDirectory.dir("server")
val serverInstallation = layout.buildDirectory.dir(serverDirectory)

val installBashLanguageServer = tasks.register<Exec>("installBashLanguageServer") {
    val manifests = files(serverSources.file("package.json"), serverSources.file("package-lock.json"))
    val installDirectory = serverInstallation.get().asFile
    // Resolve npm with the build's PATH even when a reused Gradle daemon started with a different PATH.
    val npm = if (System.getProperty("os.name").startsWith("Windows")) {
        listOf("cmd", "/c", "npm.cmd")
    }
    else {
        listOf("/usr/bin/env", "npm")
    }

    inputs.files(manifests).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(installDirectory)
    workingDir(installDirectory)
    commandLine(npm + listOf("ci", "--omit=dev", "--ignore-scripts", "--no-bin-links", "--no-audit", "--no-fund"))

    doFirst {
        installDirectory.mkdirs()
        manifests.forEach { it.copyTo(installDirectory.resolve(it.name), overwrite = true) }
    }
}

tasks.withType<PrepareSandboxTask>().configureEach {
    from(installBashLanguageServer) {
        into(pluginName.map { "$it/$serverDirectory" })
        exclude("node_modules/.package-lock.json")
    }
    from(serverSources.dir("licenses")) {
        into(pluginName.map { "$it/$serverDirectory/licenses" })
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
