/**
 * Export v3: encrypted GET handoff, server-side read-only API calls.
 * Never log request parameters, envelopes, sessions, tokens or API responses.
 */
const EXPORT_PRIVATE_KEY_PROPERTY_ = "EPLANNING_PRIVATE_KEY";
const EXPORT_WEBAPP_URL_ = "https://script.google.com/a/macros/decathlon.com/s/AKfycbyOa8Aflc93UBlwe7uutEdJmliis_ObpSGQzXe5OayHYEvUGnGPTfbq7RTnOHDC-LZLcA/exec";
const EXPORT_PORTAL_ = "https://eplanning-it.decathlon.net";
const EXPORT_API_ = "https://eplanning-api-it.decathlon.net";
const EXPORT_LABEL_ = "EPLANNING-EXPORT-V3";
const EXPORT_SESSION_SECONDS_ = 15 * 60;

function exportHtml_(name, values, title) {
  const template = HtmlService.createTemplateFromFile(name);
  Object.keys(values || {}).forEach(function(key) { template[key] = values[key]; });
  return template.evaluate().setTitle(title).addMetaTag("viewport", "width=device-width, initial-scale=1");
}
function exportJson_(value) { return JSON.stringify(value).replace(/</g, "\\u003c"); }
function exportInclude_(name) {
  if (name !== "Pdf" && name !== "KeySetup") throw new Error("File non consentito.");
  return HtmlService.createHtmlOutputFromFile(name).getContent();
}
function doGet(e) {
  const parameters = e && e.parameter || {};
  if (parameters.mode === "export") {
    try {
      const session = exportOpenSession_(parameters.token);
      return exportHtml_("Export", { sessionJson: exportJson_(session) }, "E-Planning PDF Exporter");
    } catch (ignored) {
      // Do not echo the exception: cryptographic/network errors may contain input.
      return exportHtml_("Error", {}, "Collegamento non valido");
    }
  }
  let publicKey = "", configurationError = false;
  const pem = PropertiesService.getScriptProperties().getProperty(EXPORT_PRIVATE_KEY_PROPERTY_);
  if (pem) {
    try { publicKey = exportPublicKey_(pem); } catch (ignored) { configurationError = true; }
  }
  const config = {
    origin: EXPORT_PORTAL_, configured: !!publicKey, configurationError: configurationError,
    name: "PLANNING to PDF", bookmarklet: ""
  };
  if (publicKey) {
    const code = "(" + exportBookmarklet_.toString() + ")(" + JSON.stringify({
      origin: EXPORT_PORTAL_, endpoint: EXPORT_WEBAPP_URL_, publicKey: publicKey, label: EXPORT_LABEL_
    }) + ");void 0;";
    config.bookmarklet = "javascript:" + encodeURIComponent(code);
  }
  return exportHtml_("Index", { configJson: exportJson_(config) }, "E-Planning PDF Exporter");
}

