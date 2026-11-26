// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.lsp.samples.nix

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.progress.runBlockingMaybeCancellable
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.eel.path.EelPath
import com.intellij.platform.eel.path.EelPathException
import com.intellij.platform.eel.provider.getEelDescriptor
import com.intellij.platform.eel.provider.toEelApi
import com.intellij.platform.lsp.api.LspClient
import com.intellij.platform.lsp.api.LspIntegrationProvider
import com.intellij.platform.lsp.api.LspIntegrationSettings
import com.intellij.platform.lsp.api.LspPluginServerConfiguration
import com.intellij.platform.lsp.api.ProjectWideLspClientDescriptor
import com.intellij.platform.lsp.api.lsWidget.LspClientWidgetItem
import com.intellij.platform.lsp.impl.createInitializationOptions
import java.nio.file.Path

class NixLspIntegrationProvider : LspIntegrationProvider {
    override fun fileOpened(
        project: Project,
        file: VirtualFile,
        clientStarter: LspIntegrationProvider.LspClientStarter,
    ) {
        val descriptor = NixLspServerDescriptor(project)
        if (descriptor.isSupportedFile(file)) {
            clientStarter.ensureClientStarted(descriptor)
        }
    }

    override fun createWidgetItem(lspClient: LspClient, currentFile: VirtualFile?): LspClientWidgetItem {
        return LspClientWidgetItem(lspClient, currentFile, NixIcons.Nix)
    }
}

private class NixLspServerDescriptor(
    project: Project,
    private val configuration: LspPluginServerConfiguration =
        LspIntegrationSettings.getInstanceOrNull(project)
            ?.getPluginConfiguration(NixLspServerSettingsProvider.SERVER_ID)
            ?: DEFAULT_CONFIGURATION,
) : ProjectWideLspClientDescriptor(project, configuration.name) {
    override fun isSupportedFile(file: VirtualFile): Boolean = configuration.isSupportedFile(file)

    override fun getLanguageId(file: VirtualFile): String = "nix"

    override fun createCommandLine(): GeneralCommandLine {
        return GeneralCommandLine(findNixd().toString()).apply {
            withWorkingDirectory(project.basePath?.let(Path::of))
            addParameters(configuration.arguments)
            configuration.environmentVariables.configureCommandLine(this)
        }
    }

    override fun createInitializationOptions(): Any? = configuration.createInitializationOptions()

    private fun findNixd(): EelPath {
        val host = project.getEelDescriptor()
        val configuredPath = configuration.environmentVariables.variables[NIXD_PATH].orEmpty()
        val executable = if (configuredPath.isBlank()) {
            "nixd"
        }
        else {
            try {
                EelPath.parse(configuredPath, host).toString()
            }
            catch (e: EelPathException) {
                throw ExecutionException("$NIXD_PATH must be an absolute path on the project execution host.", e)
            }
        }
        return runBlockingMaybeCancellable {
            host.toEelApi().exec.findExeFilesInPath(executable).firstOrNull()
        } ?: throw ExecutionException(
            "Could not find an executable at '$executable' on the project execution host. " +
                "Install nixd and add it to PATH, or set $NIXD_PATH to its absolute path in " +
                "Settings | Languages & Frameworks | Language Servers | Nix (nixd) | Environment variables.",
        )
    }
}
