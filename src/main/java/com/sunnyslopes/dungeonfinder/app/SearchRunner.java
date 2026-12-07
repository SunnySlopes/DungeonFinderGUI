package com.sunnyslopes.dungeonfinder.app;

import com.sunnyslopes.dungeonfinder.Cluster;
import com.sunnyslopes.dungeonfinder.Dungeon;
import com.sunnyslopes.dungeonfinder.DungeonBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingWorker;

public final class SearchRunner {
    public interface Listener {
        void onStarted();
        void onProgress(String message);
        void onSeedDone(long seed, List<ResultRow> rows);
        void onFinished(boolean cancelled);
        void onError(String message);
    }

    /** One EDT-safe event. Do not publish raw Object[] (varargs would unwrap it). */
    private abstract static class Event {}

    private static final class ProgressEvent extends Event {
        final String message;

        ProgressEvent(String message) {
            this.message = message;
        }
    }

    private static final class HitsEvent extends Event {
        final long seed;
        final List<ResultRow> rows;

        HitsEvent(long seed, List<ResultRow> rows) {
            this.seed = seed;
            this.rows = rows;
        }
    }

    private static final class ErrorEvent extends Event {
        final Throwable error;

        ErrorEvent(Throwable error) {
            this.error = error;
        }
    }

    private static final int MULTI_HALO = 16;

    private SwingWorker<Void, Event> worker;
    private final AtomicBoolean cancel = new AtomicBoolean(false);
    private final AtomicInteger generation = new AtomicInteger(0);

    public boolean isRunning() {
        return worker != null && !worker.isDone();
    }

    public void stop() {
        cancel.set(true);
        DungeonBridge.requestCancel();
        if (worker != null && !worker.isDone()) {
            worker.cancel(true);
        }
    }

    public void start(SearchParams params, Listener listener) {
        if (isRunning()) {
            stop();
        }
        cancel.set(false);
        DungeonBridge.clearCancel();
        final int runId = generation.incrementAndGet();
        worker = new SwingWorker<>() {
            private boolean shouldStop() {
                return cancel.get() || isCancelled() || DungeonBridge.nativeIsCancel();
            }

            @Override
            protected Void doInBackground() {
                publish(new ProgressEvent(I18n.get("status.started")));
                int index = 0;
                int seedTotal = params.seeds.size();
                for (Long seed : params.seeds) {
                    if (shouldStop()) {
                        break;
                    }
                    index++;
                    try {
                        searchSeed(seed, index, seedTotal, params);
                    } catch (Throwable e) {
                        if (!(e instanceof InterruptedException) && !cancel.get()) {
                            publish(new ErrorEvent(e));
                        }
                        return null;
                    }
                }
                return null;
            }

            private void searchSeed(long seed, int index, int seedTotal, SearchParams params) {
                int minX = Math.min(params.minX, params.maxX);
                int maxX = Math.max(params.minX, params.maxX);
                int minZ = Math.min(params.minZ, params.maxZ);
                int maxZ = Math.max(params.minZ, params.maxZ);
                int tile = params.tileSize > 0 ? params.tileSize : Math.max(maxX - minX + 1, 1);
                List<int[]> tiles = listTiles(minX, maxX, minZ, maxZ, tile);
                int tileTotal = tiles.size();
                List<ResultRow> collected = new ArrayList<>();
                int tileIndex = 0;
                for (int[] aabb : tiles) {
                    if (shouldStop()) {
                        return;
                    }
                    tileIndex++;
                    publishProgress(seed, index, seedTotal, tileIndex, tileTotal, collected.size(), aabb);
                    List<ResultRow> rows;
                    if (params.multi) {
                        rows = runMultiTile(seed, params, minX, maxX, minZ, maxZ, aabb);
                    } else {
                        rows = runRegion(seed, params, aabb[0], aabb[1], aabb[2], aabb[3]);
                    }
                    if (shouldStop()) {
                        return;
                    }
                    collected.addAll(rows);
                    publishProgress(seed, index, seedTotal, tileIndex, tileTotal, collected.size(), aabb);
                }
                if (shouldStop()) {
                    return;
                }
                List<ResultRow> ordered = finalizeRows(collected, params.multi);
                publish(new HitsEvent(seed, ordered));
            }

            private void publishProgress(long seed, int index, int seedTotal, int tileIndex, int tileTotal,
                                         int found, int[] aabb) {
                // Pass strings for integers so MessageFormat won't insert locale grouping commas.
                publish(new ProgressEvent(I18n.get(
                        "status.runningTile",
                        Long.toString(seed),
                        Integer.toString(index),
                        Integer.toString(seedTotal),
                        Integer.toString(tileIndex),
                        Integer.toString(tileTotal),
                        Integer.toString(found),
                        Integer.toString(aabb[0]),
                        Integer.toString(aabb[1]),
                        Integer.toString(aabb[2]),
                        Integer.toString(aabb[3]))));
            }

            @Override
            protected void process(List<Event> chunks) {
                if (runId != generation.get()) {
                    return;
                }
                for (Event event : chunks) {
                    if (event instanceof ProgressEvent progress) {
                        listener.onProgress(progress.message);
                    } else if (event instanceof HitsEvent hits) {
                        listener.onSeedDone(hits.seed, hits.rows);
                    } else if (event instanceof ErrorEvent err) {
                        Throwable e = err.error;
                        listener.onError(e.getMessage() == null ? e.toString() : e.getMessage());
                    }
                }
            }

            @Override
            protected void done() {
                if (runId != generation.get()) {
                    return;
                }
                boolean cancelled = cancel.get() || isCancelled();
                try {
                    listener.onFinished(cancelled);
                } catch (Throwable t) {
                    System.err.println("onFinished failed: " + t);
                    t.printStackTrace();
                }
            }
        };
        worker.execute();
    }

