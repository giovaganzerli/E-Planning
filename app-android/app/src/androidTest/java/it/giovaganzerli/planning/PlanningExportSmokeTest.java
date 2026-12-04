package it.giovaganzerli.planning;

import android.app.*;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import java.io.*;
import java.time.*;
import java.util.*;

/** Device smoke test: synthetic data only, no portal requests or attendance operations. */
public class PlanningExportSmokeTest extends Instrumentation {
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            LocalDate day = LocalDate.of(2026, 12, 3);
            checkLabels(day);
            PlanningExportData.Group group = new PlanningExportData.Group("Squadra sintetica · export A4");
            for (int i = 0; i < 30; i++) {
                PlanningExportData.Person person = new PlanningExportData.Person("test-" + i, "Collaboratore sintetico " + i);
                person.segments.add(new PlanningExportData.Segment(day.atTime(8, 0), day.atTime(12, 0), "Vendita", "#243B74"));
                if (i % 3 == 0) person.segments.add(new PlanningExportData.Segment(day.atTime(14, 0), day.atTime(18, 30), "Secondo intervallo", "#16A34A"));
                if (i == 0) person.segments.add(new PlanningExportData.Segment(day.atTime(21, 55), day.atTime(22, 0), "Attività breve con descrizione completa", "#FF44DB"));
                group.people.add(person);
            }
            PlanningExportData.Group empty = new PlanningExportData.Group("Squadra vuota");
            PlanningExportData.Group unscheduled = new PlanningExportData.Group("Squadra senza turni");
            unscheduled.people.add(new PlanningExportData.Person("no-shifts", "Persona senza turni"));
            File file = PlanningPdf.create(getTargetContext().getCacheDir(), day, "Portale test", "Squadra sintetica", List.of(empty, group, unscheduled));
            Uri uri = PlanningPdfProvider.uri(getTargetContext(), file);
            try (ParcelFileDescriptor descriptor = getTargetContext().getContentResolver().openFileDescriptor(uri, "r");
                 PdfRenderer renderer = new PdfRenderer(descriptor)) {
                if (renderer.getPageCount() != 2) throw new AssertionError("Attese due pagine per 30 persone, senza squadre vuote");
                for (int i = 0; i < renderer.getPageCount(); i++) try (PdfRenderer.Page page = renderer.openPage(i)) {
                    if (page.getWidth() != 842 || page.getHeight() != 595) throw new AssertionError("Formato A4 non corretto");
                }
                result.putInt("pages", renderer.getPageCount());
            }
            boolean writeRejected = false;
            try (ParcelFileDescriptor ignored = getTargetContext().getContentResolver().openFileDescriptor(uri, "rw")) { }
            catch (FileNotFoundException expected) { writeRejected = true; }
            if (!writeRejected) throw new AssertionError("Il provider deve essere in sola lettura");
            boolean traversalRejected = false;
            Uri traversal = uri.buildUpon().path("/exports/../../secrets.properties").build();
            try (ParcelFileDescriptor ignored = getTargetContext().getContentResolver().openFileDescriptor(traversal, "r")) { }
            catch (FileNotFoundException expected) { traversalRejected = true; }
            if (!traversalRejected) throw new AssertionError("Percorso non valido accettato");
            File preview = new File(getTargetContext().getExternalFilesDir(null), "planning-export-smoke.pdf");
            try (InputStream input = new FileInputStream(file); OutputStream output = new FileOutputStream(preview)) {
                byte[] buffer = new byte[8192]; int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            }
            file.delete();
            List<PlanningExportData.Group> store = new ArrayList<>();
            for (int g = 0; g < 8; g++) {
                PlanningExportData.Group section = new PlanningExportData.Group("Squadra sintetica " + g);
                for (int i = 0; i < 10; i++) {
                    PlanningExportData.Person person = new PlanningExportData.Person(g + "-" + i, "Collaboratore sintetico " + g + "/" + i);
                    person.segments.addAll(group.people.get(i).segments);
                    section.people.add(person);
                }
                store.add(section);
            }
            File compact = PlanningPdf.create(getTargetContext().getCacheDir(), day, "Portale test", "Popolazione sintetica · 80 collaboratori", store, true);
            checkPages(compact, 5);
            File compactPreview = new File(getTargetContext().getExternalFilesDir(null), "planning-export-compact-smoke.pdf");
            try (InputStream input = new FileInputStream(compact); OutputStream output = new FileOutputStream(compactPreview)) {
                byte[] buffer = new byte[8192]; int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            }
            compact.delete();
            PlanningExportData.Group small = new PlanningExportData.Group("Popolazione piccola");
            small.people.addAll(group.people.subList(0, 20));
            File onePage = PlanningPdf.create(getTargetContext().getCacheDir(), day, "Portale test", "Popolazione sintetica · 20 collaboratori", List.of(small), true);
            checkPages(onePage, 1); onePage.delete();
            PlanningExportData.Group excessive = new PlanningExportData.Group("Popolazione grande");
            for (int i = 0; i < 1000; i++) excessive.people.add(group.people.get(0));
            File large = PlanningPdf.create(getTargetContext().getCacheDir(), day, "Portale test", "Test popolazione grande", List.of(excessive), true);
            checkPages(large, 48); large.delete();
            for (String portal : List.of("E-Planning", "Effiplan")) {
                File dedicated = PlanningPdf.create(getTargetContext().getCacheDir(), day, portal, "Due squadre", List.of(small, small));
                checkPages(dedicated, 2); dedicated.delete();
                File population = PlanningPdf.create(getTargetContext().getCacheDir(), day, portal, "Negozio", List.of(empty, unscheduled, small), true);
                checkPages(population, 1); population.delete();
            }
            boolean emptyRejected = false;
            try { PlanningPdf.create(getTargetContext().getCacheDir(), day, "Portale test", "Vuoto", List.of(empty, unscheduled), true); }
            catch (IOException expected) { emptyRejected = true; }
            if (!emptyRejected) throw new AssertionError("Non generare PDF senza persone pianificate");
            result.putString("compact", "20 collaboratori: 1 pagina; 80: 5 pagine a tutta larghezza; 1000: 48 pagine");
            result.putString("stream", "PDF A4 multipagina e provider read-only: OK\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("stream", "Export smoke test failed: " + error.toString() + "\n");
            finish(Activity.RESULT_CANCELED, result);
        }
    }
    private void checkLabels(LocalDate day) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        PlanningExportData.Person person = new PlanningExportData.Person("test", "Nome sintetico");
        for (int i = 0; i < 3; i++) person.segments.add(new PlanningExportData.Segment(
            day.atTime(21, i * 15), day.atTime(21, (i + 1) * 15), "Attività completa " + i, "#243B74"));
        PlanningPdfLayout.Row row = PlanningPdfLayout.row(person, day, 7, 22, (value, size) -> {
            paint.setTextSize(size); return paint.measureText(value);
        });
        if (row.font != 10) throw new AssertionError("Prima spostare i testi, poi ridurli solo se necessario");
        float right = -2;
        for (PlanningPdfLayout.Label label : row.labels) {
            if (label.left < right + 3.99f || label.left < 1.99f || label.left + label.width > 582.01f)
                throw new AssertionError("Testi sovrapposti o fuori pagina");
            if (!label.text.endsWith(label.segment.label)) throw new AssertionError("Testo troncato");
            right = label.left + label.width;
        }
    }
    private void checkPages(File file, int expected) throws Exception {
        try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer renderer = new PdfRenderer(descriptor)) {
            if (renderer.getPageCount() != expected) throw new AssertionError("Pagine attese: " + expected + ", effettive: " + renderer.getPageCount());
            for (int i = 0; i < expected; i++) try (PdfRenderer.Page page = renderer.openPage(i)) {
                if (page.getWidth() != 842 || page.getHeight() != 595) throw new AssertionError("A4 compatto non valido");
            }
        }
    }
}
