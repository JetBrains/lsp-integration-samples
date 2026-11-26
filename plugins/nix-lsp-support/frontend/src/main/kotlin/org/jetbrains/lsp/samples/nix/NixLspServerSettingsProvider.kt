// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.lsp.samples.nix

import com.intellij.platform.lsp.api.LspIntegrationProvider
import com.intellij.platform.lsp.api.LspIntegrationSettingsProvider
import com.intellij.platform.lsp.api.LspPluginServerConfiguration
import com.intellij.platform.lsp.api.LspServerEnvironmentData

class NixLspServerSettingsProvider : LspIntegrationSettingsProvider {
    override val serverId: String = SERVER_ID
    override val integrationProviderClass: Class<out LspIntegrationProvider> = NixLspIntegrationProvider::class.java
    override val defaultConfiguration: LspPluginServerConfiguration = DEFAULT_CONFIGURATION

    companion object {
        const val SERVER_ID: String = "nix-nixd"
    }
}

internal const val NIXD_PATH = "NIXD_PATH"

internal val DEFAULT_CONFIGURATION = LspPluginServerConfiguration(
    name = "Nix (nixd)",
    filePatterns = listOf("*.nix"),
    environmentVariables = LspServerEnvironmentData(variables = mapOf(NIXD_PATH to "")),
)
