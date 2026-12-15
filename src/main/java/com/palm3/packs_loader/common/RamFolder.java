package com.palm3.packs_loader.common;

import com.google.common.jimfs.Jimfs;
import com.mojang.logging.LogUtils;

import javax.annotation.ParametersAreNonnullByDefault;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Creates a virtual folder in RAM via {@link Jimfs} to manipulate files without
 * ever writing them on disk.
 */
@ParametersAreNonnullByDefault
public class RamFolder {

    protected final FileSystem fileSystem;
    protected final String name;

    /**
     * Constructs a new folder instance. Has default working directory {@code work}. Can be used with {@link #work()}.
     * @param name The name to identify the folder. Underscores are not accepted, use {@code -} instead.
     */
    public RamFolder(String name) {
        this.fileSystem = Jimfs.newFileSystem(name);
        this.name = name;
    }

    /**
     * @return The root of this file system (folder).
     */
    public Path root() {
        return fileSystem.getRootDirectories().iterator().next();
    }

    /**
     * @return The working directory of this folder file system ({@code work}).
     */
    public Path work() {
        return root().resolve("work");
    }

    /**
     * Resolves the given path against this folder root.
     * @param path The path to resolve as {@link Path}.
     * @return The resolved path.
     */
    public Path resolve(Path path) {
        return root().resolve(path);
    }

    /**
     * Resolves the given path against this folder root.
     * @param path The path to resolve as {@link String}.
     * @return The resolved path.
     */
    public Path resolve(String path) {
        return root().resolve(path);
    }

    /**
     * Resolves the given path against this folder working directory.
     * @param path The path to resolve as {@link Path}.
     * @return The resolved path.
     */
    public Path resoleWork(Path path) {
        return work().resolve(path);
    }

    /**
     * Resolves the given path against this folder working directory.
     * @param path The path to resolve as {@link String}.
     * @return The resolved path.
     */
    public Path resolveWork(Path path) {
        return work().resolve(path);
    }

    /**
     * Copies the content of the given folder inside a directory with the given name.
     * @param folder The folder you want to copy the content of.
     * @param dirName The name of the directory that will contain such content.
     */
    public void copyFolderInRoot(Path folder, String dirName) {
        PathUtils.copyDir(folder, root().resolve(dirName), true);
    }

    /**
     * Walks the root directory and executes the given consumer for every path found.
     * @param pathConsumer The path consumer.
     */
    public void walkRoot(Consumer<Path> pathConsumer) {
        try (Stream<Path> pathStream = Files.walk(root())) {
            pathStream.forEach(pathConsumer);
        } catch (IOException e) {
            throw new RuntimeException("Exception walking the root directory: " + e);
        }
    }

    /**
     * Exports the current folder configuration to a ZIP file. Can be then loaded with {@link #importFromZip(Path)}
     * @param zipFile The zip file where the archive will be. Will be created if it doesn't exist, as defined in {@link Files#newOutputStream(Path, OpenOption...)}.
     */
    public void exportToZip(Path zipFile) {
        LogUtils.getLogger().info("Exporting current RAM folder '{}' to '{}'", name, zipFile);
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipFile))) {
            walkRoot(fileOrDir -> {
                if (fileOrDir.equals(root()))
                    return;

                Path relativeFileDir = PathUtils.getRelativeToRoot(fileOrDir);
                String zipEntryPath = relativeFileDir.toString().replace("\\", "/");

                try {
                    if (Files.isDirectory(fileOrDir)) {
                        if (!zipEntryPath.endsWith("/"))
                            zipEntryPath += "/";
                        zos.putNextEntry(new ZipEntry(zipEntryPath));
                        zos.closeEntry();
                    } else {
                        zos.putNextEntry(new ZipEntry(zipEntryPath));
                        Files.copy(fileOrDir, zos);
                        zos.closeEntry();
                    }
                } catch (IOException e) {
                    throw new RuntimeException("Exception in zip creation: " + e);
                }
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Imports the given ZIP archive content in this ram folder, if the archive exists.
     * <br><b>Usage:</b>
     * <pre>
     *     {@code
     *          public static final Path GAME_DIR = FMLPaths.GAMEDIR.get();
     *
     *          // Declare your folder
     *          private static RamFolder folder = new RamFolder("my-folder");
     *
     *          // The method can be used to load an existing config, if it exists.
     *          //
     *          // If the folder doesn't exists, it copies in this RamFolder 'folder'
     *          // the required content.
     *          if (!folder.importFromZip(GAME_DIR.resolve("my_zip.zip"))) {
     *             // Pretend we have a ready pack (root folder with assets directory)
     *             // in the game folder.
     *             folder.copyFolderInRoot(GAME_DIR.resolve("pack"), "test");
     *
     *             // You can export immediately, or when desired.
     *             folder.exportToZip(GAME_DIR.resolve("my_zip.zip"));
     *         }
     *     }
     * </pre>
     * @param zipFile The ZIP file archive.
     * @return {@code true} if the ZIP file exists and the copy (import) is successful (no exceptions thrown), {@code false} otherwise.
     */
    public boolean importFromZip(Path zipFile) {
        if (Files.exists(zipFile)) {
            PathUtils.copyFromArchive(zipFile, root(), true);
            return true;
        }
        return false;
    }
}
