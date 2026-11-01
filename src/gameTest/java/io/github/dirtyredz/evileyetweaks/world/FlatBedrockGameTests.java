package io.github.dirtyredz.evileyetweaks.world;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.BedrockSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Generates a real Nether chunk (noise, then surface rules) off-world with the vanilla Nether noise
 * settings and counts bedrock per layer: one flat floor and one flat roof, and the vanilla gradient
 * when the feature is off.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FlatBedrockGameTests {
    private static final String FLAT = "evileye_tweaks_bedrock_flat";
    private static final String VANILLA = "evileye_tweaks_bedrock_vanilla";
    private static final int TOP = 127;
    private static final DensityFunctions.BeardifierOrMarker NO_STRUCTURES = new DensityFunctions.BeardifierOrMarker() {
        @Override
        public double compute(DensityFunction.FunctionContext context) {
            return 0;
        }

        @Override
        public double minValue() {
            return 0;
        }

        @Override
        public double maxValue() {
            return 0;
        }
    };

    private FlatBedrockGameTests() {
    }

    @BeforeBatch(batch = FLAT)
    public static void flat(ServerLevel level) {
        TweaksConfig.applyBedrock(new BedrockSettings(true));
    }

    @AfterBatch(batch = FLAT)
    public static void restoreFlat(ServerLevel level) {
        TweaksConfig.reload();
    }

    @BeforeBatch(batch = VANILLA)
    public static void vanilla(ServerLevel level) {
        TweaksConfig.applyBedrock(new BedrockSettings(false));
    }

    @AfterBatch(batch = VANILLA)
    public static void restoreVanilla(ServerLevel level) {
        TweaksConfig.reload();
    }

    /** Bedrock count per y (0..127) in one freshly generated Nether chunk. */
    private static int[] netherBedrock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryAccess registries = level.registryAccess();
        Holder<NoiseGeneratorSettings> settings = registries.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(NoiseGeneratorSettings.NETHER);
        Registry<Biome> biomes = registries.registryOrThrow(Registries.BIOME);
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(
                new FixedBiomeSource(biomes.getHolderOrThrow(Biomes.NETHER_WASTES)), settings);
        RandomState random = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 20261020L);
        LevelHeightAccessor height = LevelHeightAccessor.create(0, 128);
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(helper.absolutePos(BlockPos.ZERO)), UpgradeData.EMPTY, height, biomes, null);
        // Build the noise chunk here, without structure terrain adaptation: the generator would otherwise ask the
        // live level for structure starts from a worker thread while this (server) thread waits on it.
        chunk.getOrCreateNoiseChunk(c -> NoiseChunk.forChunk(c, random, NO_STRUCTURES, settings.value(),
                (x, y, z) -> new Aquifer.FluidStatus(32, Blocks.LAVA.defaultBlockState()), Blender.empty()));
        generator.createBiomes(random, Blender.empty(), level.structureManager(), chunk).join();
        chunk.setPersistedStatus(ChunkStatus.BIOMES);
        generator.fillFromNoise(Blender.empty(), random, level.structureManager(), chunk).join();
        chunk.setPersistedStatus(ChunkStatus.NOISE);
        generator.buildSurface(chunk, new WorldGenerationContext(generator, height), random, level.structureManager(),
                new BiomeManager(chunk, BiomeManager.obfuscateSeed(20261020L)), biomes, Blender.empty());
        int[] counts = new int[TOP + 1];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int y = 0; y <= TOP; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    if (chunk.getBlockState(pos.set(baseX + x, y, baseZ + z)).is(Blocks.BEDROCK)) {
                        counts[y]++;
                    }
                }
            }
        }
        return counts;
    }

    private static int sum(int[] counts, int from, int to) {
        int total = 0;
        for (int y = from; y <= to; y++) {
            total += counts[y];
        }
        return total;
    }

    @GameTest(template = EMPTY, batch = FLAT, timeoutTicks = 400)
    public static void netherFloorAndRoofAreOneFlatLayer(GameTestHelper helper) {
        int[] counts = netherBedrock(helper);
        check(counts[0] == 256, "the floor layer should be solid bedrock, got " + counts[0]);
        check(counts[TOP] == 256, "the roof layer should be solid bedrock, got " + counts[TOP]);
        check(sum(counts, 1, TOP - 1) == 0, "no bedrock between floor and roof, got " + sum(counts, 1, TOP - 1));
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = VANILLA, timeoutTicks = 400)
    public static void vanillaGradientWhenOff(GameTestHelper helper) {
        int[] counts = netherBedrock(helper);
        check(sum(counts, 1, 4) > 0, "the vanilla floor gradient should reach above the bottom layer");
        check(sum(counts, TOP - 4, TOP - 1) > 0, "the vanilla roof gradient should reach below the top layer");
        helper.succeed();
    }
}
