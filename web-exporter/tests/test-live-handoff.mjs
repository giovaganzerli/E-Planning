// Real portal CSP/navigation, isolated JS world, synthetic token and throwaway key only.
// No real storage, credentials, API calls or deployment modifications.
import assert from "node:assert/strict";
import fs from "node:fs";
import { context } from "./test-server.mjs";
const fixture=JSON.parse(fs.readFileSync(new URL("generated/fixture.json",import.meta.url),"utf8"));
const endpoint="https://script.google.com/a/macros/decathlon.com/s/AKfycbyOa8Aflc93UBlwe7uutEdJmliis_ObpSGQzXe5OayHYEvUGnGPTfbq7RTnOHDC-LZLcA/exec";
const tabs=await(await fetch("http://127.0.0.1:9337/json/list")).json();
const portal=tabs.find(t=>t.type==="page"&&t.url.startsWith("https://eplanning-it.decathlon.net/"));
if(!portal)throw Error("E-Planning non aperto");
const version=await(await fetch("http://127.0.0.1:9337/json/version")).json();
const ws=new WebSocket(version.webSocketDebuggerUrl);
await new Promise(resolve=>ws.addEventListener("open",resolve,{once:true}));
let id=0,target,targetSession,finished=false;const pending=new Map();
function call(method,params={},sessionId){return new Promise((resolve,reject)=>{const request=++id;pending.set(request,{resolve,reject});ws.send(JSON.stringify({id:request,method,params,...(sessionId?{sessionId}:{})}))})}
let complete;const done=new Promise(resolve=>{complete=resolve});
function finish(error){if(!finished){finished=true;complete(error)}}
const watchdog=setTimeout(()=>finish(Error("Navigation timeout")),35000);
const synthetic="synthetic-"+ "a".repeat(2500);
async function event(r){
  if(r.method==="Target.targetCreated"&&!target&&r.params.targetInfo.type==="page"&&r.params.targetInfo.openerId===portal.id&&!tabs.some(t=>t.id===r.params.targetInfo.targetId)){
    target=r.params.targetInfo.targetId;
    targetSession=(await call("Target.attachToTarget",{targetId:target,flatten:true})).sessionId;
    await call("Page.enable",{},targetSession);
  }
  if(r.sessionId===targetSession&&r.method==="Page.loadEventFired"){
    const result=await call("Runtime.evaluate",{expression:"({url:location.href,title:document.title})",returnByValue:true},targetSession);
    const value=result.result?.value,url=new URL(value.url);
    if(url.origin!=="https://script.google.com"){finish(Error("Unexpected destination"));return}
    assert.equal(url.searchParams.get("mode"),"export");
    const decoded=context.exportDecrypt_(url.searchParams.get("token"),true);
    assert.equal(decoded.token,synthetic);assert.ok(!value.url.includes(synthetic));
    console.log(JSON.stringify({liveHandoff:"OK: real portal CSP → Google new tab, RSA/AES encrypted synthetic token",urlBytes:value.url.length,pageTitle:value.title,realCredentialsUsed:false,deploymentChanged:false}));
    finish();
  }
}
ws.onmessage=e=>{const r=JSON.parse(e.data);if(r.id){const p=pending.get(r.id);if(p){pending.delete(r.id);r.error?p.reject(Error(r.error.message)):p.resolve(r.result)}}else event(r).catch(finish)};
const sourceSession=(await call("Target.attachToTarget",{targetId:portal.id,flatten:true})).sessionId;
await call("Target.setDiscoverTargets",{discover:true});
const frame=(await call("Page.getFrameTree",{},sourceSession)).frameTree.frame.id;
const world=(await call("Page.createIsolatedWorld",{frameId:frame,worldName:"eplanning-synthetic-export-v3"},sourceSession)).executionContextId;
const expression=`(()=>{
 Object.defineProperty(window,'localStorage',{configurable:true,value:{getItem:()=>JSON.stringify(${JSON.stringify(synthetic)})}});
 Object.defineProperty(window,'sessionStorage',{configurable:true,value:{getItem:()=>null}});
 (${context.exportBookmarklet_.toString()})({origin:'https://eplanning-it.decathlon.net',endpoint:${JSON.stringify(endpoint)},publicKey:${JSON.stringify(fixture.publicKey)},label:'EPLANNING-EXPORT-V3'});
})()`;
const started=await call("Runtime.evaluate",{expression,contextId:world,returnByValue:true,userGesture:true},sourceSession);
if(started.exceptionDetails)finish(Error(started.exceptionDetails.text));
const error=await done;
clearTimeout(watchdog);
if(target)await call("Target.closeTarget",{targetId:target}).catch(()=>{});
await call("Runtime.evaluate",{expression:"delete window.localStorage;delete window.sessionStorage",contextId:world},sourceSession).catch(()=>{});
ws.close();
if(error)throw error;
