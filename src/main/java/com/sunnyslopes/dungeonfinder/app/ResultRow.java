package com.sunnyslopes.dungeonfinder.app;

/** One table row (single spawner or multi cluster). */
public final class ResultRow {
    public final long seed;
    public final boolean multi;
    public final int x;
    public final int y;
    public final int z;
    public final String mob;
    public final String layer;
    public final String source;
    public final int links;
    public final double originDistance;
    public final String spawnersSummary;
    public final String tpTarget;

    private ResultRow(long seed, boolean multi, int x, int y, int z, String mob, String layer,
                      String source, int links, double originDistance, String spawnersSummary,
                      String tpTarget) {
        this.seed = seed;
        this.multi = multi;
        this.x = x;
        this.y = y;
        this.z = z;
        this.mob = mob;
        this.layer = layer;
        this.source = source;
        this.links = links;
        this.originDistance = originDistance;
        this.spawnersSummary = spawnersSummary;
        this.tpTarget = tpTarget;
    }

    public static ResultRow single(long seed, int x, int y, int z, String mob, String layer,
                                   String source) {
        return new ResultRow(seed, false, x, y, z, mob, layer, source, 1,
                Math.sqrt(1.0 * x * x + y * y + z * z),
                x + "," + y + "," + z + ":" + mob, "/tp " + x + " " + y + " " + z);
    }

    public static ResultRow multi(long seed, int links, int ax, int ay, int az, double origin,
                                  String summary) {
        return new ResultRow(seed, true, ax, ay, az, "-", "-", "-", links, origin, summary,
                "/tp " + ax + " " + ay + " " + az);
    }
}
