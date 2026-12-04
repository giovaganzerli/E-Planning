package it.giovaganzerli.planning;

import java.time.LocalDate;
import java.util.*;
import org.json.*;

final class PlanningExportSource {
    interface Reader { Object read(String endpoint) throws Exception; }
    private final Reader reader;
    private final EffiplanApi effiplan;
    private final String base, division;
    PlanningExportSource(Reader reader, String base, String division, EffiplanApi effiplan) {
        this.reader = reader; this.base = base; this.division = division; this.effiplan = effiplan;
    }
    List<PlanningExportData.Choice> choices() throws Exception {
        List<PlanningExportData.Choice> result = new ArrayList<>();
        if (effiplan == null) {
            if (division.isEmpty()) throw new Exception("Negozio non disponibile nel profilo");
            result.add(new PlanningExportData.Choice("STORE", "Tutto il negozio · " + division, true));
            for (SetupRules.Team team : SetupData.eplanningTeams(reader.read(base + "/lite/api/v2/teams?personnelDivision=" + encode(division))))
                result.add(new PlanningExportData.Choice(team.key, team.title, false));
        } else {
            JSONArray populations = effiplan.populations();
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < populations.length(); i++) {
                JSONObject choice = populations.getJSONObject(i);
                String key = choice.getString("key"), type = choice.getString("type"), value = choice.getString("value");
                if ("DEFAULT".equals(key) || "EMP".equals(type)) continue;
                String identity = type + ":" + value;
                if (!seen.add(identity)) continue;
                result.add(new PlanningExportData.Choice(key, choice.getString("title"), !"SEH".equals(type)));
            }
        }
        if (result.isEmpty()) throw new Exception("Nessuna squadra esportabile disponibile per questa sessione");
        return result;
    }
    List<PlanningExportData.Group> read(LocalDate date, List<PlanningExportData.Choice> selected, List<PlanningExportData.Choice> available) throws Exception {
        if (selected.isEmpty()) throw new Exception("Seleziona almeno una squadra");
        for (PlanningExportData.Choice choice : selected) {
            if (!available.contains(choice) || (choice.store && selected.size() != 1)) throw new Exception("Selezione non valida");
        }
        if (effiplan == null) {
            Object raw = reader.read(base + "/lite/planning/api/v2/planning/planningGlobalByCollaboratorProfile?filter[personnelDivision]="
                + encode(division) + "&filter[date]=" + date);
            if (!(raw instanceof JSONArray)) throw new Exception("Planning globale non disponibile per questa data");
            return PlanningExportData.eplanning((JSONArray) raw, date, selected);
        }
        List<PlanningExportData.Group> groups = new ArrayList<>();
        if (selected.get(0).store) {
            PlanningExportData.Choice store = selected.get(0);
            PlanningExportData.Group population = PlanningExportData.effiplan(store.title, effiplan.exportTeam(date, store.key), date);
            // Read every authorised section so the document can group the store by actual API rosters.
            for (PlanningExportData.Choice choice : available) if (!choice.store) {
                if (Thread.currentThread().isInterrupted()) throw new java.io.InterruptedIOException();
                groups.add(PlanningExportData.effiplan(choice.title, effiplan.exportTeam(date, choice.key), date));
            }
            return PlanningExportData.groupStore(population, groups);
        }
        for (PlanningExportData.Choice choice : selected) {
            if (Thread.currentThread().isInterrupted()) throw new java.io.InterruptedIOException();
            groups.add(PlanningExportData.effiplan(choice.title, effiplan.exportTeam(date, choice.key), date));
        }
        PlanningExportData.sort(groups); return groups;
    }
    private static String encode(String text) throws Exception { return java.net.URLEncoder.encode(text, "UTF-8"); }
}
