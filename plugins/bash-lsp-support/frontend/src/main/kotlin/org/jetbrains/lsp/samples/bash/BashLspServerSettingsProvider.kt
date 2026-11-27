// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.lsp.samples.bash

import com.intellij.platform.lsp.api.LspIntegrationProvider
import com.intellij.platform.lsp.api.LspIntegrationSettingsProvider
import com.intellij.platform.lsp.api.LspPluginServerConfiguration

class BashLspServerSettingsProvider : LspIntegrationSettingsProvider {
    override val serverId: String = SERVER_ID
    override val integrationProviderClass: Class<out LspIntegrationProvider> = BashLspIntegrationProvider::class.java
    override val defaultConfiguration: LspPluginServerConfiguration = DEFAULT_CONFIGURATION

    companion object {
        const val SERVER_ID: String = "bash-language-server"
    }
}

internal val DEFAULT_CONFIGURATION = LspPluginServerConfiguration(
    name = "Bash Language Server",
    filePatterns = listOf("*.sh", "*.bash", ".bashrc", ".bash_profile", ".bash_login", ".bash_logout", ".bash_aliases"),
)
