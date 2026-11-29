package com.sunnyslopes.dungeonfinder.app;

import java.util.ArrayList;
import java.util.List;

public final class SearchParams {
    public String version = "1.21.1";
    public int threads = Math.max(1, Runtime.getRuntime().availableProcessors());
    public int minX = -512;
    public int maxX = 512;
    public int minZ = -512;
    public int maxZ = 512;
    public boolean multi;
    public int links = 2;
    public int tileSize = 2048;
    public boolean allowSkeleton = true;
    public boolean allowZombie = true;
    public boolean allowSpider = true;
    public boolean allowCaveSpider = true;
    public boolean allowNormal = true;
    public boolean allowDeep = true;
    public boolean sourceDungeon = true;
    public boolean sourceMineshaft = true;
    public final List<Long> seeds = new ArrayList<>();

    public String mobFilter() {
        List<String> parts = new ArrayList<>();
        if (allowSkeleton) parts.add("skeleton");
        if (allowZombie) parts.add("zombie");
        if (allowSpider) parts.add("spider");
        if (allowCaveSpider) parts.add("cave_spider");
        if (parts.isEmpty() || parts.size() == 4) return "all";
        return String.join(",", parts);
    }

    public String layerFilter() {
        if (allowNormal && allowDeep) return "all";
        if (allowNormal) return "normal";
        if (allowDeep) return "deep";
        return "all";
    }

    public String sourceFilter() {
        if (sourceDungeon && sourceMineshaft) return "all";
        if (sourceDungeon) return "dungeon";
        if (sourceMineshaft) return "mineshaft";
        return "all";
    }
}
