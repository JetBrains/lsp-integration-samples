// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.lsp.samples.bash

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.application.PluginPathManager
import com.intellij.platform.eel.EelApi
import com.intellij.platform.eel.EelDescriptor
import com.intellij.platform.eel.download
import com.intellij.platform.eel.fs.EelFileSystemApi.FileWriterCreationMode
import com.intellij.platform.eel.fs.EelFileSystemApi.WriteOptions
import com.intellij.platform.eel.fs.StreamingReadResult
import com.intellij.platform.eel.fs.StreamingWriteResult
import com.intellij.platform.eel.fs.createTemporaryDirectory
import com.intellij.platform.eel.fs.readFile
import com.intellij.platform.eel.fs.stat
import com.intellij.platform.eel.getOrNull
import com.intellij.platform.eel.getOrThrow
import com.intellij.platform.eel.isArm64
import com.intellij.platform.eel.isMac
import com.intellij.platform.eel.isX86_64
import com.intellij.platform.eel.path.EelPath
import com.intellij.platform.eel.provider.LocalEelDescriptor
import com.intellij.platform.lsp.impl.nodeRuntime.LspNodeRuntimeManager
import com.intellij.util.io.Compressor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat

private const val SERVER_DIRECTORY = "bash-language-server"
private const val SERVER_ENTRY_POINT = "node_modules/bash-language-server/out/cli.js"
private const val TRANSFER_CHUNK_SIZE = 64 * 1024

private val deploymentLock = Mutex()
private val deployments = mutableMapOf<EelDescriptor, RemoteServer>()

private data class RemoteServer(val node: EelPath, val entryPoint: EelPath)

internal suspend fun createBundledServerCommandLine(
    eel: EelApi,
    commandLine: GeneralCommandLine,
    passParentEnvironment: Boolean,
): GeneralCommandLine {
    val distribution = PluginPathManager.getPluginDistPath(BashLspIntegrationProvider::class.java, SERVER_DIRECTORY)
    if (distribution == null || !Files.isRegularFile(distribution.resolve(SERVER_ENTRY_POINT))) {
        throw ExecutionException("The bundled Bash Language Server is missing. Reinstall the Bash LSP plugin.")
    }
    if (eel.descriptor is LocalEelDescriptor) {
        val runtime = LspNodeRuntimeManager.getInstance().getRuntime()
            ?: throw ExecutionException("The managed Node.js runtime is unavailable. Check the IDE's Node.js download and restart Bash Language Server.")
        val path = commandLine.effectiveEnvironment["PATH"]
        runtime.applyTo(commandLine)
        if (path != null) {
            commandLine.withEnvironment("PATH", nodePath(runtime.binDir.toString(), path))
        }
        return commandLine.withExePath(runtime.node.toString())
            .withParameters(distribution.resolve(SERVER_ENTRY_POINT).toString(), "start")
    }

    val server = try {
        deploymentLock.withLock {
            val cached = deployments[eel.descriptor]
            if (cached != null && eel.fs.stat(cached.node).eelIt().getOrNull() != null &&
                eel.fs.stat(cached.entryPoint).eelIt().getOrNull() != null) {
                return@withLock cached
            }

            deployServer(eel, distribution).also { deployments[eel.descriptor] = it }
        }
    }
    catch (e: IOException) {
        throw ExecutionException("Could not set up Bash Language Server on the project execution host. ${e.message}", e)
    }
    val hostPath = commandLine.environment["PATH"]
        ?: (if (passParentEnvironment) eel.exec.fetchLoginShellEnvVariables()["PATH"] else null)
        ?: "/usr/bin:/bin"
    return commandLine.withExePath(server.node.toString())
        .withEnvironment("PATH", nodePath(server.node.parent.toString(), hostPath))
        .withParameters(server.entryPoint.toString(), "start")
}

private fun nodePath(bin: String, path: String): String = if (path.isEmpty()) bin else "$bin:$path"

