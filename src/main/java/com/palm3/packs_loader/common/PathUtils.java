package com.palm3.packs_loader.common;

import com.mojang.logging.LogUtils;
import com.palm3.packs_loader.logging.PrettyLogging;

import javax.annotation.ParametersAreNonnullByDefault;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static com.palm3.packs_loader.PacksLoaderMain.DEF_PL_PARAMS;

@ParametersAreNonnullByDefault
public final class PathUtils {

    private static final PrettyLogging PL = new PrettyLogging(LogUtils.getLogger(), DEF_PL_PARAMS);

    /**
     * Checks if the given directory and its parents exists. If not, it creates them.
     * @param dir The directory to create.
     * @return The created directory path.
     */
    public static Path dirExistsOrCreate(Path dir) {
        if (!Files.exists(dir)) {
            try {
                Files.createDirectories(dir);
            } catch (IOException e) {
                throw new RuntimeException("Error creating directories for dir '" + dir + "': " + e);
            }
        }
        return dir;
    }

    /**
     * @param path The path to relativize.
     * @return The path relativized with the root of the given path.
     * The given path itself if it is not absolute.
     */
    public static Path getRelativeToRoot(Path path) {
        return path.isAbsolute() ? path.getRoot().relativize(path) : path;
    }

    /**
     * Copies an entire directory content inside the given destination directory.
     * The files are copied via {@link InputStream}, thus copy across different file systems is possible.
     * @param dir The directory containing the content to copy.
     * @param destinationDir The destination directory of such content. Will be created if it doesn't exist.
     * @param log If the method should log the copied files or directories.
     */
    public static void copyDir(Path dir, Path destinationDir, boolean log) {
        PathChecks.existsAndDirOrThrow(dir);
        PathUtils.dirExistsOrCreate(destinationDir);
        try (Stream<Path> pathStream = Files.walk(dir)) {
            pathStream.forEach(fileOrDir -> {
                Path relativeFileOrDir = dir.relativize(fileOrDir);
                Path copyTarget = destinationDir.resolve(relativeFileOrDir.normalize().toString());

                if (Files.isRegularFile(fileOrDir)) {
                    try (InputStream is = Files.newInputStream(fileOrDir)) {
                        PL.conditionalI(log, "Coping file '" + relativeFileOrDir + "'");
                        Files.copy(is, copyTarget, StandardCopyOption.REPLACE_EXISTING);
                    } catch (IOException e) {
                        PL.logExceptionE("copy of file '" + fileOrDir + "' inside destination directory '" + copyTarget + "'", e);
                    }

                } else if (Files.isDirectory(fileOrDir)) {
                    try {
                        PL.conditionalI(log, "Coping directory '" + relativeFileOrDir + "'");
                        Files.createDirectories(copyTarget);
                    } catch (IOException e) {
                        PL.logExceptionE("creation of directory '" + copyTarget + "'", e);
                    }
                }
            });
        } catch (IOException e) {
            throw new RuntimeException("Exception in folder '" + dir + "' walk: " + e);
        }
    }

    /**
     * Copies an archive (e.g. ZIP or JAR) content inside the destination directory.
     * @param archiveFilePath The target archive file.
     * @param destinationDir The archive content destination folder. It will be created if not existent.
     * @param log If the copied files should be logged.
     */
    public static void copyFromArchive(Path archiveFilePath, Path destinationDir, boolean log) {
        PathChecks.existsAndFileOrThrow(archiveFilePath);
        PathUtils.dirExistsOrCreate(destinationDir);
        try (FileSystem archiveFileSystem = FileSystems.newFileSystem(archiveFilePath)) {
            copyDir(archiveFileSystem.getRootDirectories().iterator().next(), destinationDir, log);
        } catch (IOException e) {
            throw new RuntimeException("Exception during archive file system creation: " + e);
        }
    }

    /**
     * Searches the subfolders of the given directory and returns as {@link String} list of names.
     * @param directory The directory you want to search.
     * @return A {@link List} of the subfolders names. An <b>empty</b> list if no subfolders are found.
     */
    public static List<String> discoverSubFolders(Path directory) {
        PathChecks.existsAndDirOrThrow(directory);
        List<String> subFolders = new ArrayList<>();
        PL.logI("Searching subfolders in: " + directory);
        try (Stream<Path> pathStream = Files.walk(directory)) {
            pathStream
                    .filter(path -> {
                        if (path.getParent() != null && path.getParent().equals(directory)) {
                            PL.logI("Found subfolder: " + path);
                            return true;
                        }
                        return false;
                    })
                    .forEach(path -> subFolders.add(path.getFileName().toString()));
        } catch (IOException e) {
            PL.logExceptionE("files/directories walk", e);
        }
        return subFolders;
    }
}
