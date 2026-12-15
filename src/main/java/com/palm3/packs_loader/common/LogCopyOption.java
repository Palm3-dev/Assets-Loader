package com.palm3.packs_loader.common;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Represents an option for copy logs.
 */
public enum LogCopyOption {
    /// Logs all copied files.
    ALWAYS_LOG,
    /// Logs only files that don't already exist.
    LOG_NONEXISTENT,
    /// Doesn't log.
    NEVER_LOG;

    LogCopyOption() {}

    /**
     * If the current enum value is {@link #LOG_NONEXISTENT}, returns {@code true} only if the given path doesn't exist.
     */
    public boolean canLog(Path copyTarget) {
        if (this == ALWAYS_LOG)
            return true;
        return this == LOG_NONEXISTENT && !Files.exists(copyTarget);
    }
}
