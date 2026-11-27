// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.lsp.samples.bash

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.progress.runBlockingMaybeCancellable
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.eel.EelPathBoundDescriptor
import com.intellij.platform.eel.isLinux
import com.intellij.platform.eel.isMac
import com.intellij.platform.eel.provider.LocalEelDescriptor
import com.intellij.platform.eel.provider.asEelPath
import com.intellij.platform.eel.provider.getEelDescriptor
import com.intellij.platform.eel.provider.getRemoteProjectBaseNioPath
import com.intellij.platform.eel.provider.toEelApi
import com.intellij.platform.lsp.api.LspIntegrationProvider
import com.intellij.platform.lsp.api.LspIntegrationSettings
import com.intellij.platform.lsp.api.LspPluginServerConfiguration
import com.intellij.platform.lsp.api.ProjectWideLspClientDescriptor
import com.intellij.platform.lsp.impl.createInitializationOptions
import com.intellij.platform.lsp.impl.nodeRuntime.withNodeRuntimeEnsured
import org.eclipse.lsp4j.InitializeParams
import org.eclipse.lsp4j.WorkspaceFolder
import java.net.URI

class BashLspIntegrationProvider : LspIntegrationProvider {
    override fun fileOpened(
        project: Project,
        file: VirtualFile,
        clientStarter: LspIntegrationProvider.LspClientStarter,
    ) {
        val descriptor = BashLspServerDescriptor(project)
        if (!descriptor.isSupportedFile(file)) return

        if (project.getEelDescriptor() is LocalEelDescriptor) {
            withNodeRuntimeEnsured(project) { clientStarter.ensureClientStarted(descriptor) }
        }
        else {
            clientStarter.ensureClientStarted(descriptor)
        }
    }
}

private class BashLspServerDescriptor(
    project: Project,
    private val configuration: LspPluginServerConfiguration =
        LspIntegrationSettings.getInstanceOrNull(project)
            ?.getPluginConfiguration(BashLspServerSettingsProvider.SERVER_ID)
            ?: DEFAULT_CONFIGURATION,
) : ProjectWideLspClientDescriptor(project, configuration.name) {
    override fun isSupportedFile(file: VirtualFile): Boolean = configuration.isSupportedFile(file)

    override fun getLanguageId(file: VirtualFile): String = "shellscript"

    override fun createCommandLine(): GeneralCommandLine {
        val commandLine = GeneralCommandLine().apply {
            withWorkDirectory(getExecutionHostProjectPath())
            configuration.environmentVariables.configureCommandLine(this)
        }
        return runBlockingMaybeCancellable {
            val eel = project.getEelDescriptor().toEelApi()
            if (!eel.platform.isMac && !eel.platform.isLinux) {
                throw ExecutionException("Bash Language Server requires a macOS or Linux project execution host.")
            }

            createBundledServerCommandLine(eel, commandLine, configuration.environmentVariables.passParentEnvironment)
                .withParameters(configuration.arguments.filterNot { it == "start" })
        }
    }

    override fun createInitializationOptions(): Any? = configuration.createInitializationOptions()

    @Suppress("DEPRECATION")
    override fun createInitializeParams(): InitializeParams = super.createInitializeParams().apply {
        // Bash Language Server reads rootUri for background analysis. Split mode can leave it empty.
        if (rootUri == null) {
            val projectPath = getExecutionHostProjectPath() ?: return@apply
            val projectUri = URI("file", "", projectPath, null).toASCIIString()
            rootUri = projectUri
            if (workspaceFolders.isNullOrEmpty()) {
                workspaceFolders = listOf(WorkspaceFolder(projectUri, project.name))
            }
        }
    }

    private fun getExecutionHostProjectPath(): String? {
        val path = project.getRemoteProjectBaseNioPath() ?: return null
        val remoteRoot = (project.getEelDescriptor() as? EelPathBoundDescriptor)?.rootPath
        if (remoteRoot != null && path.startsWith(remoteRoot)) {
            // The frontend may represent remote files under a synthetic filesystem root.
            return "/" + remoteRoot.relativize(path).joinToString("/")
        }
        return path.asEelPath().toString()
    }
}