function exportPrivateKey_() {
  const pem = PropertiesService.getScriptProperties().getProperty(EXPORT_PRIVATE_KEY_PROPERTY_);
  if (!pem) throw new Error("Configurazione mancante.");
  const key = eplanningForge_().pki.privateKeyFromPem(pem.trim());
  if (key.n.bitLength() < 2048) throw new Error("Chiave RSA troppo corta.");
  return key;
}
function exportPublicKey_(pem) {
  const forge = eplanningForge_(), key = forge.pki.privateKeyFromPem(pem.trim());
  if (key.n.bitLength() < 2048) throw new Error("Chiave RSA troppo corta.");
  const publicKey = forge.pki.setRsaPublicKey(key.n, key.e);
  return forge.util.encode64(forge.asn1.toDer(forge.pki.publicKeyToAsn1(publicKey)).getBytes());
}
function exportBinary_(encoded, max) {
  if (typeof encoded !== "string" || !/^[A-Za-z0-9_-]+$/.test(encoded) || encoded.length > max) throw new Error("Dati non validi.");
  const forge = eplanningForge_();
  return forge.util.decode64(encoded.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - encoded.length % 4) % 4));
}
function exportDecrypt_(encoded, checkTime) {
  const forge = eplanningForge_();
  const envelope = JSON.parse(forge.util.decodeUtf8(exportBinary_(encoded, 16000)));
  if (!envelope || envelope.v !== 3) throw new Error("Versione non valida.");
  const key = exportPrivateKey_().decrypt(exportBinary_(envelope.k, 1500), "RSA-OAEP", {
    md: forge.md.sha256.create(), mgf1: { md: forge.md.sha256.create() }, label: EXPORT_LABEL_
  });
  const iv = exportBinary_(envelope.i, 32), encrypted = exportBinary_(envelope.c, 12000);
  if (key.length !== 32 || iv.length !== 12 || encrypted.length < 17) throw new Error("Cifratura non valida.");
  const decipher = forge.cipher.createDecipher("AES-GCM", key);
  decipher.start({ iv: iv, additionalData: EXPORT_LABEL_, tagLength: 128,
    tag: forge.util.createBuffer(encrypted.slice(-16)) });
  decipher.update(forge.util.createBuffer(encrypted.slice(0, -16)));
  if (!decipher.finish()) throw new Error("Integrità non valida.");
  const payload = JSON.parse(forge.util.decodeUtf8(decipher.output.getBytes()));
  if (!payload || payload.v !== 3 || payload.aud !== EXPORT_WEBAPP_URL_ ||
      typeof payload.token !== "string" || !payload.token || payload.token.length > 6000 ||
      /[\x00-\x20\x7f]/.test(payload.token) || !/^[A-Za-z0-9_-]{43}$/.test(payload.nonce) ||
      !Number.isSafeInteger(payload.iat) || !Number.isSafeInteger(payload.exp) ||
      payload.exp <= payload.iat || payload.exp - payload.iat > 120000) throw new Error("Contenuto non valido.");
  const now = Date.now();
  if (checkTime && (payload.iat > now + 30000 || payload.exp <= now)) throw new Error("Collegamento scaduto.");
  return payload;
}
function exportHash_(value) {
  return Utilities.base64EncodeWebSafe(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, value, Utilities.Charset.UTF_8)).replace(/=+$/, "");
}
function exportOpenSession_(envelope) {
  const payload = exportDecrypt_(envelope, true);
  const hash = exportHash_(payload.nonce), usedKey = "E_USED_" + hash;
  const properties = PropertiesService.getScriptProperties(), lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try {
    if (properties.getProperty(usedKey)) throw new Error("Collegamento già utilizzato.");
    const all = properties.getProperties(), now = Date.now();
    if (payload.exp <= now) throw new Error("Collegamento scaduto.");
    const active = Object.keys(all).filter(function(key) {
      if (key.indexOf("E_USED_") !== 0) return false;
      if (Number(all[key]) < now) { properties.deleteProperty(key); return false; }
      return true;
    });
    if (active.length >= 1000) throw new Error("Troppe richieste.");
    // Persistent one-use marker. Cache eviction cannot make a URL reusable.
    properties.setProperty(usedKey, String(payload.exp + 30000));
    CacheService.getScriptCache().put("E_SESSION_" + hash, JSON.stringify({
      envelope: envelope, expires: now + EXPORT_SESSION_SECONDS_ * 1000
    }), EXPORT_SESSION_SECONDS_);
  } finally { lock.releaseLock(); }
  // Random 256-bit capability generated with WebCrypto, not a token or ciphertext.
  return { handle: payload.nonce, lifetimeSeconds: EXPORT_SESSION_SECONDS_ };
}
function exportSession_(handle) {
  if (typeof handle !== "string" || !/^[A-Za-z0-9_-]{43}$/.test(handle)) throw new Error("Sessione non valida.");
  const hash = exportHash_(handle), raw = CacheService.getScriptCache().get("E_SESSION_" + hash);
  if (!raw) throw exportSafeError_("Sessione scaduta o rimossa: riapri il preferito da E-Planning.");
  const stored = JSON.parse(raw);
  if (stored.expires <= Date.now()) {
    CacheService.getScriptCache().remove("E_SESSION_" + hash);
    throw exportSafeError_("Sessione scaduta: riapri il preferito da E-Planning.");
  }
  const payload = exportDecrypt_(stored.envelope, false);
  if (payload.nonce !== handle) throw new Error("Sessione non valida.");
  return payload.token;
}
function closeExportSession(handle) {
  if (typeof handle === "string" && /^[A-Za-z0-9_-]{43}$/.test(handle))
    CacheService.getScriptCache().remove("E_SESSION_" + exportHash_(handle));
  return true;
}
function exportApi_(token, path, parameters) {
  const paths = ["/api/v2/actor/profile", "/lite/api/v2/teams", "/lite/planning/api/v2/planning/planningGlobalByCollaboratorProfile"];
  if (paths.indexOf(path) < 0) throw new Error("Operazione non consentita.");
  const query = Object.keys(parameters || {}).map(function(key) { return encodeURIComponent(key) + "=" + encodeURIComponent(parameters[key]); }).join("&");
  let response;
  try {
    response = UrlFetchApp.fetch(EXPORT_API_ + path + (query ? "?" + query : ""), {
      method: "get", headers: { Authorization: "Bearer " + token, Accept: "application/json" },
      followRedirects: false, muteHttpExceptions: true, validateHttpsCertificates: true
    });
  } catch (ignored) { throw exportSafeError_("Connessione alle API non riuscita dal server Google. Nessun dato parziale esportato."); }
  const status = response.getResponseCode();
  if (status === 401) throw exportSafeError_("Sessione E-Planning scaduta: accedi al portale e riapri il preferito.");
  if (status === 403) throw exportSafeError_("Le API non autorizzano questa lettura dal server Google.");
  if (status !== 200) throw exportSafeError_("Lettura del portale non completata (HTTP " + status + ").");
  let raw;
  try { raw = JSON.parse(response.getContentText()); } catch (ignored) { throw exportSafeError_("Risposta del portale non riconosciuta."); }
  const codes = Array.isArray(raw && raw.exceptions) ? raw.exceptions.map(function(item) { return item.translationCode; }) : [];
  if (codes.indexOf("GLOBAL_PLANNING_DATE_NOT_VALID") >= 0) throw exportSafeError_("Planning non disponibile per questa data. Nessun limite fisso di settimane applicato.");
  if (codes.indexOf("PROFILE_AUTHORIZATION_ERROR") >= 0) throw exportSafeError_("Il profilo non è autorizzato alla lettura richiesta.");
  if (raw && raw.success === false || codes.length) throw exportSafeError_("Il portale ha segnalato una lettura non riuscita.");
  return raw;
}
function exportProfile_(token) {
  const profile = exportApi_(token, "/api/v2/actor/profile");
  const condition = profile.collaborator && (profile.collaborator.activeLaborCondition || profile.collaborator.latestSuccessfulLaborCondition);
  const division = condition && condition.site && condition.site.personnelDivision;
  if (typeof division !== "string" || !division) throw exportSafeError_("Negozio non disponibile nel profilo.");
  return { division: division, ownTeam: condition.team && condition.team.uuid || "" };
}
function exportSafeError_(message) {
  const error = new Error(message); error.exportSafe = true; return error;
}
function exportRpc_(action) {
  try { return { ok: true, value: action() }; }
  catch (error) {
    return { ok: false, error: error && error.exportSafe ? error.message :
      "Sessione non valida o operazione non completata. Riapri il preferito da E-Planning." };
  }
}
// These public RPC functions return only controlled errors, never exception details.
function exportBootstrap(handle) {
  return exportRpc_(function() {
    const token = exportSession_(handle), profile = exportProfile_(token);
    const teams = exportApi_(token, "/lite/api/v2/teams", { personnelDivision: profile.division });
    return { division: profile.division, ownTeam: profile.ownTeam, teams: teams };
  });
}
function exportPlanning(handle, date) {
  return exportRpc_(function() {
    if (typeof date !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(date) ||
        !Number.isFinite(Date.parse(date + "T00:00:00Z")) ||
        new Date(date + "T00:00:00Z").toISOString().slice(0, 10) !== date) throw exportSafeError_("Data non valida.");
    const token = exportSession_(handle), profile = exportProfile_(token);
    return exportApi_(token, "/lite/planning/api/v2/planning/planningGlobalByCollaboratorProfile", {
      "filter[personnelDivision]": profile.division, "filter[date]": date
    });
  });
}

