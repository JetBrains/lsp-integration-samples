// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.lsp.samples.nix

import com.intellij.openapi.application.PluginPathManager
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider

class NixTextMateBundleProvider : TextMateBundleProvider {
    override fun getBundles(): List<TextMateBundleProvider.PluginBundle> {
        val path = PluginPathManager.getPluginDistPath(javaClass, "bundles/Nix.tmbundle") ?: return emptyList()
        return listOf(TextMateBundleProvider.PluginBundle("Nix", path))
    }
}
