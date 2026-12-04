import fs from "node:fs";
import assert from "node:assert/strict";
import { context, config } from "./test-server.mjs";
const src = new URL("../src/", import.meta.url);
const generated = new URL("generated/", import.meta.url);
const pdf = fs.readFileSync(new URL("Pdf.html",src),"utf8");
let exportHtml = fs.readFileSync(new URL("Export.html",src),"utf8").replace('<?!= exportInclude_("Pdf") ?>',pdf)
  .replace("<?!= sessionJson ?>",JSON.stringify({handle:"synthetic-capability",lifetimeSeconds:900}));
const shim = `<script>
window.testDownloads=[];window.testCalls=[];window.testFail=false;window.testMissing=false;
window.testPreviews=[];window.testBlockPopup=false;
window.open=()=>{if(window.testBlockPopup)return null;const p={closed:false,document:{title:'',body:{}},location:{replace(url){p.url=url}},close(){p.closed=true}};window.testPreviews.push(p);return p};
HTMLAnchorElement.prototype.click=function(){window.testDownloads.push(this.download)};
window.google={script:{history:{replace(){window.testCleaned=true}},get run(){
 let success,failure;const runner={withSuccessHandler(fn){success=fn;return runner},withFailureHandler(fn){failure=fn;return runner}};
 for(const name of ['exportBootstrap','exportPlanning','closeExportSession'])runner[name]=(...args)=>{
  window.testCalls.push({name,args});
  setTimeout(()=>{
   if(window.testFail){success({ok:false,error:'Planning non disponibile per questa data.'});return}
   if(name==='closeExportSession'){success(true);return}
   if(name==='exportBootstrap'){success({ok:true,value:{division:'TEST',ownTeam:'a',teams:[{uuid:'a',name:'Squadra A'},{uuid:'b',name:'Squadra B'}]}});return}
   const date=args[1];
   success({ok:true,value:['A','B'].filter(x=>!window.testMissing||x==='A').map((name,i)=>({teamName:'Squadra '+name,collaboratorsPlanningGlobalDto:[{collaboratorUuid:'synthetic-'+i,collaboratorName:'Persona',collaboratorFirsLastName:name,periods:[{collaboratorUuid:'synthetic-'+i,fromHour:date+'T09:00:00',toHour:date+'T13:00:00',translation:'Vendita',hourTypologyColor:'#243B74'}]}]}))});
  },0);
 };
 return runner;
}}};
</script>`;
exportHtml=exportHtml.replace("<body>","<body>"+shim);
const uiPath = new URL("test-ui.html",generated);
fs.writeFileSync(uiPath,exportHtml);
const keyHtml=fs.readFileSync(new URL("KeySetup.html",src),"utf8");
fs.writeFileSync(new URL("test-key.html",generated),"<html><body>"+keyHtml+"</body></html>");
const indexSource=fs.readFileSync(new URL("Index.html",src),"utf8");
const index=indexSource.replace("<?!= configJson ?>",JSON.stringify(config));
fs.writeFileSync(new URL("test-index.html",generated),index);
fs.writeFileSync(new URL("test-index-unconfigured.html",generated),indexSource.replace("<?!= configJson ?>",JSON.stringify({configured:false,bookmarklet:""})));

