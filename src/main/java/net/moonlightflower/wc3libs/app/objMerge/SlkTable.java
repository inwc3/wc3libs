package net.moonlightflower.wc3libs.app.objMerge;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A SYLK table that keeps every cell exactly as written.
 * <p>
 * Merging rewrites whole game tables, so any drift in how a cell is spelled
 * -- a quoted {@code "1"} turning into a number, {@code 0.50} into
 * {@code 0.5}, an empty header cell vanishing and shifting the columns after
 * it -- would change thousands of base objects the map never touched. Cells
 * are therefore held as their raw {@code K} text, quotes included, and only
 * the cells the merge sets are spelled anew.
 * <p>
 * The first row is the header and the first column the object id. Rows
 * without an id are carried along untouched.
 */
public final class SlkTable {
    private final List<String> _columns = new ArrayList<>();
    private final Map<String, Integer> _columnIndex = new LinkedHashMap<>();
    private final List<Row> _rows = new ArrayList<>();
    private final Map<String, Row> _rowsById = new LinkedHashMap<>();
    private String _lineSeparator = "\r\n";
    private int _sourceLength;

    public final class Row {
        private String[] _cells;

        private Row(@Nonnull String[] cells) {
            _cells = cells;
        }

        /** @return the object id, or {@code null} for a row without one */
        @Nullable
        public String getId() {
            return unquote(_cells.length > 0 ? _cells[0] : null);
        }

        /** @return the raw cell text, quotes included, or {@code null} if empty */
        @Nullable
        public String getRaw(int column) {
            return column < _cells.length ? _cells[column] : null;
        }

        /** @return the cell's value with quotes removed, or {@code null} if empty */
        @Nullable
        public String get(@Nonnull String column) {
            int index = getColumnIndex(column);

            return index < 0 ? null : unquote(getRaw(index));
        }

        /** @param raw the raw cell text, quotes included; {@code null} empties the cell */
        public void setRaw(int column, @Nullable String raw) {
            if (column == 0) throw new IllegalArgumentException("the id column is set through the row");

            if (column >= _cells.length) _cells = Arrays.copyOf(_cells, column + 1);

            _cells[column] = raw;
        }
    }

    public SlkTable(@Nonnull List<String> columns) {
        for (String column : columns) addColumn(column);
    }

    private SlkTable() {
    }

    private void addColumn(@Nullable String name) {
        _columns.add(name);

        if (name != null) _columnIndex.putIfAbsent(name.toLowerCase(Locale.ROOT), _columns.size() - 1);
    }

    /** @return the header, with {@code null} for an empty header cell */
    @Nonnull
    public List<String> getColumns() {
        return Collections.unmodifiableList(_columns);
    }

    /** @return the index of the column, found without regard to case, or -1 */
    public int getColumnIndex(@Nonnull String name) {
        Integer index = _columnIndex.get(name.toLowerCase(Locale.ROOT));

        return index == null ? -1 : index;
    }

    @Nonnull
    public List<Row> getRows() {
        return Collections.unmodifiableList(_rows);
    }

    @Nullable
    public Row getRow(@Nonnull String id) {
        return _rowsById.get(id);
    }

    public boolean containsRow(@Nonnull String id) {
        return _rowsById.containsKey(id);
    }

    /** Appends an empty row for {@code id}, or returns the existing one. */
    @Nonnull
    public Row addRow(@Nonnull String id) {
        Row row = _rowsById.get(id);

        if (row != null) return row;

        String[] cells = new String[_columns.size()];

        cells[0] = quote(id);

        return append(cells);
    }

    /** Appends a copy of {@code source} under {@code id}; the id must be new. */
    @Nonnull
    public Row copyRow(@Nonnull Row source, @Nonnull String id) {
        if (_rowsById.containsKey(id)) throw new IllegalArgumentException("row " + id + " already exists");

        String[] cells = Arrays.copyOf(source._cells, Math.max(source._cells.length, _columns.size()));

        cells[0] = quote(id);

        return append(cells);
    }

    @Nonnull
    private Row append(@Nonnull String[] cells) {
        Row row = new Row(cells);

        _rows.add(row);

        String id = row.getId();

        if (id != null) _rowsById.putIfAbsent(id, row);

        return row;
    }

    /**
     * Lays {@code top} over this table the way the game stacks its data mods:
     * a balance or locale mod ships only the rows it changes, and each row it
     * ships replaces the one beneath whole. A column the mod's table lacks is
     * empty in its rows rather than kept from beneath: the 3.0.1 custom data's
     * UnitUI has no showAirToGround column, and the game reads 0 for every
     * flyer whose base row says 1 (measured in Castle Fight). Rows and
     * columns it adds are appended. Cells are addressed by column name and row
     * id, so {@code top}'s columns without a header and rows without an id,
     * which Blizzard's tables carry as blank padding, address nothing and are
     * left out.
     */
    public void overlay(@Nonnull SlkTable top) {
        int[] columns = new int[top._columns.size()];

        for (int i = 0; i < columns.length; i++) {
            String name = top._columns.get(i);

            if (i == 0) {
                columns[i] = 0;
            } else if (name == null) {
                columns[i] = -1;
            } else {
                int index = getColumnIndex(name);

                if (index < 0) {
                    addColumn(name);
                    index = _columns.size() - 1;
                }

                columns[i] = index;
            }
        }

        for (Map.Entry<String, Row> entry : top._rowsById.entrySet()) {
            String id = entry.getKey();
            if (id.isEmpty()) continue;

            Row row = entry.getValue();
            Row target = _rowsById.get(id);

            if (target == null) {
                target = addRow(id);
            } else {
                for (int i = 1; i < target._cells.length; i++) target._cells[i] = null;
            }

            for (int i = 1; i < row._cells.length && i < columns.length; i++) {
                if (row._cells[i] != null && columns[i] > 0) target.setRaw(columns[i], row._cells[i]);
            }
        }
    }

