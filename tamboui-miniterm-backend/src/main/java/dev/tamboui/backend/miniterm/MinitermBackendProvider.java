/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.backend.miniterm;

import java.io.IOException;

import dev.tamboui.terminal.Backend;
import dev.tamboui.terminal.BackendProvider;

/**
 * {@link BackendProvider} implementation for miniterm.
 * <p>
 * This provider is registered via the Java {@link java.util.ServiceLoader} mechanism.
 */
public class MinitermBackendProvider implements BackendProvider {

    /** Creates a new miniterm backend provider. */
    public MinitermBackendProvider() {
    }

    @Override
    public String name() {
        return "miniterm";
    }

    @Override
    public Backend create() throws IOException {
        return new MinitermBackend();
    }
}
