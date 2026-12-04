package it.giovaganzerli.planning;

import java.time.*;
import java.util.*;
import org.json.*;

/** Synthetic fixtures only, no operational identities or captured portal responses. */
public class PlanningExportDataTest {
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
    interface Checked { void run() throws Exception; }
    static void rejects(Checked task, String label) throws Exception {
        try { task.run(); } catch (Exception expected) { return; }
        throw new AssertionError(label);
    }
    public static void main(String[] args) throws Exception {
        LocalDate day = LocalDate.of(2026, 12, 3);
        check(PlanningExportData.defaultDate(ZonedDateTime.of(day, LocalTime.of(11, 59), WorkdayRules.ZONE)).equals(day), "before noon defaults today");
        check(PlanningExportData.defaultDate(ZonedDateTime.of(day, LocalTime.NOON, WorkdayRules.ZONE)).equals(day.plusDays(1)), "noon defaults tomorrow");
        check(PlanningExportData.defaultDate(ZonedDateTime.of(2026, 12, 31, 23, 59, 0, 0, WorkdayRules.ZONE)).equals(LocalDate.of(2027, 1, 1)), "year boundary");
        check(PlanningExportData.defaultDate(ZonedDateTime.parse("2026-07-01T10:30:00Z")).equals(LocalDate.of(2026, 7, 2)), "Italian summer time, not device timezone");
        String id = "00000000-0000-0000-0000-000000000001";
        JSONObject period = new JSONObject().put("collaboratorUuid", id).put("fromHour", day + "T09:00:00")
            .put("toHour", day + "T13:00:00").put("translation", "Vendita").put("hourTypologyColor", "#243B74");
        JSONObject member = new JSONObject().put("collaboratorUuid", id).put("collaboratorName", "Persona").put("collaboratorFirsLastName", "Test")
            .put("periods", new JSONArray().put(period));
        JSONObject first = new JSONObject().put("teamName", "Squadra A").put("collaboratorsPlanningGlobalDto", new JSONArray().put(member));
        JSONObject second = new JSONObject().put("teamName", "Squadra B").put("collaboratorsPlanningGlobalDto", new JSONArray());
        JSONArray raw = new JSONArray().put(second).put(first);
        PlanningExportData.Choice a = new PlanningExportData.Choice("a", "Squadra A", false), b = new PlanningExportData.Choice("b", "Squadra B", false);
        PlanningExportData.Choice storeChoice = new PlanningExportData.Choice("STORE", "Negozio", true);
        check(PlanningExportData.defaultChoice(List.of(a, storeChoice, b), "a") == 1, "export defaults to whole store");
        check(PlanningExportData.defaultChoice(List.of(a, b), "b") == 1, "section-only permissions keep current team");
        check(PlanningExportData.defaultChoice(List.of(a, b), "missing") == 0, "section-only fallback");
        List<PlanningExportData.Group> selected = PlanningExportData.eplanning(raw, day, List.of(a));
        check(selected.size() == 1 && selected.get(0).people.get(0).name.equals("Persona Test"), "team and collaborator grouped");
        check(selected.get(0).people.get(0).segments.size() == 1, "all periods preserved");
        check(PlanningExportData.eplanning(raw, day, List.of(a, b)).size() == 2, "multiple teams");
        check(PlanningExportData.eplanning(raw, day, List.of(new PlanningExportData.Choice("STORE", "Negozio", true))).size() == 2, "store groups remain distinct");
        rejects(() -> PlanningExportData.eplanning(new JSONArray().put(first), day, List.of(b)), "missing selected team never produces partial PDF");
        rejects(() -> PlanningExportData.eplanning(new JSONArray().put(first).put(first), day, List.of(a)), "ambiguous team rejected");
        rejects(() -> PlanningExportData.eplanning(raw, day.plusDays(1), List.of(a)), "wrong day rejected");
        JSONObject effiplan = new JSONObject().put("members", new JSONArray().put(new JSONObject().put("uuid", "test-user").put("name", "Persona Test")))
            .put("shifts", new JSONArray().put(new JSONObject().put("collaboratorUuid", "test-user").put("fromHour", day + "T14:00")
                .put("toHour", day + "T16:00").put("absence", true).put("hourTypology", new JSONObject().put("code", "PAV").put("translation", "PAV").put("color", "#7E22CE"))));
        PlanningExportData.Group group = PlanningExportData.effiplan("Sezione", effiplan, day);
        check(group.people.size() == 1 && group.people.get(0).segments.get(0).label.equals("PAV"), "PAV timed work included");
        effiplan.getJSONArray("shifts").getJSONObject(0).getJSONObject("hourTypology").put("code", "TEST-LEAVE").put("translation", "Motivo riservato");
        check(PlanningExportData.effiplan("Sezione", effiplan, day).people.get(0).segments.get(0).label.equals("Indisponibilità"), "sensitive absence reason not copied to PDF");
        PlanningExportData.Group store = new PlanningExportData.Group("Popolazione");
        store.people.add(group.people.get(0));
        List<PlanningExportData.Group> regrouped = PlanningExportData.groupStore(store, List.of(group));
        check(regrouped.size() == 1 && regrouped.get(0).name.equals("Sezione"), "store assigned to section");
        PlanningExportData.Group overlap = new PlanningExportData.Group("Altra sezione"); overlap.people.add(group.people.get(0));
        regrouped = PlanningExportData.groupStore(store, List.of(group, overlap));
        check(regrouped.size() == 1 && regrouped.get(0).people.size() == 1 && regrouped.get(0).name.contains("più squadre"), "shared membership shown once, not invented or duplicated");
        rejects(() -> new PlanningExportData.Segment(day.atTime(12, 0), day.atTime(11, 0), "Turno", "#000000"), "invalid intervals rejected");
        pdfLayout(day);
        System.out.println("PlanningExportData: all tests passed");
    }
    private static void pdfLayout(LocalDate day) {
        PlanningPdfLayout.Measure measure = (value, size) -> value.length() * size * .5f;
        PlanningExportData.Person person = new PlanningExportData.Person("test", "Nome molto lungo ".repeat(20));
        for (int i = 0; i < 3; i++) person.segments.add(new PlanningExportData.Segment(
            day.atTime(21, i * 15), day.atTime(21, (i + 1) * 15), "Attività completa " + i, "#243B74"));
        PlanningPdfLayout.Row row = PlanningPdfLayout.row(person, day, 7, 22, measure);
        check(row.font == 10, "shift labels before shrinking");
        check(row.labels.get(2).left < row.labels.get(2).from, "closing-time labels shift left");
        check(row.nameFont < 10, "name stays on the same line");
        checkLayout(row);
        person.segments.add(new PlanningExportData.Segment(day.atTime(8, 0), day.atTime(8, 5), "Descrizione completa ".repeat(30), "#FF44DB"));
        row = PlanningPdfLayout.row(person, day, 7, 22, measure);
        check(row.font < 10, "reduce font when all full labels do not fit");
        checkLayout(row);
        PlanningExportData.Segment overnight = new PlanningExportData.Segment(day.atTime(23, 30), day.plusDays(1).atTime(1, 15), "Notturno", "#243B74");
        person.segments.clear(); person.segments.add(overnight);
        row = PlanningPdfLayout.row(person, day, 7, 26, measure);
        check(row.labels.get(0).text.equals("23:30-1:15 (+1) / Notturno"), "minute and next-day labels preserved");
        checkLayout(row);
    }
    private static void checkLayout(PlanningPdfLayout.Row row) {
        float end = -2;
        for (PlanningPdfLayout.Label label : row.labels) {
            check(label.left >= 1.99f && label.left + label.width <= 582.01f, "labels within timeline");
            check(label.left >= end + 3.99f, "no text overlap");
            check(label.text.endsWith(label.segment.label), "full labels preserved");
            end = label.left + label.width;
        }
    }
}
