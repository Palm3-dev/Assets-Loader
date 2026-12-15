package com.palm3.packs_loader.common.jars_packs;

import com.google.common.collect.ImmutableList;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Objects;

public enum PackType {
    ASSETS("assets"),
    DATAPACK("data"),
    BOTH("both");

    public static final ImmutableList<PackType> PACK_TYPES = ImmutableList.of(ASSETS, DATAPACK);

    private final String folderName;

    PackType(String folderName) {
        this.folderName = folderName;
    }

    /**
     * @return the folder name of the corresponding pack type. {@code null} if the enum value is {@link PackType#BOTH}.
     * To avoid this return value, use {@link #validate()} on the pack type before this call, or {@link #getSafeFolderName()}.
     */
    public @Nullable String getFolderName() {
        if (this == PackType.BOTH)
            return null;
        return folderName;
    }

    /**
     * Same methods as {@link #getFolderName()} but validates path before calling. See {@link #validate()} for more info.
     * @return The name of the folder represented by this pack type.
     */
    public @NotNull String getSafeFolderName() {
        return Objects.requireNonNull(validate().getFolderName());  // Technically not necessary cause always non-null.
    }

    /**
     * Converts this pack type to the minecraft one {@link net.minecraft.server.packs.PackType}.
     * @return The minecraft pack type. {@code null} if the enum value is {@link PackType#BOTH}.
     */
    public @Nullable net.minecraft.server.packs.PackType toMcPackType() {
        switch (this) {
            case ASSETS -> {
                return net.minecraft.server.packs.PackType.CLIENT_RESOURCES;
            }

            case DATAPACK -> {
                return net.minecraft.server.packs.PackType.SERVER_DATA;
            }

            default -> {
                return null;
            }
        }
    }

    /**
     * Validates the given pack type for usage in path resolving, thus throws {@link IllegalArgumentException} if the pack type is {@link #BOTH}.
     * @return this pack type if it's valid.
     */
    public PackType validate() {
        if (this == BOTH) {
            String callerMethod = StackWalker.getInstance()
                    .walk(frame -> frame
                            .skip(1)
                            .findFirst()
                            .map(StackWalker.StackFrame::getMethodName)
                            .orElse("<unknown>"));
            throw new IllegalArgumentException("PackType.BOTH is not accepted by method " + callerMethod + "!");
        }
        return this;
    }
}
