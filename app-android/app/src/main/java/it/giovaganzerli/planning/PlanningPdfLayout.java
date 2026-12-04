package it.giovaganzerli.planning;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Single-line geometry shared by both portals; no Android dependencies. */
final class PlanningPdfLayout {
    static final float TIMELINE_WIDTH = 584, ROW_HEIGHT = 20;
    interface Measure { float width(String value, float size); }
    static final class Label {
        final PlanningExportData.Segment segment;
        final String text;
        final float from, to;
        float left, width;
        Label(PlanningExportData.Segment segment, LocalDate date, int first, int last) {
            this.segment = segment;
            text = (time(segment.from, date) + "-" + time(segment.to, date) + " / " + segment.label)
                .replace('\n', ' ').replace('\r', ' ');
            from = minute(segment.from, date, first, last);
            to = minute(segment.to, date, first, last);
        }
    }
    static final class Row {
        final List<Label> labels = new ArrayList<>();
        final String name;
        float font, nameFont;
        Row(String name) { this.name = name.replace('\n', ' ').replace('\r', ' '); }
    }
    static Row row(PlanningExportData.Person person, LocalDate date, int first, int last, Measure measure) {
        Row row = new Row(person.name);
        List<PlanningExportData.Segment> segments = new ArrayList<>(person.segments);
        segments.sort(Comparator.comparing((PlanningExportData.Segment s) -> s.from).thenComparing(s -> s.to));
        for (PlanningExportData.Segment segment : segments) row.labels.add(new Label(segment, date, first, last));
        float total = 0;
        for (Label label : row.labels) total += measure.width(label.text, 10);
        float gap = Math.min(4, (TIMELINE_WIDTH - 4) / (Math.max(1, row.labels.size()) * 2));
        float available = TIMELINE_WIDTH - 4 - gap * Math.max(0, row.labels.size() - 1);
        row.font = total > available ? 10 * available / total * .999f : 10;
        float right = 2 - gap;
        for (Label label : row.labels) {
            label.width = measure.width(label.text, row.font);
            label.left = Math.max(label.from + 2, right + gap);
            right = label.left + label.width;
        }
        if (right > TIMELINE_WIDTH - 2) {
            float next = TIMELINE_WIDTH - 2 + gap;
            for (int i = row.labels.size() - 1; i >= 0; i--) {
                Label label = row.labels.get(i);
                label.left = Math.min(label.left, next - gap - label.width);
                next = label.left;
            }
        }
        row.nameFont = Math.min(10, 10 * 172 / Math.max(1, measure.width(row.name, 10)));
        return row;
    }
    private static float minute(LocalDateTime value, LocalDate date, int first, int last) {
        return (Duration.between(date.atStartOfDay(), value).toMinutes() - first * 60) * TIMELINE_WIDTH / ((last - first) * 60);
    }
    private static String time(LocalDateTime value, LocalDate date) {
        long days = ChronoUnit.DAYS.between(date, value.toLocalDate());
        return value.getHour() + (value.getMinute() == 0 ? "" : String.format(Locale.ROOT, ":%02d", value.getMinute()))
            + (days > 0 ? " (+" + days + ")" : "");
    }
}
