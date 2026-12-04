package it.giovaganzerli.planning;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class PlanningExportController {
    static final int SAVE_REQUEST = 9701;
    interface Host {
        String identity();
        boolean available();
        PlanningExportSource source();
        String portalName();
        String selectedTeam();
        void execute(Runnable task);
        void expired();
    }
    private final Activity activity;
    private final Host host;
    private File pendingPdf;
    private boolean destroyed, busy;
    PlanningExportController(Activity activity, Host host) { this.activity = activity; this.host = host; }
    void open() {
        if (busy || !host.available()) return;
        String identity = host.identity(), portal = host.portalName(), currentTeam = host.selectedTeam();
        PlanningExportSource source = host.source();
        busy = true;
        host.execute(() -> {
            try {
                List<PlanningExportData.Choice> choices = source.choices();
                activity.runOnUiThread(() -> { busy = false; if (valid(identity)) choose(identity, portal, currentTeam, source, choices); });
            } catch (Exception error) { failed(identity, error); }
        });
    }
    private boolean valid(String identity) { return !destroyed && host.available() && identity.equals(host.identity()); }
    private void choose(String identity, String portal, String currentTeam, PlanningExportSource source, List<PlanningExportData.Choice> choices) {
        LinearLayout body = new LinearLayout(activity); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(dp(16), 0, dp(16), 0);
        LocalDate[] date = { PlanningExportData.defaultDate(ZonedDateTime.now(WorkdayRules.ZONE)) };
        Button dateButton = new Button(activity); dateButton.setAllCaps(false);
        Runnable dateLabel = () -> dateButton.setText("Giorno · " + date[0].format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ITALIAN)));
        dateLabel.run();
        dateButton.setOnClickListener(v -> new DatePickerDialog(activity, (picker, year, month, day) -> {
            date[0] = LocalDate.of(year, month + 1, day); dateLabel.run();
        }, date[0].getYear(), date[0].getMonthValue() - 1, date[0].getDayOfMonth()).show());
        body.addView(dateButton, new LinearLayout.LayoutParams(-1, dp(52)));
        TextView info = new TextView(activity); info.setText("A4 orizzontale · tabella a tutta larghezza\nSingole squadre: pagine dedicate. Intera popolazione: squadre consecutive e cambio pagina tra le righe. Testi completi su una sola linea. Tutti i collaboratori, indipendentemente dai filtri; assenze Effiplan generiche.");
        info.setTextSize(12); info.setPadding(0, dp(8), 0, dp(8)); body.addView(info);
        ScrollView scroll = new ScrollView(activity); LinearLayout list = new LinearLayout(activity); list.setOrientation(LinearLayout.VERTICAL); scroll.addView(list);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, (int) (activity.getResources().getDisplayMetrics().heightPixels * .35f)));
        List<CheckBox> boxes = new ArrayList<>();
        for (PlanningExportData.Choice choice : choices) {
            CheckBox box = new CheckBox(activity); box.setText(choice.title + (choice.store ? " · intera popolazione" : ""));
            box.setTextSize(14); box.setMinHeight(dp(48)); boxes.add(box); list.addView(box);
        }
        boxes.get(PlanningExportData.defaultChoice(choices, currentTeam)).setChecked(true);
        AlertDialog dialog = new AppDialogs.Builder(activity).setTitle("Export PDF A4").setView(body)
            .setNegativeButton("Annulla", null).setPositiveButton("Esporta PDF", null).create();
        boolean[] updating = { false };
        for (int i = 0; i < boxes.size(); i++) {
            final int index = i;
            boxes.get(i).setOnCheckedChangeListener((button, checked) -> {
                if (updating[0]) return;
                updating[0] = true;
                if (checked) for (int n = 0; n < boxes.size(); n++)
                    if (n != index && (choices.get(index).store || choices.get(n).store)) boxes.get(n).setChecked(false);
                updating[0] = false;
                boolean any = false; for (CheckBox box : boxes) any |= box.isChecked();
                if (dialog.isShowing()) dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(any);
            });
        }
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!valid(identity)) { dialog.dismiss(); return; }
            List<PlanningExportData.Choice> selected = new ArrayList<>();
            for (int i = 0; i < boxes.size(); i++) if (boxes.get(i).isChecked()) selected.add(choices.get(i));
            if (selected.isEmpty()) return;
            dialog.dismiss(); generate(identity, portal, source, date[0], selected, choices);
        }));
        dialog.show();
    }
    private void generate(String identity, String portal, PlanningExportSource source, LocalDate date, List<PlanningExportData.Choice> selected, List<PlanningExportData.Choice> choices) {
        busy = true;
        host.execute(() -> {
            try {
                List<PlanningExportData.Group> groups = source.read(date, selected, choices);
                List<String> titles = new ArrayList<>(); for (PlanningExportData.Choice choice : selected) titles.add(choice.title);
                File file = PlanningPdf.create(activity.getCacheDir(), date, portal, android.text.TextUtils.join(", ", titles), groups, selected.size() == 1 && selected.get(0).store);
                activity.runOnUiThread(() -> {
                    busy = false;
                    if (valid(identity)) preview(file, date); else file.delete();
                });
            } catch (Exception error) { failed(identity, error); }
        });
    }
    private void preview(File file, LocalDate date) {
        // Keep share/save accessible after returning from the external viewer,
        // or when no PDF viewer is installed. No automatic document download.
        new AppDialogs.Builder(activity).setTitle("PDF pronto")
            .setMessage("Planning " + date + ". Puoi aprirlo, condividerlo o salvarne una copia.")
            .setPositiveButton("Apri PDF", (dialog, which) -> openPdf(file))
            .setNegativeButton("Condividi", (dialog, which) -> share(file, date))
            .setNeutralButton("Salva PDF", (dialog, which) -> savePdf(file, date)).show();
        openPdf(file);
    }
    private void openPdf(File file) {
        Uri uri = PlanningPdfProvider.uri(activity, file);
        Intent view = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        view.setClipData(ClipData.newRawUri("Planning PDF", uri));
        try { activity.startActivity(view); }
        catch (ActivityNotFoundException unavailable) {
            Toast.makeText(activity, "Nessun lettore PDF disponibile. Puoi condividere o salvare il documento.", Toast.LENGTH_LONG).show();
        }
    }
    private Intent saveIntent(LocalDate date) {
        return new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/pdf").putExtra(Intent.EXTRA_TITLE, "Planning-" + date + ".pdf");
    }
    private void savePdf(File file, LocalDate date) {
        pendingPdf = file;
        try { activity.startActivityForResult(saveIntent(date), SAVE_REQUEST); }
        catch (ActivityNotFoundException unavailable) { pendingPdf = null; showError("Nessuna app disponibile per salvare il PDF."); }
    }
    private void share(File file, LocalDate date) {
        pendingPdf = file;
        Uri uri = PlanningPdfProvider.uri(activity, file);
        Intent send = new Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_SUBJECT, "Planning " + date)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri("Planning PDF", uri));
        Intent save = saveIntent(date);
        Intent chooser = Intent.createChooser(send, "Condividi planning PDF");
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[] {
            new android.content.pm.LabeledIntent(save, activity.getPackageName(), "Salva PDF sul dispositivo", 0)
        });
        try { activity.startActivityForResult(chooser, SAVE_REQUEST); }
        catch (ActivityNotFoundException unavailable) { showError("Nessuna app disponibile per condividere o salvare il PDF."); }
    }
    boolean result(int request, int result, Intent data) {
        if (request != SAVE_REQUEST) return false;
        File file = pendingPdf; pendingPdf = null;
        if (result != Activity.RESULT_OK || data == null || data.getData() == null || file == null) return true;
        Uri destination = data.getData();
        host.execute(() -> {
            try (InputStream input = new FileInputStream(file); OutputStream output = activity.getContentResolver().openOutputStream(destination, "w")) {
                if (output == null) throw new IOException("Destinazione non disponibile");
                byte[] buffer = new byte[8192]; int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                activity.runOnUiThread(() -> { if (!destroyed) Toast.makeText(activity, "PDF salvato", Toast.LENGTH_SHORT).show(); });
            } catch (Exception error) { activity.runOnUiThread(() -> { if (!destroyed) showError("Impossibile salvare il PDF nella destinazione scelta."); }); }
        });
        return true;
    }
    void save(Bundle state) { if (pendingPdf != null) state.putString("export-pdf-name", pendingPdf.getName()); }
    void restore(Bundle state) {
        String name = state == null ? null : state.getString("export-pdf-name");
        if (name != null && name.matches("Planning-\\d{4}-\\d{2}-\\d{2}-[0-9a-f-]{36}\\.pdf")) pendingPdf = new File(new File(activity.getCacheDir(), "planning-exports"), name);
    }
    void destroy() { destroyed = true; }
    private void failed(String identity, Exception error) {
        activity.runOnUiThread(() -> {
            busy = false; if (!valid(identity)) return;
            if (error instanceof EffiplanApi.AuthenticationException) { host.expired(); return; }
            String message = error instanceof EffiplanResponse.ReadException || error instanceof PlanningPdf.LayoutException ? error.getMessage()
                : "Impossibile esportare il planning completo. Verifica la disponibilità della data e delle squadre sul portale, poi riprova.";
            showError(message);
        });
    }
    private void showError(String message) { new AppDialogs.Builder(activity).setTitle("Export PDF non completato").setMessage(message).setPositiveButton("OK", null).show(); }
    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
}
