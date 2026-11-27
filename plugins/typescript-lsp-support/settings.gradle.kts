import org.jetbrains.intellij.platform.gradle.extensions.intellijPlatform

rootProject.name = "typescript-lsp-support"

pluginManagement {
    repositories {
        maven("https://central.sonatype.com/repository/maven-snapshots/")
        mavenCentral()
        gradlePluginPortal()
        maven("https://packages.jetbrains.team/maven/p/ij/intellij-dependencies/")
    }

    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.3.20"
        id("org.jetbrains.changelog") version "2.5.0"
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("org.jetbrains.intellij.platform.settings") version "2.20.1"
}

dependencyResolutionManagement {
    // Configure all projects' repositories
    repositories {
        mavenCentral()

        // IntelliJ Platform Gradle Plugin Repositories Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-repositories-extension.html
        intellijPlatform {
            defaultRepositories()
        }
        //https://github.com/microsoft/TypeScript/releases/download/v7.0.2/typescript-win32-x64.tgz

        ivy {
            name = "releases"
            setUrl("https://github.com")
            patternLayout {
                artifact("[organization]/TypeScript/releases/download/v[revision]/[artifact]-[classifier].[ext]")
            }
            metadataSources { artifact() }
            content {
                includeGroup("microsoft")
            }
        }
    }
}

include("frontend")
