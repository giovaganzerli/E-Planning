package it.giovaganzerli.planning;

import org.json.JSONArray;
import org.json.JSONObject;

/** Horoquartz uses an application envelope, including failures with HTTP 200. */
final class EffiplanResponse {
    static final class ReadException extends Exception {
        ReadException(String message) { super(message); }
    }
    static JSONObject content(JSONObject response) throws Exception {
        if (!"SUCCESS".equals(response.optString("status"))) {
            String code = "";
            JSONArray messages = response.optJSONArray("messages");
            if (messages != null && messages.length() > 0) {
                JSONObject first = messages.optJSONObject(0);
                if (first != null && first.optString("code").matches("[A-Z0-9_]{1,32}")) code = " (" + first.getString("code") + ")";
            }
            throw new ReadException("Effiplan non rende disponibile questa richiesta" + code + ". Riprova o verifica la disponibilità sul portale.");
        }
        JSONObject content = response.optJSONObject("content");
        if (content == null) throw new ReadException("La risposta Effiplan è incompleta. Riprova.");
        return content;
    }
    static int pageTotal(JSONObject page, int offset, int previousTotal) throws Exception {
        JSONArray people = page.getJSONArray("persons");
        int total = page.getInt("totalEmp");
        if (total < 0 || offset < 0 || page.getInt("offset") != offset || offset + people.length() > total
            || (previousTotal >= 0 && total != previousTotal) || (people.length() == 0 && offset < total))
            throw new ReadException("La popolazione Effiplan è incompleta o è cambiata durante il caricamento. Riprova.");
        return total;
    }
}