function exportBookmarklet_(config) {
  if (location.origin !== config.origin) { alert("Apri E-Planning, completa il login e avvia il preferito."); return; }
  let token = "";
  for (const storageName of ["localStorage", "sessionStorage"]) {
    let value = ""; try { value = window[storageName].getItem("auth.token") || ""; } catch (ignored) {}
    if (!value) continue;
    try { const parsed = JSON.parse(value); value = typeof parsed === "string" ? parsed : parsed && (parsed.token || parsed.accessToken || parsed.access_token) || ""; } catch (ignored) {}
    if (typeof value === "string" && value) { token = value; break; }
  }
  if (!token || token.length > 6000 || /[\x00-\x20\x7f]/.test(token)) { alert("Sessione non trovata o formato non supportato. Accedi al portale e riprova."); return; }
  if (!window.crypto || !crypto.subtle) { alert("Il browser non supporta la cifratura richiesta."); return; }
  const popup = window.open("about:blank", "_blank");
  if (!popup) { alert("Consenti l’apertura della nuova scheda e riprova."); return; }
  popup.opener = null;
  popup.document.title = "Apertura export…";
  popup.document.body.textContent = "Cifratura della sessione e apertura di Google Apps Script…";
  const binary = value => { const bytes = new Uint8Array(value); let text = ""; for (let i = 0; i < bytes.length; i++) text += String.fromCharCode(bytes[i]); return text; };
  const encode = value => btoa(binary(value)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
  const bytes = value => Uint8Array.from(atob(value), c => c.charCodeAt(0));
  (async () => {
    try {
      const encoder = new TextEncoder(), now = Date.now();
      const nonce = encode(crypto.getRandomValues(new Uint8Array(32)));
      const payload = encoder.encode(JSON.stringify({ v: 3, token: token, nonce: nonce, iat: now, exp: now + 120000, aud: config.endpoint }));
      token = "";
      const aes = await crypto.subtle.generateKey({ name: "AES-GCM", length: 256 }, true, ["encrypt"]);
      const iv = crypto.getRandomValues(new Uint8Array(12));
      const encrypted = await crypto.subtle.encrypt({ name: "AES-GCM", iv: iv, additionalData: encoder.encode(config.label), tagLength: 128 }, aes, payload);
      const rsa = await crypto.subtle.importKey("spki", bytes(config.publicKey), { name: "RSA-OAEP", hash: "SHA-256" }, false, ["encrypt"]);
      const wrapped = await crypto.subtle.encrypt({ name: "RSA-OAEP", label: encoder.encode(config.label) }, rsa, await crypto.subtle.exportKey("raw", aes));
      const envelope = encode(encoder.encode(JSON.stringify({ v: 3, k: encode(wrapped), i: encode(iv), c: encode(encrypted) })));
      const url = config.endpoint + "?mode=export&token=" + encodeURIComponent(envelope);
      if (url.length > 16000) throw new Error("URL troppo lungo");
      popup.location.replace(url);
    } catch (ignored) {
      token = ""; popup.close();
      alert("Apertura export non riuscita. Riprova con Chrome aggiornato e verifica il preferito.");
    }
  })();
}
