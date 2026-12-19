package com.ahmed.deviceboard.draw;

import java.util.ArrayList;
import java.util.List;

/** One detail screen: a big figure, an optional chart, then rows and bars. */
public class Detail {
    public String title = "";
    public String big = "";
    public String bigUnit = "";
    public String sub = "";
    public float frac = -1f;             // -1 hides the ring
    public int accent = Theme.GREEN;
    public float[] chart = new float[0];
    public String chartNote = "";
    public String[] chartLabels = new String[0];
    public String barsTitle = "";
    public String actionLabel = "";
    public String note = "";
    public List<AppRow> appRows = new ArrayList<>();
    public List<Row> rows = new ArrayList<>();
    public List<Bar> bars = new ArrayList<>();

    public static class Row {
        public String label = "", value = "";
        public Row(String l, String v) { label = l; value = v; }
    }

    public static class AppRow {
        public String name = "", pkg = "", sub = "";
        public Object icon;
        public int color = Theme.RAM;
        public AppRow(String n, String p, String sub) { name = n; pkg = p; this.sub = sub; }
    }

    public static class Bar {
        public String label = "", value = "";
        public float frac;
        public Bar(String l, String v, float f) { label = l; value = v; frac = f; }
    }
}