private suspend fun deployServer(eel: EelApi, distribution: Path): RemoteServer {
    // Transfer the package through EEL because the frontend may have no NIO access to the remote filesystem.
    val zip = ByteArrayOutputStream()
    Compressor.Zip(zip).use { it.addDirectory(distribution) }
    val contents = zip.toByteArray()
    val directory = eel.fs.createTemporaryDirectory().prefix("bash-lsp-").deleteOnExit(true)
        .getOrThrow { IOException(it.toString()) }
    var deployed = false
    try {
        val archive = directory.resolve("server.zip")
        val chunks = flow {
            for (offset in contents.indices step TRANSFER_CHUNK_SIZE) {
                val size = minOf(TRANSFER_CHUNK_SIZE, contents.size - offset)
                emit(ByteBuffer.wrap(contents, offset, size).slice())
            }
        }
        val writeOptions = WriteOptions.Builder(archive).creationMode(FileWriterCreationMode.ONLY_CREATE).build()
        when (val result = eel.fs.streamingWrite(chunks, writeOptions)) {
            is StreamingWriteResult.Ok -> if (result.bytesWritten != contents.size.toLong()) {
                throw IOException("The server archive was only partially transferred.")
            }
            is StreamingWriteResult.Error -> throw IOException(result.error.toString())
        }

        eel.archive.extract(archive, directory)
        val entryPoint = directory.resolve(SERVER_ENTRY_POINT)
        eel.fs.stat(entryPoint).getOrThrow { IOException(it.toString()) }
        eel.fs.delete(archive, false).getOrThrow { IOException(it.toString()) }
        val node = installNodeOnExecutionHost(eel, directory)
        deployed = true
        return RemoteServer(node, entryPoint)
    }
    finally {
        if (!deployed) {
            withContext(NonCancellable) { eel.fs.delete(directory, true) }
        }
    }
}

private suspend fun installNodeOnExecutionHost(eel: EelApi, directory: EelPath): EelPath {
    // The platform runtime manager targets the IDE process, so split mode installs its release for the backend's platform.
    val os = if (eel.platform.isMac) "darwin" else "linux"
    val arch = when {
        eel.platform.isArm64 -> "arm64"
        eel.platform.isX86_64 -> "x64"
        else -> throw ExecutionException("Automatic Node.js installation requires an x64 or ARM64 project execution host.")
    }
    val version = LspNodeRuntimeManager.NODE_VERSION
    val releaseUrl = "https://nodejs.org/dist/v$version"
    val packageName = "node-v$version-$os-$arch"
    val archiveName = "$packageName.tar.gz"
    val archive = directory.resolve(archiveName)
    val checksums = directory.resolve("SHASUMS256.txt")

    eel.http.download(checksums, "$releaseUrl/SHASUMS256.txt").eelIt()
    val checksumText = eel.fs.readFile(checksums).limit(64 * 1024).getOrThrow { IOException(it.toString()) }
    val expectedHash = Charsets.UTF_8.decode(checksumText.bytes).lineSequence()
        .firstOrNull { it.substringAfter("  ") == archiveName }?.substringBefore(' ')
        ?: throw IOException("The Node.js release has no checksum for $archiveName.")
    eel.http.download(archive, "$releaseUrl/$archiveName").eelIt()
    val digest = MessageDigest.getInstance("SHA-256")
    eel.fs.streamingRead(archive).collect { result ->
        when (result) {
            is StreamingReadResult.Ok -> digest.update(result.chunk)
            is StreamingReadResult.Error -> throw IOException(result.error.toString())
        }
    }
    if (HexFormat.of().formatHex(digest.digest()) != expectedHash) {
        throw IOException("The checksum for $archiveName did not match the Node.js release.")
    }
    eel.archive.extract(archive, directory)
    eel.fs.delete(archive, false).getOrThrow { IOException(it.toString()) }
    eel.fs.delete(checksums, false).getOrThrow { IOException(it.toString()) }
    return directory.resolve("$packageName/bin/node").also { node ->
        eel.fs.stat(node).getOrThrow { IOException(it.toString()) }
    }
}
