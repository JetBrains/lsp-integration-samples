plugins {
    id("org.jetbrains.intellij.platform.module")
    id("org.jetbrains.kotlin.jvm")
}

dependencies {
    intellijPlatform {
        bundledModule("intellij.libraries.eclipse.lsp4j")
        bundledModule("intellij.libraries.kotlinx.coroutines.core")
        bundledModule("intellij.platform.eel.provider")
        bundledModule("intellij.platform.frontend")
        bundledModule("intellij.platform.lsp")
        bundledModule("intellij.platform.lsp.impl")
    }
}
