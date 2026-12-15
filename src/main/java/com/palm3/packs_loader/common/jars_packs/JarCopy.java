package com.palm3.packs_loader.common.jars_packs;

import com.mojang.logging.LogUtils;
import com.palm3.packs_loader.common.*;
import com.palm3.packs_loader.logging.PrettyLogging;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static com.palm3.packs_loader.PacksLoaderMain.DEF_PL_PARAMS;

/**
 * Provides copy methods used to extract assets and/or data from a mod JAR file.
 */
@ParametersAreNonnullByDefault
public class JarCopy {
    private static final Logger LOG = LogUtils.getLogger();
    private static final PrettyLogging PL = new PrettyLogging(LOG, DEF_PL_PARAMS);

    /**
     * Copies files and directories from the given mod JAR file, under the given pack type ({@code assets} or {@code data}),
     * under the given namespace (e.g. {@code minecraft}) inside the given destination directory.
     * @param modJarFile The target mod JAR file.
     * @param packType The pack type to copy. {@link PackType#BOTH} will throw an exception!
     * @param namespace The namespace to copy.
     * @param destinationDir The destination directory where the files will go in.
     * @param forceCopy If the copy should be forced, rewriting eventual existing files.
     * @param logCopyOption Options for logging, see {@link LogCopyOption}.
     */
    public static void copyFilesFromJar(Path modJarFile, PackType packType, String namespace, Path destinationDir, boolean forceCopy, LogCopyOption logCopyOption) {
        // Jar file checks
        PathChecks.absoluteOrThrow(modJarFile);
        PathChecks.existsAndFileOrThrow(modJarFile);

        // Destination folder checks
        PathChecks.absoluteOrThrow(destinationDir);
        PathUtils.dirExistsOrCreate(destinationDir);

        try (FileSystem jarFileSystem = FileSystems.newFileSystem(modJarFile)) {
            Path jarFilesPath = jarFileSystem.getPath(packType.getSafeFolderName()).resolve(namespace);

            // Check if path combination in jar for given values exists.
            if (!Files.exists(jarFilesPath) || !Files.isDirectory(jarFilesPath)) {
                throw new IllegalArgumentException("Path '" + jarFilesPath + "' inside jar file doesn't exist or isn't a directory! Are the pack type and namespace correct?");
            }

            PL.logI("Walking jar files and coping...");
            PL.logI("| --> Coping files from directory: '{}'. Jar file: '{}'", jarFilesPath, modJarFile + File.separator);
            PL.logI("--> | Coping files inside directory: '{}'", destinationDir);
            PL.conditionalI(forceCopy, "Force copy enabled, files will be replaced!");

            try (Stream<Path> pathStream = Files.walk(jarFilesPath)) {
                // All used for logging
                AtomicInteger totalPaths = new AtomicInteger();
                AtomicInteger totalFiles = new AtomicInteger();
                AtomicInteger totalDirectories = new AtomicInteger();
                AtomicInteger copiedFiles = new AtomicInteger();
                AtomicInteger copiedDirectories = new AtomicInteger();
                AtomicBoolean allAlreadyExist = new AtomicBoolean(true);
                AtomicInteger replacedFiles = new AtomicInteger();

                pathStream.forEach(fileOrDir -> {
                    Path relativeJarFileOrDir = jarFilesPath.relativize(fileOrDir);
                    Path copyTarget = destinationDir.resolve(relativeJarFileOrDir.toString());

                    // Logging purpose
                    totalPaths.incrementAndGet();
                    if (Files.isRegularFile(fileOrDir)) totalFiles.incrementAndGet();
                    if (Files.isDirectory(fileOrDir)) totalDirectories.incrementAndGet();
                    if (allAlreadyExist.get() && !Files.exists(copyTarget))
                        allAlreadyExist.set(false);

                    if ((Files.exists(copyTarget) && forceCopy) || !Files.exists(copyTarget)) {
                        if (Files.isRegularFile(fileOrDir)) {
                            try (InputStream is = Files.newInputStream(fileOrDir)) {
                                if (!Files.exists(copyTarget)) copiedFiles.incrementAndGet();
                                else replacedFiles.incrementAndGet();
                                PL.conditionalI(logCopyOption.canLog(copyTarget), "Coping file '" + relativeJarFileOrDir + "'");
                                Files.copy(is, copyTarget, StandardCopyOption.REPLACE_EXISTING);
                            } catch (IOException e) {
                                PL.logExceptionE("copy of file '" + fileOrDir + "' inside destination directory '" + destinationDir + "'", e);
                            }

                        } else if (Files.isDirectory(fileOrDir)) {
                            try {
                                PL.conditionalI(logCopyOption.canLog(copyTarget), "Coping directory '" + relativeJarFileOrDir + "'");
                                Files.createDirectories(copyTarget);
                                copiedDirectories.incrementAndGet();
                            } catch (IOException e) {
                                PL.logE("Exception caught during creation of directory " + copyTarget + ". Exception: " + e);
                            }

                        } else {
                            PL.logW("Path " + fileOrDir + " is neither a file nor a directory.");
                        }
                    }
                });

                // Log results
                PL.logCenteredI("Copy results", PL.line2);
                PL.logI("Total elements: " + totalPaths.get());
                PL.logI("Total directories: " + totalDirectories.get());
                PL.logI("Total files: " + totalFiles.get());
                PL.logI("Copied directories: " + copiedDirectories.get());
                PL.logI("Copied files: " + copiedFiles.get());
                PL.logI("Replaced files: " + replacedFiles.get());
                PL.conditionalI(allAlreadyExist.get() && !forceCopy, "-> No copy done, already existing files.");
                PL.logI(PL.line2);

            } catch (IOException e) {
                PL.logExceptionE("jar files walk", e);
            }
        } catch (IOException e) {
            PL.logExceptionE("jar file system creation for files copy", e);
        }
    }

