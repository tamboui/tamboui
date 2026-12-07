import dev.tamboui.backend.miniterm.MinitermBackendProvider;
import dev.tamboui.terminal.BackendProvider;

/**
 * miniterm backend for TamboUI TUI library.
 * <p>
 * This module provides a terminal backend implementation using
 * <a href="https://github.com/codejive/java-miniterm">miniterm</a>, a minimal
 * terminal access library with no transitive dependencies.
 */
@SuppressWarnings("requires-automatic")
module dev.tamboui.miniterm.backend {
    requires transitive dev.tamboui.core;
    requires org.codejive.miniterm;

    exports dev.tamboui.backend.miniterm;

    provides BackendProvider with MinitermBackendProvider;
}
