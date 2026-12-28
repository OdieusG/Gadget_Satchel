package io.github.odieusg.gadgetsatchel.core;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The ores the detector looks for, in order of value, with the light colour for each. */
public final class OreList {
    private final Map<String, Integer> rank = new LinkedHashMap<>();
    private final Map<String, Integer> color = new LinkedHashMap<>();

    private OreList() {
    }

    public static OreList parse(List<String> entries) {
        OreList list = new OreList();
        for (String entry : entries) {
            int split = entry.lastIndexOf('=');
            if (split <= 0) {
                continue;
            }
            String id = entry.substring(0, split).trim();
            if (list.rank.containsKey(id)) {
                continue;
            }
            list.rank.put(id, list.rank.size());
            list.color.put(id, parseColor(entry.substring(split + 1), 0xFFFFFF));
        }
        return list;
    }

    public static int parseColor(String text, int fallback) {
        String value = text.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        try {
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    public boolean contains(String blockId) {
        return rank.containsKey(blockId);
    }

    /** Lower is more valuable; -1 when the block isn't an ore on the list. */
    public int rank(String blockId) {
        Integer value = rank.get(blockId);
        return value == null ? -1 : value;
    }

    public int color(String blockId) {
        Integer value = color.get(blockId);
        return value == null ? 0xFFFFFF : value;
    }

    public Collection<String> ids() {
        return rank.keySet();
    }

    /** The most valuable of {@code blockIds}, or null when none is on the list. */
    public String best(Iterable<String> blockIds) {
        String best = null;
        int bestRank = Integer.MAX_VALUE;
        for (String id : blockIds) {
            int r = rank(id);
            if (r >= 0 && r < bestRank) {
                bestRank = r;
                best = id;
            }
        }
        return best;
    }
}