    static List<ResultRow> finalizeRows(List<ResultRow> collected, boolean multi) {
        List<ResultRow> rows = multi ? dedupeMulti(collected) : new ArrayList<>(collected);
        if (multi) {
            rows.sort(Comparator
                    .comparingInt((ResultRow r) -> r.links).reversed()
                    .thenComparingDouble(r -> r.originDistance));
        } else {
            rows.sort(Comparator.comparingDouble(r -> r.originDistance));
        }
        return rows;
    }

    private static List<ResultRow> dedupeMulti(List<ResultRow> collected) {
        Map<String, ResultRow> unique = new LinkedHashMap<>();
        for (ResultRow row : collected) {
            String key = row.links + "|" + row.x + "|" + row.y + "|" + row.z + "|" + row.spawnersSummary;
            unique.putIfAbsent(key, row);
        }
        return new ArrayList<>(unique.values());
    }

    /**
     * Split AABB into tiles. A single huge tile is further sliced so the UI can
     * report in-seed progress instead of freezing until the whole seed finishes.
     */
    static List<int[]> listTiles(int minX, int maxX, int minZ, int maxZ, int tile) {
        List<int[]> tiles = new ArrayList<>();
        int step = Math.max(1, tile);
        for (int x0 = minX; x0 <= maxX; x0 += step) {
            int x1 = Math.min(maxX, x0 + step - 1);
            for (int z0 = minZ; z0 <= maxZ; z0 += step) {
                int z1 = Math.min(maxZ, z0 + step - 1);
                tiles.add(new int[] {x0, x1, z0, z1});
                if (z1 == maxZ) {
                    break;
                }
            }
            if (x1 == maxX) {
                break;
            }
        }
        if (tiles.size() == 1) {
            tiles.clear();
            int spanX = maxX - minX + 1;
            int spanZ = maxZ - minZ + 1;
            int bands = 8;
            if (spanZ >= spanX) {
                int zStep = Math.max(16, ((spanZ + bands - 1) / bands + 15) / 16 * 16);
                for (int z0 = minZ; z0 <= maxZ; z0 += zStep) {
                    int z1 = Math.min(maxZ, z0 + zStep - 1);
                    tiles.add(new int[] {minX, maxX, z0, z1});
                    if (z1 == maxZ) {
                        break;
                    }
                }
            } else {
                int xStep = Math.max(16, ((spanX + bands - 1) / bands + 15) / 16 * 16);
                for (int x0 = minX; x0 <= maxX; x0 += xStep) {
                    int x1 = Math.min(maxX, x0 + xStep - 1);
                    tiles.add(new int[] {x0, x1, minZ, maxZ});
                    if (x1 == maxX) {
                        break;
                    }
                }
            }
        }
        return tiles;
    }

    /** Multi-tile with ±16 halo; keep clusters whose AFK lies in the core tile. */
    private static List<ResultRow> runMultiTile(long seed, SearchParams p, int worldMinX, int worldMaxX,
                                                int worldMinZ, int worldMaxZ, int[] core) {
        int coreX0 = core[0];
        int coreX1 = core[1];
        int coreZ0 = core[2];
        int coreZ1 = core[3];
        int minX = Math.max(worldMinX, coreX0 - MULTI_HALO);
        int maxX = Math.min(worldMaxX, coreX1 + MULTI_HALO);
        int minZ = Math.max(worldMinZ, coreZ0 - MULTI_HALO);
        int maxZ = Math.min(worldMaxZ, coreZ1 + MULTI_HALO);
        List<ResultRow> rows = runRegion(seed, p, minX, maxX, minZ, maxZ);
        List<ResultRow> owned = new ArrayList<>();
        for (ResultRow row : rows) {
            if (row.x >= coreX0 && row.x <= coreX1 && row.z >= coreZ0 && row.z <= coreZ1) {
                owned.add(row);
            }
        }
        return owned;
    }

    private static List<ResultRow> runRegion(long seed, SearchParams p, int minX, int maxX, int minZ,
                                             int maxZ) {
        List<ResultRow> out = new ArrayList<>();
        String seedText = Long.toString(seed);
        // tileBlocks=0: this call already covers one GUI tile.
        if (p.multi) {
            Cluster[] clusters = DungeonBridge.searchMulti(
                    seedText, p.version, minX, maxX, minZ, maxZ, p.threads, p.mobFilter(),
                    p.sourceFilter(), p.links, 0);
            if (clusters == null) {
                return out;
            }
            for (Cluster c : clusters) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < c.spawners.length; i++) {
                    Dungeon d = c.spawners[i];
                    if (i > 0) {
                        sb.append(';');
                    }
                    sb.append(d.x).append(',').append(d.y).append(',').append(d.z).append(':').append(d.mob)
                            .append('/').append(d.source);
                }
                out.add(ResultRow.multi(seed, c.links, c.afkX, c.afkY, c.afkZ, c.originDistance, sb.toString()));
            }
        } else {
            Dungeon[] hits = DungeonBridge.search(
                    seedText, p.version, minX, maxX, minZ, maxZ, p.threads, p.mobFilter(), p.layerFilter(),
                    p.sourceFilter(), 0);
            if (hits == null) {
                return out;
            }
            for (Dungeon d : hits) {
                out.add(ResultRow.single(seed, d.x, d.y, d.z, d.mob, d.layer, d.source));
            }
        }
        return out;
    }
}
