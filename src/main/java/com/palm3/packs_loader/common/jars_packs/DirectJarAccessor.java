package com.palm3.packs_loader.common.jars_packs;

import com.palm3.packs_loader.common.PathChecks;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.RepositorySource;

import javax.annotation.ParametersAreNonnullByDefault;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;

/**
 * Used when no modifications to the assets or data in a JAR are needed.
 * This loads the mod JAR file as filesystem and gets the files from there.
 * This also provides access to all the mod class files, by using the jar root!
 */
@ParametersAreNonnullByDefault
public class DirectJarAccessor {
    private final FileSystem jarFileSystem;

    /**
     * Constructs a new instance of this class.
     * The instance should be declared {@code final} and global, in order to be accessed at any moment by the game.
     * <pre>
     *     {@code
     *      public static final Path GAME_DIR = FMLPaths.GAMEDIR.get();
     *
     *      // Declare the field globally.
     *      private static final DirectJarAccessor MY_MOD_ACCESSOR = new DirectJarAccessor(GAME_DIR.resolve("my_mod-1.0.0-neo.jar"))
     *
     *      @SubscribeEvent
     *      public static void addPacks(AddPackFindersEvent event) {
     *          // In the event, register as resourcepack.     *
     *          event.addRepositorySource(
     *              MY_MOD_ACCESSOR.getRepositorySourceBuilder("my_pack_id")
     *          ).build();  // Custom config can be made with builder.
     *      }
     *     }
     * </pre>
     * @param modJarFile The mod JAR file to use as resourcepack.
     */
    public DirectJarAccessor(Path modJarFile) {
        PathChecks.absoluteOrThrow(modJarFile);
        PathChecks.existsAndFileOrThrow(modJarFile);
        try {
            jarFileSystem = FileSystems.newFileSystem(modJarFile);
        } catch (IOException e) {
            throw new RuntimeException("Exception creating the jar file system: " + e);
        }
    }

    /**
     * Creates a partial (only builder) repository source to load this JAR as a resourcepack.
     * Should be used in {@link net.neoforged.neoforge.event.AddPackFindersEvent#addRepositorySource(RepositorySource)}
     * @param internalPackId The internal pack id.
     * @return A builder instance to build a custom pack.
     * @see RepositorySourceBuilder
     */
    public RepositorySourceBuilder getRepositorySourceBuilder(String internalPackId) {
        return new RepositorySourceBuilder(
                internalPackId,
                jarFileSystem.getPath(jarFileSystem.getRootDirectories().iterator().next().toString()),
                Pack.Position.BOTTOM
        );
    }
}
