package it.giovaganzerli.planning;

import java.time.*;
import java.util.*;
import org.json.*;

/** In-memory export model, independent of the current chart and its display filters. */
final class PlanningExportData {
    static final class Choice {
        final String key, title;
        final boolean store;
        Choice(String key, String title, boolean store) { this.key = key; this.title = title; this.store = store; }
    }
    static final class Segment {
        final LocalDateTime from, to;
        final String label, color;
        Segment(LocalDateTime from, LocalDateTime to, String label, String color) {
            if (!to.isAfter(from) || Duration.between(from, to).toMinutes() > 48 * 60) throw new IllegalArgumentException("Orari non validi");
            this.from = from; this.to = to; this.label = label; this.color = color;
        }
    }
    static final class Person {
        final String id, name;
        final List<Segment> segments = new ArrayList<>();
        Person(String id, String name) { this.id = id; this.name = name.trim().isEmpty() ? "Collaboratore" : name.trim(); }
    }
    static final class Group {
        final String name;
        final List<Person> people = new ArrayList<>();
        Group(String name) { this.name = name; }
    }
    static LocalDate defaultDate(ZonedDateTime now) {
        ZonedDateTime local = now.withZoneSameInstant(WorkdayRules.ZONE);
        return local.toLocalDate().plusDays(local.getHour() >= 12 ? 1 : 0);
    }
    static int defaultChoice(List<Choice> choices, String currentTeam) {
        int store = -1, current = -1;
        for (int i = 0; i < choices.size(); i++) {
            Choice choice = choices.get(i);
            if (choice.key.equals(currentTeam)) current = i;
            if (choice.store && store < 0) store = i;
        }
        if (current >= 0 && choices.get(current).store) return current;
        return store >= 0 ? store : current >= 0 ? current : 0;
    }
    static List<Group> eplanning(JSONArray raw, LocalDate date, List<Choice> choices) throws Exception {
        List<Group> result = new ArrayList<>();
        Set<String> wanted = new HashSet<>(), matched = new HashSet<>();
        boolean store = choices.size() == 1 && choices.get(0).store;
        for (Choice choice : choices) if (!choice.store) wanted.add(choice.title.trim().toLowerCase(Locale.ROOT));
        Set<String> groupNames = new HashSet<>();
        for (int i = 0; i < raw.length(); i++) {
            JSONObject item = raw.getJSONObject(i);
            String name = item.getString("teamName"), key = name.trim().toLowerCase(Locale.ROOT);
            if (!store && !wanted.contains(key)) continue;
            if (!groupNames.add(key)) throw new Exception("Nome squadra ambiguo nel planning globale");
            matched.add(key);
            Group group = new Group(name);
            JSONArray people = item.getJSONArray("collaboratorsPlanningGlobalDto");
            Set<String> seen = new HashSet<>();
            for (int j = 0; j < people.length(); j++) {
                JSONObject member = people.getJSONObject(j);
                String id = member.getString("collaboratorUuid");
                if (!SetupData.uuid(id) || !seen.add(id)) throw new Exception("Elenco collaboratori non valido");
                Person person = new Person(id, member.optString("collaboratorName") + " " + member.optString("collaboratorFirsLastName"));
                JSONArray periods = member.getJSONArray("periods");
                for (int k = 0; k < periods.length(); k++) {
                    JSONObject period = periods.getJSONObject(k);
                    if (!id.equals(period.getString("collaboratorUuid"))) throw new Exception("Identità turno non corrispondente");
                    LocalDateTime from = LocalDateTime.parse(period.getString("fromHour")), to = LocalDateTime.parse(period.getString("toHour"));
                    if (!from.toLocalDate().equals(date)) throw new Exception("Il portale ha restituito una data diversa");
                    person.segments.add(new Segment(from, to, period.optString("translation", "Turno"), period.optString("hourTypologyColor", "#243B74")));
                }
                group.people.add(person);
            }
            result.add(group);
        }
        if (!store && !matched.containsAll(wanted)) throw new Exception("Una squadra selezionata non è disponibile per questa data");
        if (result.isEmpty()) throw new Exception("Il portale non ha restituito planning esportabili per questa data");
        sort(result); return result;
    }
    static Group effiplan(String title, JSONObject raw, LocalDate date) throws Exception {
        Group group = new Group(title);
        Map<String, Person> members = new LinkedHashMap<>();
        JSONArray people = raw.getJSONArray("members");
        for (int i = 0; i < people.length(); i++) {
            JSONObject item = people.getJSONObject(i);
            String id = item.getString("uuid");
            if (id.isEmpty() || members.containsKey(id)) throw new Exception("Elenco Effiplan incompleto");
            members.put(id, new Person(id, item.getString("name")));
        }
        JSONArray shifts = raw.getJSONArray("shifts");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < shifts.length(); i++) {
            JSONObject shift = shifts.getJSONObject(i);
            Person person = members.get(shift.getString("collaboratorUuid"));
            if (person == null) throw new Exception("Collaboratore Effiplan non corrispondente");
            LocalDateTime from = LocalDateTime.parse(shift.getString("fromHour")), to = LocalDateTime.parse(shift.getString("toHour"));
            if (!from.toLocalDate().equals(date)) throw new Exception("Data Effiplan non corrispondente");
            JSONObject type = shift.getJSONObject("hourTypology");
            String label = shift.optBoolean("allDay") ? "Tutta la giornata" : type.optString("translation", "Turno");
            // Absence reasons may contain sensitive details: do not copy them into a shared document.
            if (shift.optBoolean("absence") && !type.optString("code").equalsIgnoreCase("PAV")) label = "Indisponibilità";
            String key = person.id + "|" + from + "|" + to + "|" + label;
            if (seen.add(key)) person.segments.add(new Segment(from, to, label, type.optString("color", "#243B74")));
        }
        group.people.addAll(members.values()); return group;
    }
    /** Assign a store roster once, using section rosters, without inventing a unique membership. */
    static List<Group> groupStore(Group store, List<Group> sections) {
        Map<String, Group> grouped = new LinkedHashMap<>();
        for (Person person : store.people) {
            Set<String> names = new LinkedHashSet<>();
            for (Group section : sections) for (Person member : section.people) if (member.id.equals(person.id)) names.add(section.name);
            String name = names.size() == 1 ? names.iterator().next() : names.isEmpty() ? "Squadra non indicata dal portale" : "Collaboratori presenti in più squadre";
            grouped.computeIfAbsent(name, Group::new).people.add(person);
        }
        List<Group> result = new ArrayList<>(grouped.values());
        if (result.isEmpty()) result.add(store);
        sort(result); return result;
    }
    static void sort(List<Group> groups) {
        groups.sort(Comparator.comparing(g -> g.name, String.CASE_INSENSITIVE_ORDER));
        for (Group group : groups) {
            group.people.sort(Comparator.comparing((Person p) -> p.name, String.CASE_INSENSITIVE_ORDER).thenComparing(p -> p.id));
            for (Person person : group.people) person.segments.sort(Comparator.comparing(s -> s.from));
        }
    }
}