    @Nonnull
    public static String quote(@Nonnull String val) {
        return "\"" + val + "\"";
    }

    @Nullable
    public static String unquote(@Nullable String raw) {
        if (raw == null) return null;

        if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) return raw.substring(1, raw.length() - 1);

        return raw;
    }

    /**
     * Parses a SYLK file. Only {@code C} records carry data; their position
     * carries over from the previous record when {@code X} or {@code Y} is
     * left out, as the format allows.
     */
    @Nonnull
    public static SlkTable parse(@Nonnull byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);

        if (text.startsWith("﻿")) text = text.substring(1);

        SlkTable table = new SlkTable();

        table._lineSeparator = "\n";

        // Rows by y. The game's tables list their cells row by row, so the row
        // of the previous cell is usually the one wanted next.
        Map<Integer, String[]> grid = new java.util.TreeMap<>();
        String[] lastRow = null;
        int lastY = 0;
        int width = 0;
        int x = 1;
        int y = 1;
        int length = text.length();
        table._sourceLength = length;

        for (int start = 0; start < length; ) {
            boolean cell = text.startsWith("C;", start);
            String value = null;
            int partStart = start;
            int i = start;

            // Both field and record separators can occur inside quoted values.
            for (; i <= length; i++) {
                char c = i == length ? '\n' : text.charAt(i);
                if (i < length) {
                    if (c == '\\' && i + 1 < length) {
                        char escaped = text.charAt(i + 1);
                        if (escaped == '"' || escaped == '\\') {
                            i++;
                            continue;
                        }
                    }
                    if (c == '"') {
                        i = endOfQuotedValue(text, i);
                        if (i < length) continue;
                        c = '\n';
                    }
                    if (c != ';' && c != '\r' && c != '\n') continue;
                }

                if (cell && i > partStart) {
                    switch (text.charAt(partStart)) {
                        case 'X': x = Integer.parseInt(text, partStart + 1, i, 10); break;
                        case 'Y': y = Integer.parseInt(text, partStart + 1, i, 10); break;
                        case 'K': value = text.substring(partStart + 1, i); break;
                        default: break;
                    }
                }
                if (c != ';') break;
                partStart = i + 1;
            }

            int next = i + 1;
            if (next < length && text.charAt(i) == '\r' && text.charAt(next) == '\n') next++;
            if (start == 0 && i < length) table._lineSeparator = text.substring(i, next);
            start = next;

            if (value == null) continue;
            if (lastRow == null || lastY != y) {
                lastRow = grid.get(y);
                if (lastRow == null) grid.put(y, lastRow = new String[Math.max(16, Math.max(x, width))]);
                lastY = y;
            }

            if (x > lastRow.length) {
                lastRow = Arrays.copyOf(lastRow, Math.max(x, lastRow.length * 2));
                grid.put(y, lastRow);
            }

            lastRow[x - 1] = value;
            width = Math.max(width, x);
        }

        if (grid.isEmpty()) throw new IllegalArgumentException("SYLK file has no cells");

        boolean header = true;

        for (String[] cells : grid.values()) {
            String[] row = cells.length == width ? cells : Arrays.copyOf(cells, width);

            if (header) {
                for (String raw : row) table.addColumn(unquote(raw));

                header = false;
            } else {
                table.append(row);
            }
        }

        return table;
    }

    private static int endOfQuotedValue(String text, int openingQuote) {
        for (int quote = text.indexOf('"', openingQuote + 1); quote >= 0; quote = text.indexOf('"', quote + 1)) {
            int escape = quote;
            while (text.charAt(escape - 1) == '\\') escape--;
            if ((quote - escape) % 2 == 0) return quote;
        }
        return text.length();
    }

    @Nonnull
    public byte[] toBytes() {
        String nl = _lineSeparator;
        int width = _columns.size();

        for (Row row : _rows) width = Math.max(width, row._cells.length);

        // Each cell starts with its column, so that prefix is spelled once per column.
        String[] cellStarts = new String[width];

        for (int x = 0; x < width; x++) cellStarts[x] = "C;X" + (x + 1);

        // A parsed table usually writes back near its input size.
        StringBuilder sb = new StringBuilder(Math.max(16, _sourceLength));

        sb.append("ID;PWXL;N;E").append(nl);
        sb.append("B;X").append(width).append(";Y").append(_rows.size() + 1).append(";D0").append(nl);

        String[] header = new String[_columns.size()];

        for (int i = 0; i < header.length; i++) header[i] = _columns.get(i) == null ? null : quote(_columns.get(i));

        writeRow(sb, 1, header, cellStarts, nl);

        int y = 2;

        for (Row row : _rows) writeRow(sb, y++, row._cells, cellStarts, nl);

        sb.append("E").append(nl);

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void writeRow(@Nonnull StringBuilder sb, int y, @Nonnull String[] cells, @Nonnull String[] cellStarts,
                                 @Nonnull String nl) {
        boolean first = true;

        for (int x = 0; x < cells.length; x++) {
            if (cells[x] == null) continue;

            sb.append(cellStarts[x]);

            if (first) {
                sb.append(";Y").append(y);
                first = false;
            }

            sb.append(";K").append(cells[x]).append(nl);
        }

        // A row with no cells still has to occupy its line, or the rows
        // after it would move up; an empty id cell keeps it in place.
        if (first) sb.append("C;X1;Y").append(y).append(";K\"\"").append(nl);
    }
}