const tab=await(await fetch("http://127.0.0.1:9337/json/new?about:blank",{method:"PUT"})).json();
const ws=new WebSocket(tab.webSocketDebuggerUrl);
await new Promise(resolve=>ws.addEventListener("open",resolve,{once:true}));
let id=0;const pending=new Map();let loaded;
ws.onmessage=event=>{const r=JSON.parse(event.data);if(r.id){const p=pending.get(r.id);if(p){pending.delete(r.id);r.error?p.reject(Error(r.error.message)):p.resolve(r.result)}}else if(r.method==="Page.loadEventFired"&&loaded){loaded();loaded=null}};
function call(method,params={}){return new Promise((resolve,reject)=>{const request=++id;pending.set(request,{resolve,reject});ws.send(JSON.stringify({id:request,method,params}))})}
await call("Page.enable");
await call("Emulation.setDeviceMetricsOverride",{width:1024,height:720,deviceScaleFactor:1,mobile:false});
async function navigate(url){const loading=new Promise(resolve=>{loaded=resolve});await call("Page.navigate",{url});await loading}
async function evaluate(expression){const r=await call("Runtime.evaluate",{expression,returnByValue:true,awaitPromise:true,userGesture:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description||r.exceptionDetails.text);return r.result.value}
try {
  await navigate(uiPath.href);
  const result=await evaluate(`(async()=>{
    const button=document.getElementById('export'),status=document.getElementById('status'),landscape=document.getElementById('landscape'),portrait=document.getElementById('portrait');
    function check(v,m){if(!v)throw Error(m)}
    function waitFor(test){if(test())return Promise.resolve();return new Promise((resolve,reject)=>{const o=new MutationObserver(()=>{if(test()){o.disconnect();resolve()}});o.observe(document.body,{subtree:true,attributes:true,childList:true,characterData:true});setTimeout(()=>{o.disconnect();reject(Error('UI test timeout'))},10000)})}
    await waitFor(()=>!button.disabled);
    const boxes=[...document.querySelectorAll('#teams input[type=checkbox]')];
    check(boxes.length===3&&boxes[0].checked&&!boxes[1].checked&&!boxes[2].checked,'initial whole store');
    check(landscape.checked&&!portrait.checked&&!landscape.disabled,'landscape default');
    check(document.title==='E-Planning PDF Exporter'&&document.querySelector('h1').textContent===document.title,'export page title');
    check(!document.querySelector('select')&&landscape.type==='checkbox'&&portrait.type==='checkbox','orientation checkboxes');
    landscape.click();check(landscape.checked&&!portrait.checked,'cannot deselect the only orientation');
    check(landscape.getBoundingClientRect().top===portrait.getBoundingClientRect().top,'side-by-side orientations');
    check(document.documentElement.scrollHeight<=innerHeight,'compact desktop without page scroll');
    check(window.testCleaned,'URL cleanup attempted');
    boxes[1].click();boxes[2].click();button.click();await waitFor(()=>status.textContent.startsWith('PDF pronto'));
    check(status.textContent.includes('2 pagine'),'dedicated pages');
    check(window.testPreviews[0].url.startsWith('blob:')&&window.testDownloads.length===0,'PDF opened without automatic download');
    check(!document.getElementById('open')&&!document.getElementById('download'),'no post-export open/download buttons');
    check((await(await fetch(window.testPreviews.at(-1).url)).text()).includes('/MediaBox [0 0 842 595]'),'landscape PDF');
    boxes[0].click();check(boxes[0].checked&&!boxes[1].checked&&!boxes[2].checked,'exclusive store');
    button.click();await waitFor(()=>status.textContent.startsWith('PDF pronto'));
    check(status.textContent.includes('1 pagina'),'compact store');
    const readsBefore=window.testCalls.filter(c=>c.name==='exportPlanning').length;
    window.testBlockPopup=true;button.click();await waitFor(()=>status.classList.contains('error'));
    check(status.textContent.includes('Popup bloccato')&&status.textContent.includes('ESPORTA PDF'),'blocked popup retry instruction');
    check(window.testCalls.filter(c=>c.name==='exportPlanning').length===readsBefore,'no API reads for blocked popup');
    window.testBlockPopup=false;
    portrait.click();check(portrait.checked&&!landscape.checked,'exclusive portrait selection');
    portrait.click();check(portrait.checked&&!landscape.checked,'portrait stays selected when clicked again');
    button.click();check(portrait.disabled&&landscape.disabled,'orientation locked during export');await waitFor(()=>status.textContent.startsWith('PDF pronto'));
    check((await(await fetch(window.testPreviews.at(-1).url)).text()).includes('/MediaBox [0 0 595 842]'),'portrait choice reaches PDF renderer');
    const before=window.testDownloads.length;
    window.testFail=true;button.click();await waitFor(()=>status.classList.contains('error'));
    check(status.textContent.includes('non disponibile'),'controlled API error');
    check(window.testPreviews.at(-1).closed,'preview closed after failure');
    check(window.testDownloads.length===before&&!document.getElementById('download'),'no downloads or stale buttons after error');
    window.testFail=false;window.testMissing=true;boxes[1].click();boxes[2].click();button.click();
    await waitFor(()=>status.classList.contains('error'));
    check(status.textContent.includes('Nessun PDF parziale'),'missing team rejected');
    document.getElementById('close').click();
    check(button.disabled&&portrait.disabled&&landscape.disabled&&document.getElementById('teams').children.length===0,'end cleans UI');
    const tools=createPlanningTools();
    check(tools.defaultDate(new Date('2026-12-03T10:59:00Z'))==='2026-12-03','before noon Rome');
    check(tools.defaultDate(new Date('2026-12-03T11:00:00Z'))==='2026-12-04','after noon Rome');
    check(tools.defaultDate(new Date('2026-07-01T10:30:00Z'))==='2026-07-02','summer Rome');
    const person={id:'synthetic',name:'Collaboratore sintetico',segments:[{from:480,to:720,label:'Vendita',color:'#243b74'}]};
    const many=Array.from({length:8},(_,i)=>({name:'Squadra '+i,people:Array.from({length:10},()=>({...person}))}));
    check(tools.compactLayout(many,10).length>2,'80 people full-width pages');
    check(tools.compactLayout([{name:'Piccola',people:many.flatMap(g=>g.people).slice(0,20)}],10).length===1,'20 people one page');
    const large=tools.compactLayout([{name:'Grande',people:Array(1000).fill(person)}],10);
    check(large.flatMap(p=>p.rows).filter(r=>r.person).length===1000,'large store paginated without omissions');
    return {ui:'OK: teams, store, landscape default, portrait selection, preview only, blocked popup, errors, end session',pdf:'OK: both orientations, date, full-width pages, large store',downloads:window.testDownloads.length};
  })()`);
  assert.equal(result.downloads,0);console.log(JSON.stringify(result));
  // A long roster scrolls inside its compact panel, not the entire page.
  await call("Emulation.setDeviceMetricsOverride",{width:375,height:667,deviceScaleFactor:1,mobile:true});
  await navigate(uiPath.href);
  const compactLayout=await evaluate(`(async()=>{
    const button=document.getElementById('export');
    if(button.disabled) await new Promise(resolve=>{const o=new MutationObserver(()=>{if(!button.disabled){o.disconnect();resolve()}});o.observe(button,{attributes:true})});
    const list=document.getElementById('teams'),template=list.lastElementChild;
    for(let i=0;i<50;i++)list.append(template.cloneNode(true));
    const checks={
      noHorizontalScroll:document.documentElement.scrollWidth<=innerWidth,
      noPageScroll:document.documentElement.scrollHeight<=innerHeight,
      internalRosterScroll:list.scrollHeight>list.clientHeight,
      smallRows:template.getBoundingClientRect().height<=32,
      adjacentOrientations:document.getElementById('landscape').getBoundingClientRect().top===document.getElementById('portrait').getBoundingClientRect().top
    };
    if(!Object.values(checks).every(Boolean))throw Error(JSON.stringify(checks));
    return checks;
  })()`);
  console.log(JSON.stringify({compactMobile:compactLayout}));
  await call("Emulation.clearDeviceMetricsOverride");
  // Browser encrypts a synthetic token, GAS-compatible Forge decrypts it in our VM.
  const source=context.exportBookmarklet_.toString();
  const handoff=await evaluate(`(async()=>{
    Object.defineProperty(window,'localStorage',{configurable:true,value:{getItem:()=>JSON.stringify({access_token:'synthetic-only'})}});
    Object.defineProperty(window,'sessionStorage',{configurable:true,value:{getItem:()=>null}});
    const popup={opener:null,document:{title:'',body:{}},location:{replace(url){window.testHandoffUrl=url}},close(){throw Error('Bookmarklet closed popup')}};
    window.open=()=>popup;window.alert=message=>{throw Error(message)};
    const finished=new Promise((resolve,reject)=>{
      popup.location.replace=url=>resolve(url);
      setTimeout(()=>reject(Error('Encryption timeout')),10000);
    });
    (${source})({origin:location.origin,endpoint:${JSON.stringify("https://script.google.com/a/macros/decathlon.com/s/AKfycbyOa8Aflc93UBlwe7uutEdJmliis_ObpSGQzXe5OayHYEvUGnGPTfbq7RTnOHDC-LZLcA/exec")},publicKey:${JSON.stringify(JSON.parse(fs.readFileSync(new URL("fixture.json",generated),"utf8")).publicKey)},label:'EPLANNING-EXPORT-V3'});
    return await finished;
  })()`);
  const url=new URL(handoff);assert.equal(url.searchParams.get("mode"),"export");
  assert.ok(!handoff.includes("synthetic-only"));
  const decoded=context.exportDecrypt_(url.searchParams.get("token"),true);
  assert.equal(decoded.token,"synthetic-only");
  console.log(JSON.stringify({browserEncryption:"OK: production bookmarklet → GAS-compatible decryption",urlBytes:handoff.length}));
  await navigate(new URL("test-key.html",generated).href);
  const pem=await evaluate(`(async()=>{
    const field=document.getElementById('private-key');
    const finished=new Promise((resolve,reject)=>{const o=new MutationObserver(()=>{if(!document.getElementById('key-result').hidden){o.disconnect();resolve(field.value)}});o.observe(document.body,{subtree:true,attributes:true});setTimeout(()=>reject(Error('Key generation timeout')),20000)});
    document.getElementById('generate').click();return await finished;
  })()`);
  assert.ok(context.exportPublicKey_(pem)); // throwaway key only, not saved or logged
  await navigate(new URL("test-index.html",generated).href);
  const installed=await evaluate(`({href:document.getElementById('bookmark').getAttribute('href'),visible:!document.getElementById('installation').hidden})`);
  assert.equal(installed.visible,true);assert.equal(installed.href,config.bookmarklet);
  const clipboard=await evaluate(`(async()=>{
    function check(v,m){if(!v)throw Error(m)}
    const bookmark=document.getElementById('bookmark'),status=document.getElementById('status'),manual=document.getElementById('manual'),dialog=document.getElementById('bookmark-dialog');
    const expected=bookmark.getAttribute('href');
    check(document.title==='E-Planning PDF Exporter'&&document.querySelector('h1').textContent===document.title,'homepage title');
    check(bookmark.textContent==='PLANNING to PDF','homepage button name');
    check(!document.querySelector('.eyebrow,aside,#setup,#bookmark-code,textarea'),'removed copy field, warning and setup');
    check(document.querySelectorAll('.steps .step-icon').length===3,'three step icons');
    check(manual.hidden&&status.hidden&&!dialog.open,'popup hidden initially');
    check(dialog.contains(status)&&dialog.contains(manual)&&!document.querySelector('.drag #manual'),'instructions only inside popup');
    check(dialog.querySelector('.drag-tip').textContent.includes('trascinando il pulsante nella barra dei preferiti'),'drag installation reminder');
    check(bookmark.draggable&&expected.startsWith('javascript:'),'drag preserved');
    let copied='',prevented=false;
    Object.defineProperty(navigator,'clipboard',{configurable:true,value:{writeText:async text=>{copied=text}}});
    await bookmark.onclick({preventDefault(){prevented=true}});
    check(prevented&&copied===expected,'click copies the exact bookmarklet without executing it');
    check(status.textContent==='Codice copiato nella clipboard!'&&!status.hidden&&!manual.hidden,'copy success and manual instructions');
    check(dialog.open&&dialog.matches(':modal'),'instructions displayed in modal popup');
    check(!document.body.innerText.includes(expected)&&!document.querySelector('textarea'),'script never displayed');
    document.getElementById('close-bookmark-dialog').click();
    check(!dialog.open&&document.activeElement===bookmark,'close popup restores focus');
    navigator.clipboard.writeText=async()=>{throw Error('clipboard denied')};
    document.execCommand=command=>{
      const field=document.querySelector('textarea');
      check(command==='copy'&&field.value===expected,'fallback copies complete bookmarklet');
      check(getComputedStyle(field).opacity==='0'&&field.getAttribute('aria-hidden')==='true','fallback field invisible');
      return true;
    };
    await bookmark.onclick({preventDefault(){}});
    check(!manual.hidden&&!document.querySelector('textarea')&&status.textContent==='Codice copiato nella clipboard!','fallback success and cleanup');
    document.execCommand=()=>false;
    await bookmark.onclick({preventDefault(){}});
    check(status.classList.contains('error')&&manual.hidden&&!document.querySelector('textarea'),'copy failure never claims success or exposes code');
    check(dialog.open&&dialog.querySelector('.drag-tip').getBoundingClientRect().height>0,'failed copy popup retains drag reminder');
    return 'OK: copy popup, close/reopen, invisible fallback, manual instructions, drag reminder, errors, no visible script';
  })()`);
  await call("Input.dispatchKeyEvent",{type:"keyDown",key:"Escape",code:"Escape",windowsVirtualKeyCode:27});
  await call("Input.dispatchKeyEvent",{type:"keyUp",key:"Escape",code:"Escape",windowsVirtualKeyCode:27});
  assert.equal(await evaluate(`!document.getElementById('bookmark-dialog').open`),true);
  await call("Emulation.setDeviceMetricsOverride",{width:375,height:667,deviceScaleFactor:1,mobile:true});
  const mobileDialog=await evaluate(`(async()=>{
    navigator.clipboard.writeText=async()=>{};
    await document.getElementById('bookmark').onclick({preventDefault(){}});
    const dialog=document.getElementById('bookmark-dialog'),bounds=dialog.getBoundingClientRect();
    if(!dialog.open||bounds.left<0||bounds.right>innerWidth||bounds.top<0||bounds.bottom>innerHeight)throw Error('popup outside mobile viewport');
    if(document.getElementById('manual').hidden)throw Error('missing instructions in mobile popup');
    dialog.onclick({target:dialog,clientX:-1,clientY:-1});
    if(dialog.open)throw Error('backdrop should dismiss popup');
    return 'OK: viewport fit and backdrop dismissal';
  })()`);
  await call("Emulation.clearDeviceMetricsOverride");
  await navigate(new URL("test-index-unconfigured.html",generated).href);
  assert.equal(await evaluate(`document.getElementById('installation').hidden&&!document.getElementById('configuration').hidden&&!document.getElementById('setup')`),true);
  console.log(JSON.stringify({keySetup:"OK: browser RSA3072 PKCS8 → server parsing",installer:clipboard,mobileDialog,unconfigured:"OK: service unavailable without admin controls"}));
} finally {
  await call("Target.closeTarget",{targetId:tab.id}).catch(()=>{});
  ws.close();
}