    /**
     * Copies the icon from a mod JAR file into the destination directory with given name.
     * @param modJarFile The target JAR file.
     * @param iconName The name of the icon inside the file. If the extension isn't present, {@code .png} it will be added.
     * @param iconDestinationDir The destination directory of the icon file.
     * @param newIconName The new name of the icon file. Set to {@code null} to use the old one.
     */
    public static void copyJarIcon(Path modJarFile, String iconName, Path iconDestinationDir, @Nullable String newIconName) {
        PathChecks.absoluteOrThrow(modJarFile);
        PathChecks.existsAndFileOrThrow(modJarFile);
        PathChecks.absoluteOrThrow(iconDestinationDir);
        PathChecks.existsAndDirOrThrow(iconDestinationDir);

        try (FileSystem jarFileSystem = FileSystems.newFileSystem(modJarFile)) {
            Path jarIconPath = jarFileSystem.getPath(FileUtils.addExtension(iconName, ".png"));
            if (Files.exists(jarIconPath) && Files.isRegularFile(jarIconPath)) {
                try (InputStream is = Files.newInputStream(jarIconPath)) {
                    PL.logI("Coping icon file '" + jarIconPath + "' from jar file");
                    String newIconFileName = newIconName == null ? iconName : newIconName;
                    Files.copy(is, iconDestinationDir.resolve(FileUtils.addExtension(newIconFileName, ".png")), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    PL.logExceptionE("copy of jar icon '" + jarIconPath + "'", e);
                }
            } else {
                PL.logW("No icon found in jar file. Searched path: " + jarIconPath);
            }
        } catch (IOException e) {
            PL.logExceptionE("jar file system creation for jar icon copy", e);
        }
    }

    /**
     * Creates a list of all the namespaces under the assets or data directory (based on given pack type) in the given JAR file.
     * Equivalent to {@link #discoverPackNamespaces(Path, PackType)} but this supports JARs.
     * @param jarFilePath The JAR file you want to search.
     * @param packType The {@link PackType} to determine to search in assets or data folders.
     *                 Will throw an exception if {@link PackType#BOTH}.
     * @return The {@link List} of namespaces as string. An <b>empty</b> list if no namespaces are found.
     */
    public static List<String> discoverJarNamespaces(Path jarFilePath, PackType packType) {
        PathChecks.absoluteOrThrow(jarFilePath);
        PathChecks.existsAndFileOrThrow(jarFilePath);

        try (FileSystem jarFileSystem = FileSystems.newFileSystem(jarFilePath)) {
            Path packRoot = jarFileSystem.getPath(jarFileSystem.getRootDirectories().iterator().next().toString());
            PL.logI("Searching jar namespaces in: " + packRoot + ", jar file: " + jarFilePath);
            return discoverPackNamespaces(packRoot, packType.validate());
        } catch (IOException e) {
            throw new RuntimeException("Exception caught during namespaces search", e);
        }
    }

    /**
     * Finds all the namespaces in the given pack for the given pack type.
     * @param packRoot The pack root you want to search.
     * @param packType The pack type you want to search.
     * @return A {@link List} of namespaces as string. An <b>empty</b> list if no namespaces are found.
     */
    public static List<String> discoverPackNamespaces(Path packRoot, PackType packType) {
        PathChecks.absoluteOrThrow(packRoot);
        PathChecks.existsAndDirOrThrow(packRoot);
        return PathUtils.discoverSubFolders(packRoot.resolve(packType.getSafeFolderName()));
    }

    /**
     * Copies a jar file as a pack, 1:1.
     * @param modJarFile The target mod JAR file.
     * @param destinationPackRoot The destination folder of the pack. Will contain icon, {@code assets} directory...
     * @param iconFileName The name of the icon file inside the JAR file.
     * @param forceCopy If the copy should be forced, rewriting eventual existing files.
     * @param logCopyOption Options for logging, see {@link LogCopyOption}.
     */
    public static void literalJarCopy(Path modJarFile, Path destinationPackRoot, String iconFileName, boolean forceCopy, LogCopyOption logCopyOption) {
        PL.logCenteredI("Coping full jar file pack for jar: " + modJarFile.getFileName().toString(), PrettyLogging.DEF_LINE);

        for (PackType packType : PackType.PACK_TYPES) {
            for (String namespace : discoverJarNamespaces(modJarFile, packType)) {
                copyFilesFromJar(
                        modJarFile,
                        packType,
                        namespace,
                        destinationPackRoot.resolve(packType.getSafeFolderName()).resolve(namespace),
                        forceCopy,
                        logCopyOption
                );
            }
        }

        copyJarIcon(
                modJarFile,
                iconFileName,
                destinationPackRoot,
                "pack"
        );

        PL.logCenteredI("Literal copy of jar '" + modJarFile.getFileName().toString() + "' done", PrettyLogging.DEF_LINE);
    }




    // still to see if needed, i guess it is
    public static void copyFilesFromJar(Path modJarFile, PackType packType, List<String> namespaces, Path destinationDir, boolean forceCopy, LogCopyOption logCopyOption) {
        if (packType == PackType.ASSETS) {
            for (String namespace : namespaces)
                copyFilesFromJar(modJarFile, PackType.ASSETS, namespace, destinationDir, forceCopy, logCopyOption);
        }

        if (packType == PackType.DATAPACK) {
            for (String namespace : namespaces)
                copyFilesFromJar(modJarFile, PackType.DATAPACK, namespace, destinationDir, forceCopy, logCopyOption);
        }
    }
}
