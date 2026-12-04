package it.giovaganzerli.planning;

import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Vector A4 landscape output, full-width tables and single-line person rows. */
final class PlanningPdf {
    static final class LayoutException extends IOException {
        LayoutException() { super("Il titolo della squadra è troppo lungo per una pagina A4."); }
    }
    private static final int WIDTH = 842, HEIGHT = 595, INK = Color.rgb(25, 42, 74);
    private static final float BOTTOM = 548, ROW_HEIGHT = PlanningPdfLayout.ROW_HEIGHT;
    private final PdfDocument document = new PdfDocument();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private PdfDocument.Page page;
    private Canvas canvas;
    private int pageNumber;
    private float y;
    private LocalDate date;
    private String portal, selection;
    private int firstHour, lastHour;
    static File create(File cache, LocalDate date, String portal, String selection, java.util.List<PlanningExportData.Group> groups) throws Exception {
        return create(cache, date, portal, selection, groups, false);
    }
    static File create(File cache, LocalDate date, String portal, String selection, java.util.List<PlanningExportData.Group> groups, boolean compactPopulation) throws Exception {
        groups = new ArrayList<>(groups);
        groups.removeIf(group -> group.people.stream().noneMatch(person -> !person.segments.isEmpty()));
        if (groups.isEmpty()) throw new IOException("Nessuna persona pianificata per questa data");
        File directory = new File(cache, "planning-exports");
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cartella export non disponibile");
        long cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L;
        File[] old = directory.listFiles();
        if (old != null) for (File file : old) if (file.isFile() && file.getName().endsWith(".pdf") && file.lastModified() < cutoff) file.delete();
        File output = new File(directory, "Planning-" + date + "-" + UUID.randomUUID() + ".pdf");
        PlanningPdf renderer = new PlanningPdf();
        try {
            renderer.date = date; renderer.portal = portal; renderer.selection = selection;
            renderer.firstHour = 7; renderer.lastHour = 22;
            for (PlanningExportData.Group group : groups) for (PlanningExportData.Person person : group.people) for (PlanningExportData.Segment segment : person.segments) {
                renderer.firstHour = Math.min(renderer.firstHour, (int) Math.floor(renderer.minutes(segment.from) / 60));
                renderer.lastHour = Math.max(renderer.lastHour, (int) Math.ceil(renderer.minutes(segment.to) / 60));
            }
            if (compactPopulation) renderer.population(groups);
            else for (PlanningExportData.Group group : groups) renderer.group(group);
            renderer.finishPage();
            try (FileOutputStream stream = new FileOutputStream(output)) { renderer.document.writeTo(stream); }
            return output;
        } catch (Exception failure) { output.delete(); throw failure; }
        finally { renderer.document.close(); }
    }
    private java.util.List<String> wrap(String value, float size, float width) {
        font(size, false);
        String remaining = value.replace('\n', ' ').replace('\r', ' ').trim();
        java.util.List<String> lines = new ArrayList<>();
        while (!remaining.isEmpty()) {
            int count = Math.max(1, paint.breakText(remaining, true, width, null));
            if (count < remaining.length()) {
                int space = remaining.lastIndexOf(' ', count);
                if (space > count / 2) count = space;
            }
            lines.add(remaining.substring(0, count).trim()); remaining = remaining.substring(count).trim();
        }
        if (lines.isEmpty()) lines.add("");
        return lines;
    }
    private void population(java.util.List<PlanningExportData.Group> groups) throws LayoutException {
        startPage(true);
        int row = 0;
        for (PlanningExportData.Group group : groups) {
            java.util.List<String> title = wrap(group.name, 10.5f, 778);
            float height = title.size() * 12.5f + 10;
            if (height + ROW_HEIGHT > BOTTOM - 105) throw new LayoutException();
            if (y + height + ROW_HEIGHT > BOTTOM) startPage(true);
            header(title, height);
            for (PlanningExportData.Person person : group.people) {
                if (y + ROW_HEIGHT > BOTTOM) {
                    startPage(true);
                    title = wrap(group.name + " · continua", 10.5f, 778);
                    height = title.size() * 12.5f + 10;
                    if (height + ROW_HEIGHT > BOTTOM - 105) throw new LayoutException();
                    header(title, height);
                }
                person(person, row++);
            }
        }
    }
    private void header(java.util.List<String> lines, float height) {
        rect(28, y, 786, height, Color.rgb(232, 240, 250));
        float baseline = y + 14;
        for (String line : lines) { text(line, 32, baseline, 10.5f, true, INK, 778); baseline += 12.5f; }
        y += height;
    }
    private void startPage(boolean population) {
        finishPage();
        page = document.startPage(new PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, ++pageNumber).create());
        canvas = page.getCanvas(); canvas.drawColor(Color.WHITE);
        text("E-PLANNING · PLANNING GIORNALIERO", 28, population ? 29 : 31, population ? 15 : 16, true, INK, 780);
        text(date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN)) + " · " + portal, 28, population ? 48 : 52, population ? 11 : 12, false, INK, 780);
        text(selection, 28, population ? 64 : 69, 9, false, Color.DKGRAY, 780);
        if (population) {
            text("Intera popolazione · tabella a tutta pagina", 28, 80, 8, false, Color.DKGRAY, 780);
            text("COLLABORATORE", 32, 99, 9, true, Color.DKGRAY, 172);
            hours(218, 584, 99, 8);
            y = 105;
        }
    }
    private void section(String group, boolean continued) {
        startPage(false);
        rect(28, 82, 786, 28, Color.rgb(232, 240, 250));
        text(group + (continued ? " · continua" : ""), 36, 101, 12, true, INK, 770);
        text("COLLABORATORE", 34, 128, 9, true, Color.DKGRAY, 170);
        hours(218, 584, 128, 8);
        y = 140;
    }
    private void finishPage() {
        if (page == null) return;
        text("Documento generato dalla sessione del portale · dati personali: condividere solo con destinatari autorizzati", 28, HEIGHT - 26, 8, false, Color.DKGRAY, 705);
        text("Pagina " + pageNumber, 747, HEIGHT - 26, 8, false, Color.DKGRAY, 70);
        document.finishPage(page); page = null;
    }
    private void group(PlanningExportData.Group group) {
        section(group.name, false);
        int row = 0;
        for (PlanningExportData.Person person : group.people) {
            if (y + ROW_HEIGHT > BOTTOM) section(group.name, true);
            person(person, row++);
        }
    }
    private void person(PlanningExportData.Person person, int number) {
        if (number % 2 == 0) rect(28, y, 786, ROW_HEIGHT, Color.rgb(247, 248, 250));
        PlanningPdfLayout.Row row = PlanningPdfLayout.row(person, date, firstHour, lastHour, (value, size) -> {
            font(size, false); return paint.measureText(value);
        });
        text(row.name, 32, y + (ROW_HEIGHT + row.nameFont) / 2 - 1, row.nameFont, false, INK, Float.MAX_VALUE);
        for (PlanningPdfLayout.Label label : row.labels)
            rect(218 + label.from, y + 2, label.to - label.from, 16, color(label.segment.color));
        float baseline = y + 2 + (16 + row.font) / 2 - 1;
        for (PlanningPdfLayout.Label label : row.labels)
            text(label.text, 218 + label.left, baseline, row.font, false, Color.BLACK, Float.MAX_VALUE);
        // A label can cross a bar boundary: use the actual background contrast
        // for each portion, not one text color for the whole overflowing label.
        for (PlanningPdfLayout.Label bar : row.labels) {
            canvas.save(); canvas.clipRect(218 + bar.from, y + 2, 218 + bar.to, y + 18);
            for (PlanningPdfLayout.Label label : row.labels)
                if (label.left < bar.to && label.left + label.width > bar.from)
                    text(label.text, 218 + label.left, baseline, row.font, false, contrast(color(bar.segment.color)), Float.MAX_VALUE);
            canvas.restore();
        }
        paint.setColor(Color.rgb(226, 232, 240)); paint.setStrokeWidth(.4f);
        canvas.drawLine(28, y + ROW_HEIGHT, 814, y + ROW_HEIGHT, paint);
        y += ROW_HEIGHT;
    }
    private void hours(float left, float width, float baseline, float size) {
        float cell = width / (lastHour - firstHour);
        for (int hour = firstHour; hour <= lastHour; hour++) {
            String label = String.format(Locale.ITALIAN, "%02d", hour % 24) + (hour >= 24 ? "+" + hour / 24 : "");
            font(size, false);
            float fitted = Math.min(size, size * (cell - 1) / Math.max(1, paint.measureText(label)));
            paint.setTextSize(fitted);
            text(label, left + (hour - firstHour) * cell - paint.measureText(label) / 2, baseline, fitted, false, Color.DKGRAY, cell - 1);
        }
    }
    private static int color(String value) {
        try { return Color.parseColor(value); } catch (Exception ignored) { return INK; }
    }
    private static double channel(int value) {
        double v = value / 255.0;
        return v <= .04045 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4);
    }
    private static int contrast(int color) {
        double luminance = .2126 * channel(Color.red(color)) + .7152 * channel(Color.green(color)) + .0722 * channel(Color.blue(color));
        return (luminance + .05) / .05 >= 1.05 / (luminance + .05) ? Color.BLACK : Color.WHITE;
    }
    private float minutes(LocalDateTime value) { return Duration.between(date.atStartOfDay(), value).toMinutes(); }
    private void rect(float x, float y, float width, float height, int color) {
        paint.setColor(color); canvas.drawRect(x, y, x + width, y + height, paint);
    }
    private void font(float size, boolean bold) {
        paint.setTextSize(size); paint.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
    }
    private void text(String value, float x, float baseline, float size, boolean bold, int color, float maxWidth) {
        font(size, bold); paint.setColor(color);
        String single = value.replace('\n', ' ').replace('\r', ' ');
        if (paint.measureText(single) > maxWidth) {
            int end = paint.breakText(single, true, Math.max(0, maxWidth - paint.measureText("…")), null);
            single = single.substring(0, end) + "…";
        }
        canvas.drawText(single, x, baseline, paint);
    }
}
