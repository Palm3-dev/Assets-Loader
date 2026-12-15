package com.palm3.packs_loader.common;

import javax.annotation.ParametersAreNonnullByDefault;
import java.nio.file.Files;
import java.nio.file.Path;

@ParametersAreNonnullByDefault
public final class PathChecks {
    /**
     * Throws an {@link IllegalArgumentException} if the given path doesn't exist.
     * @param path the path.
     */
    public static void existsOrThrow(Path path) {
        if (!Files.exists(path))
            throw new IllegalArgumentException("The given path '" + path + "' doesn't exist!");
    }

    /**
     * Throws an {@link IllegalArgumentException} if the given path is not a directory.
     * @param directoryPath the directory path to check.
     */
    public static void dirOrThrow(Path directoryPath) {
        if (!Files.isDirectory(directoryPath))
            throw new IllegalArgumentException("The given directory path '" + directoryPath + "' is not a directory!");
    }

    /**
     * Throws an {@link IllegalArgumentException} if the given path is not a file.
     * @param filePath the file path to check.
     */
    public static void fileOrThrow(Path filePath) {
        if (!Files.isRegularFile(filePath))
            throw new IllegalArgumentException("The given file path '" + filePath + "' is not a file!");
    }

    /**
     * Throws an {@link IllegalArgumentException} if the given path is not absolute.
     * @param path the path.
     */
    public static void absoluteOrThrow(Path path) {
        if (!path.isAbsolute())
            throw new IllegalArgumentException("The given path '" + path + "' is not absolute, absolute is required!");
    }

    /**
     * Throws an {@link IllegalArgumentException} if the given path is absolute.
     * @param path the path.
     */
    public static void notAbsoluteOrThrow(Path path) {
        if (path.isAbsolute())
            throw new IllegalArgumentException("The given path '" + path + "' is absolute, non-absolute is required!");
    }

    /**
     * Throws an {@link IllegalArgumentException} if the given path doesn't exist or isn't a file.
     * @param path the path.
     */
    public static void existsAndFileOrThrow(Path path) {
        existsOrThrow(path);
        fileOrThrow(path);
    }

    /**
     * Throws an {@link IllegalArgumentException} if the given path doesn't exist or isn't a directory.
     * @param path the path.
     */
    public static void existsAndDirOrThrow(Path path) {
        existsOrThrow(path);
        dirOrThrow(path);
    }
}
