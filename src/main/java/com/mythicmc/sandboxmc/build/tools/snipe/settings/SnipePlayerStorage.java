package com.mythicmc.sandboxmc.build.tools.snipe.settings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SnipePlayerStorage {
    private double range;
    private boolean ignoreBlocks;
    private boolean rangeShortcutEnabled = true;
    private List<Double> rangeAnchors;
    private SnipeVisibility shapeVisibility = SnipeVisibility.GLOWING;

    public static final double DEFAULT_RANGE = 7.0;
    public static final double MAX_RANGE = 80.0;
    public static final int MAX_ANCHORS = 7;
    private static final List<Double> DEFAULT_ANCHORS = Arrays.asList(5.0, 12.0, 25.0, 50.0);

    public SnipePlayerStorage() {
        this.range = DEFAULT_RANGE;
        this.ignoreBlocks = false;
        this.rangeAnchors = new ArrayList<>(DEFAULT_ANCHORS);
    }

    public double getRange() {
        return range;
    }

    public void setRange(double range) {
        this.range = range;
    }

    public boolean isIgnoreBlocks() {
        return ignoreBlocks;
    }

    public void setIgnoreBlocks(boolean ignoreBlocks) {
        this.ignoreBlocks = ignoreBlocks;
    }

    public boolean isRangeShortcutEnabled() {
        return rangeShortcutEnabled;
    }

    public void setRangeShortcutEnabled(boolean enabled) {
        this.rangeShortcutEnabled = enabled;
    }

    public List<Double> getRangeAnchors() {
        return new ArrayList<>(rangeAnchors);
    }

    public void setRangeAnchors(List<Double> updated) {
        this.rangeAnchors = new ArrayList<>(updated);
        Collections.sort(this.rangeAnchors);
    }

    public SnipeVisibility getShapeVisibility() {
        return shapeVisibility;
    }

    public void setShapeVisibility(SnipeVisibility visibility) {
        this.shapeVisibility = visibility;
    }
}
