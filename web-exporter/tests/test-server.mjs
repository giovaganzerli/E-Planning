import fs from "node:fs";
import vm from "node:vm";
import assert from "node:assert/strict";
import { webcrypto, createHash, generateKeyPairSync } from "node:crypto";
const src = new URL("../src/", import.meta.url);
const generated = new URL("generated/", import.meta.url);
fs.mkdirSync(generated, { recursive: true });
const keyPair = generateKeyPairSync("rsa", { modulusLength: 2048 });
const privatePem = keyPair.privateKey.export({ type: "pkcs8", format: "pem" });
const properties = new Map([["EPLANNING_PRIVATE_KEY", privatePem]]), cache = new Map(), calls = [];
let template;
const context = {
  PropertiesService: { getScriptProperties: () => ({
    getProperty: key => properties.get(key) || null, setProperty: (key,value) => properties.set(key,value),
    getProperties: () => Object.fromEntries(properties), deleteProperty: key => properties.delete(key)
  }) },
  CacheService: { getScriptCache: () => ({ get: key => cache.get(key) || null, put: (key,value) => cache.set(key,value), remove: key => cache.delete(key) }) },
  LockService: { getScriptLock: () => ({ waitLock() {}, releaseLock() {} }) },
  Utilities: {
    DigestAlgorithm: { SHA_256: "sha256" }, Charset: { UTF_8: "utf8" },
    computeDigest: (algorithm, value) => [...createHash(algorithm).update(value).digest()],
    base64EncodeWebSafe: bytes => Buffer.from(bytes).toString("base64url")
  },
  HtmlService: {
    createTemplateFromFile: name => {
      template = { name, evaluate() { return { setTitle() { return this; }, addMetaTag() { return this; } }; } };
      return template;
    }
  },
  UrlFetchApp: { fetch(url, options) {
    assert.equal(options.method, "get"); assert.equal(options.followRedirects, false);
    assert.equal(options.headers.Authorization, "Bearer synthetic-only");
    const u = new URL(url); assert.equal(u.origin, "https://eplanning-api-it.decathlon.net");
    calls.push(u);
    let raw;
    if (u.pathname === "/api/v2/actor/profile") raw = { collaborator: { activeLaborCondition: { site: { personnelDivision: "TEST" }, team: { uuid: "a" } } } };
    else if (u.pathname === "/lite/api/v2/teams") raw = [{uuid:"a", name:"Squadra A"}, {uuid:"b", name:"Squadra B"}];
    else if (u.pathname === "/lite/planning/api/v2/planning/planningGlobalByCollaboratorProfile") {
      assert.equal(u.searchParams.get("filter[personnelDivision]"), "TEST");
      raw = [{ teamName:"Squadra A", collaboratorsPlanningGlobalDto:[] }];
    } else throw Error("Unexpected API");
    return { getResponseCode: () => 200, getContentText: () => JSON.stringify(raw) };
  } }
};
vm.createContext(context);
vm.runInContext(fs.readFileSync(new URL("Forge.gs", src), "utf8"), context);
vm.runInContext(fs.readFileSync(new URL("Code.gs", src), "utf8"), context);
try { context.exportPublicKey_(privatePem); } catch(error) { console.error(error.name + ": " + error.message); process.exit(1); }
context.doGet({});
assert.equal(template.name,"Index");
const config = JSON.parse(template.configJson);
assert.equal(config.configured,true);
assert.ok(config.bookmarklet.startsWith("javascript:"));
new vm.Script(decodeURIComponent(config.bookmarklet.slice(11)));
const pub = await webcrypto.subtle.importKey("spki", Buffer.from(context.exportPublicKey_(privatePem),"base64"), { name:"RSA-OAEP",hash:"SHA-256" }, false, ["encrypt"]);
const endpoint = "https://script.google.com/a/macros/decathlon.com/s/AKfycbyOa8Aflc93UBlwe7uutEdJmliis_ObpSGQzXe5OayHYEvUGnGPTfbq7RTnOHDC-LZLcA/exec";
const label = Buffer.from("EPLANNING-EXPORT-V3");
async function envelope(overrides = {}, outer = {}) {
  const now=Date.now(), aes=await webcrypto.subtle.generateKey({name:"AES-GCM",length:256},true,["encrypt"]);
  const payload = {v:3,token:"synthetic-only",nonce:Buffer.from(webcrypto.getRandomValues(new Uint8Array(32))).toString("base64url"),iat:now,exp:now+120000,aud:endpoint,...overrides};
  const iv=webcrypto.getRandomValues(new Uint8Array(12));
  const c=await webcrypto.subtle.encrypt({name:"AES-GCM",iv,additionalData:label,tagLength:128},aes,Buffer.from(JSON.stringify(payload)));
  const k=await webcrypto.subtle.encrypt({name:"RSA-OAEP",label},pub,await webcrypto.subtle.exportKey("raw",aes));
  return { payload, encoded:Buffer.from(JSON.stringify({v:3,k:Buffer.from(k).toString("base64url"),i:Buffer.from(iv).toString("base64url"),c:Buffer.from(c).toString("base64url"),...outer})).toString("base64url") };
}
const good = await envelope();
assert.equal(context.exportDecrypt_(good.encoded,true).token,"synthetic-only");
assert.throws(()=>context.exportDecrypt_("not-json",true));
const expired=await envelope({iat:Date.now()-180000,exp:Date.now()-60000});
assert.throws(()=>context.exportDecrypt_(expired.encoded,true));
const future=await envelope({iat:Date.now()+60000,exp:Date.now()+180000});
assert.throws(()=>context.exportDecrypt_(future.encoded,true));
const audience=await envelope({aud:"https://example.com"});
assert.throws(()=>context.exportDecrypt_(audience.encoded,true));
const malformed=await envelope({token:"bad\r\nheader"});
assert.throws(()=>context.exportDecrypt_(malformed.encoded,true));
const changed=JSON.parse(Buffer.from(good.encoded,"base64url"));
const ciphertext=Buffer.from(changed.c,"base64url");ciphertext[0]^=1;changed.c=ciphertext.toString("base64url");
assert.throws(()=>context.exportDecrypt_(Buffer.from(JSON.stringify(changed)).toString("base64url"),true));
const session=context.exportOpenSession_(good.encoded);
assert.equal(session.handle,good.payload.nonce);
assert.throws(()=>context.exportOpenSession_(good.encoded)); // Persistent replay marker
const bootstrap=context.exportBootstrap(session.handle);
assert.equal(bootstrap.ok,true);assert.equal(bootstrap.value.division,"TEST");
const planning=context.exportPlanning(session.handle,"2026-12-04");
assert.equal(planning.ok,true);assert.equal(planning.value[0].teamName,"Squadra A");
assert.equal(context.exportPlanning(session.handle,"2026-02-31").ok,false);
assert.throws(()=>context.exportApi_("synthetic-only","/not-permitted",{}));
assert.ok(!JSON.stringify([...cache]).includes("synthetic-only"));
const originalFetch=context.UrlFetchApp.fetch;
for(const status of [301,401,403,500]){
  context.UrlFetchApp.fetch=()=>({getResponseCode:()=>status,getContentText:()=>"do-not-expose-this"});
  const failure=context.exportBootstrap(session.handle);
  assert.equal(failure.ok,false);assert.ok(!failure.error.includes("do-not-expose-this"));
}
context.UrlFetchApp.fetch=()=>({getResponseCode:()=>200,getContentText:()=>JSON.stringify({success:false,exceptions:[{translationCode:"GLOBAL_PLANNING_DATE_NOT_VALID"}]})});
const unavailable=context.exportPlanning(session.handle,"2026-12-04");
assert.equal(unavailable.ok,false);assert.ok(unavailable.error.includes("non disponibile"));
context.UrlFetchApp.fetch=()=>{throw Error("synthetic-only raw network detail")};
const network=context.exportBootstrap(session.handle);
assert.equal(network.ok,false);assert.ok(!network.error.includes("synthetic-only"));
context.UrlFetchApp.fetch=originalFetch;
context.closeExportSession(session.handle);
assert.throws(()=>context.exportSession_(session.handle));
assert.throws(()=>context.exportOpenSession_(good.encoded)); // Closing doesn't restore URL
context.doGet({parameter:{mode:"export",token:"invalid"}});
assert.equal(template.name,"Error"); assert.ok(!JSON.stringify(template).includes("synthetic-only"));
const validPage=await envelope();
context.doGet({parameter:{mode:"export",token:validPage.encoded}});
assert.equal(template.name,"Export");assert.equal(JSON.parse(template.sessionJson).handle,validPage.payload.nonce);
context.doGet({parameter:{mode:"export",token:validPage.encoded}});
assert.equal(template.name,"Error");
properties.delete("EPLANNING_PRIVATE_KEY");context.doGet({});
assert.equal(JSON.parse(template.configJson).configured,false);
// Synthetic browser fixtures contain only a throwaway test key, never production keys/tokens.
fs.writeFileSync(new URL("fixture.json",generated),JSON.stringify({publicKey:context.exportPublicKey_(privatePem),bookmarklet:config.bookmarklet}));
console.log(JSON.stringify({tests:"OK: WebCrypto→Forge, RSA-OAEP/AES-GCM, tamper, expiry, audience, replay, sessions, fixed GET API paths, bootstrap, planning, errors",apiReads:calls.length,bookmarkletBytes:config.bookmarklet.length}));
properties.set("EPLANNING_PRIVATE_KEY",privatePem);
export { context, config };
