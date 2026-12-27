package com.starksolution.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The look of wet plates for the shaders. They read how much a surface shines from a map named after its texture,
 * so a wet suit is drawn with a texture of another name: the same picture, and a map that makes it shine like wet metal.
 * Nothing of it is a file: a hidden pack serves it from the textures of the suit.
 */
public final class WetTextures {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD = "starkarmory";
    private static final String MARK = "_wet";
    private static final String FOLDER = "textures/armor/";
    /** Smoothness of a wet plate, out of 255. */
    private static final int WET_SMOOTHNESS = 238;
    private static final Map<ResourceLocation, ResourceLocation> NAMES = new ConcurrentHashMap<>();
    private static final Map<String, byte[]> MAPS = new ConcurrentHashMap<>();

    private WetTextures() {
    }

    public static ResourceLocation wet(ResourceLocation texture) {
        return NAMES.computeIfAbsent(texture, base -> new ResourceLocation(base.getNamespace(), base.getPath().replace(".png", MARK + ".png")));
    }

    public static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        Component title = Component.literal("Stark Solution: wet plates");
        Pack.Info info = new Pack.Info(title, 15, 15, FeatureFlagSet.of(), true);
        event.addRepositorySource(add -> add.accept(
            Pack.create(MOD + "_wet", title, true, id -> new Resources(), info, PackType.CLIENT_RESOURCES, Pack.Position.TOP, true, PackSource.BUILT_IN)
        ));
    }

    @Nullable
    private static Path inMod(String path) {
        Path file = ModList.get().getModFileById(MOD).getFile().findResource("assets", MOD, path);
        return Files.isRegularFile(file) ? file : null;
    }

    /** The map of a wet plate: as smooth as water on metal wherever the dry one has anything. */
    @Nullable
    private static byte[] wetMap(String dryPath) {
        return MAPS.computeIfAbsent(dryPath, key -> {
            Path dry = inMod(key);
            if (dry == null) {
                return new byte[0];
            }

            try (InputStream in = Files.newInputStream(dry); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int abgr = image.getPixelRGBA(x, y);
                        if (abgr >>> 24 != 0) {
                            int red = Math.max(abgr & 0xFF, WET_SMOOTHNESS);
                            image.setPixelRGBA(x, y, abgr & 0xFFFFFF00 | red);
                        }
                    }
                }

                return image.asByteArray();
            } catch (IOException failed) {
                LOGGER.warn("No wet look for {}: {}", key, failed.toString());
                return new byte[0];
            }
        });
    }

    private static final class Resources implements PackResources {
        @Nullable
        @Override
        public IoSupplier<InputStream> getRootResource(String... path) {
            return null;
        }

        @Nullable
        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
            String path = location.getPath();
            if (type != PackType.CLIENT_RESOURCES || !MOD.equals(location.getNamespace()) || !path.startsWith(FOLDER) || !path.contains(MARK + ".png") && !path.contains(MARK + "_")) {
                return null;
            }

            String dry = path.replace(MARK, "");
            if (dry.endsWith("_s.png")) {
                byte[] bytes = wetMap(dry);
                return bytes == null || bytes.length == 0 ? null : () -> new ByteArrayInputStream(bytes);
            }

            Path file = inMod(dry);
            return file == null ? null : () -> Files.newInputStream(file);
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return type == PackType.CLIENT_RESOURCES ? Set.of(MOD) : Set.of();
        }

        @Nullable
        @Override
        @SuppressWarnings("unchecked")
        public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) {
            return serializer == PackMetadataSection.TYPE ? (T)new PackMetadataSection(Component.literal("Stark Solution: wet plates"), 15) : null;
        }

        @Override
        public String packId() {
            return MOD + "_wet";
        }

        @Override
        public boolean isBuiltin() {
            return true;
        }

        @Override
        public void close() {
        }
    }
}
