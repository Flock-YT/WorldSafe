package me.lele.worldSafe.compat;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.event.block.BlockExplodeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class BlockExplosionSourceResolver {

    private final Map<BlockKey, TrackedSource> recentSources = new HashMap<>();
    private final Consumer<Runnable> nextTick;
    private final ServerCapabilities capabilities;
    private boolean cleanupScheduled;

    public BlockExplosionSourceResolver() {
        this(ServerCapabilities.detect());
    }

    public BlockExplosionSourceResolver(ServerCapabilities capabilities) {
        this(capabilities, capabilities::nextTick);
    }

    BlockExplosionSourceResolver(ServerCapabilities capabilities, Consumer<Runnable> nextTick) {
        this.capabilities = Objects.requireNonNull(capabilities, "capabilities");
        this.nextTick = nextTick;
    }

    public void remember(Block block) {
        if (block == null) {
            return;
        }
        if (!cleanupScheduled) {
            nextTick.accept(() -> {
                recentSources.clear();
                cleanupScheduled = false;
            });
            cleanupScheduled = true;
        }
        Block otherHalf = BedStructureResolver.DETECTED.getOtherHalf(block);
        BlockKey primaryKey = BlockKey.from(block);
        BlockKey otherKey = otherHalf == null ? null : BlockKey.from(otherHalf);
        consume(primaryKey);
        if (otherKey != null) {
            consume(otherKey);
        }
        TrackedSource source = new TrackedSource(block.getType().name(), primaryKey, otherKey);
        recentSources.put(primaryKey, source);
        if (otherKey != null) {
            recentSources.put(otherKey, source);
        }
    }

    public boolean isSource(BlockExplodeEvent event, String... materialAliases) {
        if (event == null) {
            return false;
        }

        Block eventBlock = event.getBlock();
        TrackedSource tracked = eventBlock == null ? null : consume(BlockKey.from(eventBlock));

        BlockState explodedState = capabilities.getExplodedBlockState(event);
        if (explodedState != null && explodedState.getType() != null
                && !MaterialMatcher.matches(explodedState, "AIR", "CAVE_AIR", "VOID_AIR")) {
            return MaterialMatcher.matches(explodedState, materialAliases);
        }

        if (eventBlock != null && !MaterialMatcher.matches(eventBlock, "AIR", "CAVE_AIR", "VOID_AIR")) {
            return MaterialMatcher.matches(eventBlock, materialAliases);
        }

        return tracked != null && MaterialMatcher.matchesName(tracked.getMaterialName(), materialAliases);
    }

    private TrackedSource consume(BlockKey key) {
        TrackedSource source = recentSources.remove(key);
        if (source != null) {
            recentSources.remove(source.primaryKey, source);
            if (source.otherKey != null) {
                recentSources.remove(source.otherKey, source);
            }
        }
        return source;
    }

    private static final class TrackedSource {
        private final String materialName;
        private final BlockKey primaryKey;
        private final BlockKey otherKey;

        private TrackedSource(String materialName, BlockKey primaryKey, BlockKey otherKey) {
            this.materialName = materialName;
            this.primaryKey = primaryKey;
            this.otherKey = otherKey;
        }

        private String getMaterialName() {
            return materialName;
        }
    }

    private static final class BlockKey {
        private final String worldName;
        private final int x;
        private final int y;
        private final int z;

        private BlockKey(String worldName, int x, int y, int z) {
            this.worldName = worldName;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private static BlockKey from(Block block) {
            World world = block.getWorld();
            String worldName = world == null ? "" : world.getName();
            return new BlockKey(worldName, block.getX(), block.getY(), block.getZ());
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof BlockKey)) {
                return false;
            }
            BlockKey key = (BlockKey) other;
            return x == key.x && y == key.y && z == key.z && worldName.equals(key.worldName);
        }

        @Override
        public int hashCode() {
            int result = worldName.hashCode();
            result = 31 * result + x;
            result = 31 * result + y;
            result = 31 * result + z;
            return result;
        }
    }
}
