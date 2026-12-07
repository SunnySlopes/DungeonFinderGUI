package com.sunnyslopes.dungeonfinder;

/**
 * GUI overlay of the submodule JNI bridge.
 * Adds cooperative cancel and maps UI-only versions (e.g. 26.4 → 26.3) without changing the engine.
 */
public final class DungeonBridge {
    private DungeonBridge() {}

    /**
     * Cooperative cancel for in-flight {@link #nativeSearch}/{@link #nativeSearchMulti}.
     * Uses {@code dungeon::Options::cancel} already present on the aio engine branch.
     */
    public static native void nativeSetCancel(boolean cancelled);

    /** Whether the native cancel flag is currently set. */
    public static native boolean nativeIsCancel();

    /** Request stop; native worker loops exit ASAP. */
    public static void requestCancel() {
        nativeSetCancel(true);
    }

    /** Clear cancel before starting a new search. */
    public static void clearCancel() {
        nativeSetCancel(false);
    }

    /**
     * Map UI version labels to an engine-supported profile.
     * 26.4 shares the 26.3 generation profile; aio engine lists through 26.3.
     */
    public static String engineVersion(String version) {
        if (version == null) {
            return null;
        }
        if ("26.4".equals(version)) {
            return "26.3";
        }
        return version;
    }

    /**
     * Search for confirmed spawners (monster rooms and/or mineshaft cave spiders).
     *
     * @param mobFilter    comma list skeleton,zombie,spider,cave_spider or "all" / null
     * @param layerFilter  comma list normal,deep or "all" / null (mineshaft ignores)
     * @param sourceFilter comma list dungeon,mineshaft or "all" / null
     * @param tileBlocks   horizontal tile size; &lt;=0 disables tiling
     */
    public static native Dungeon[] nativeSearch(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            String layerFilter,
            String sourceFilter,
            int tileBlocks);

    /**
     * Multi-link mode: AFK clusters with at least {@code minLinks} spawners in a 16-block sphere.
     * Layer is ignored. Mob/source filters still apply; sources mix when enabled.
     */
    public static native Cluster[] nativeSearchMulti(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            String sourceFilter,
            int minLinks,
            int tileBlocks);

    public static Dungeon[] search(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            String layerFilter) {
        return search(seed, version, minX, maxX, minZ, maxZ, threads, mobFilter, layerFilter, "all",
                2048);
    }

    public static Dungeon[] search(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            String layerFilter,
            int tileBlocks) {
        return search(seed, version, minX, maxX, minZ, maxZ, threads, mobFilter, layerFilter, "all",
                tileBlocks);
    }

    public static Dungeon[] search(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            String layerFilter,
            String sourceFilter,
            int tileBlocks) {
        return nativeSearch(
                seed,
                engineVersion(version),
                minX,
                maxX,
                minZ,
                maxZ,
                threads,
                mobFilter == null ? "all" : mobFilter,
                layerFilter == null ? "all" : layerFilter,
                sourceFilter == null ? "all" : sourceFilter,
                tileBlocks);
    }

    public static Cluster[] searchMulti(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            int minLinks) {
        return searchMulti(seed, version, minX, maxX, minZ, maxZ, threads, mobFilter, "all", minLinks,
                2048);
    }

    public static Cluster[] searchMulti(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            int minLinks,
            int tileBlocks) {
        return searchMulti(seed, version, minX, maxX, minZ, maxZ, threads, mobFilter, "all", minLinks,
                tileBlocks);
    }

    public static Cluster[] searchMulti(
            String seed,
            String version,
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int threads,
            String mobFilter,
            String sourceFilter,
            int minLinks,
            int tileBlocks) {
        return nativeSearchMulti(
                seed,
                engineVersion(version),
                minX,
                maxX,
                minZ,
                maxZ,
                threads,
                mobFilter == null ? "all" : mobFilter,
                sourceFilter == null ? "all" : sourceFilter,
                minLinks,
                tileBlocks);
    }
}
