package com.palm3.packs_loader.common.jars_packs;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public final class RepositorySourceBuilder {

    private final String internalPackId;
    private final Path packRootPath;
    private final Pack.Position packPosition;

    private Component packTitle = Component.literal("Empty Title");
    private PackSource packSource = PackSource.DEFAULT;
    private boolean required = true;
    private boolean fixedPosition = false;
    private Component packDescription = Component.literal("Empty Pack Description");
    private boolean hidden = false;

    /**
     * Constructs a new builder instance.
     * @param internalPackId The internal pack id used by the game.
     * @param packRootPath The pack root position, containing the {@code assets} directory, the {@code pack.mcmeta}, icon...
     * @param packPosition The in-game position when displayed in the resourcepacks screen, if not modified.
     */
    public RepositorySourceBuilder(String internalPackId, Path packRootPath, Pack.Position packPosition) {
        this.internalPackId = internalPackId;
        this.packRootPath = packRootPath;
        this.packPosition = packPosition;
    }

    /**
     * @param packTitle The in-game title of the pack. Default is {@code Empty Title}.
     * @return This builder.
     */
    public RepositorySourceBuilder titled(Component packTitle) {
        this.packTitle = packTitle;
        return this;
    }

    /**
     * @param packSource The pack source, type of pack. Default is {@link PackSource#DEFAULT}.
     * @return This builder.
     */
    public RepositorySourceBuilder withSource(PackSource packSource) {
        this.packSource = packSource;
        return this;
    }

    /**
     * @param required If the pack is required, thus cannot be disabled. Default is {@code true}.
     * @return This builder.
     */
    public RepositorySourceBuilder setRequired(boolean required) {
        this.required = required;
        return this;
    }

    /**
     * @param fixedPosition If the pack position should be fixed and thus cannot be changed. Default is {@code false}.
     * @return This builder.
     */
    public RepositorySourceBuilder setFixedPos(boolean fixedPosition) {
        this.fixedPosition = fixedPosition;
        return this;
    }

    /**
     * @param packDescription The in-game description of the pack. Default is {@code Empty Pack Description}.
     * @return This builder.
     */
    public RepositorySourceBuilder withDescription(Component packDescription) {
        this.packDescription = packDescription;
        return this;
    }

    /**
     * @param hidden If the pack should be hidden when displayed in-game. Default is {@code false}.
     * @return This builder.
     */
    public RepositorySourceBuilder setHidden(boolean hidden) {
        this.hidden = hidden;
        return this;
    }

    /**
     * @return The new instance of {@link RepositorySource} with this builder parameters.
     * Ready to be used in {@link net.neoforged.neoforge.event.AddPackFindersEvent#addRepositorySource(RepositorySource)}
     */
    public RepositorySource build() {
        PackLocationInfo packLocationInfo = new PackLocationInfo(
                internalPackId,
                packTitle,
                packSource,
                Optional.empty()
        );

        PackSelectionConfig selectionConfig = new PackSelectionConfig(required, packPosition, fixedPosition);
        Pack.Metadata metadata = new Pack.Metadata(packDescription, PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of(), hidden);
        Pack.ResourcesSupplier resourcesSupplier = new PathPackResources.PathResourcesSupplier(packRootPath);

        Pack pack = new Pack(
                packLocationInfo,
                resourcesSupplier,
                metadata,
                selectionConfig
        );

        return packConsumer -> packConsumer.accept(pack);
    }
}
