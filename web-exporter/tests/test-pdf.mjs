import fs from "node:fs";
import vm from "node:vm";
import assert from "node:assert/strict";

// Canvas spy: inspect geometry/text without installing browser dependencies.
const calls = [];
const ctx = {
  font: "", fillStyle: "", scale() {}, beginPath() {}, moveTo() {}, lineTo() {}, stroke() {},
  save() {}, restore() {}, rect() {}, clip() {},
  measureText(value) { return { width: String(value).length * parseFloat(this.font.replace("bold ", "")) * .5 }; },
  fillRect(x, y, w, h) { calls.push({ kind: "rect", x, y, w, h, color: this.fillStyle }); },
  fillText(value, x, y) { calls.push({ kind: "text", value, x, y, color: this.fillStyle, width: this.measureText(value).width }); }
};
const sandbox = {
  document: { createElement: () => ({ getContext: () => ctx, toDataURL: () => "data:image/jpeg;base64,AA==" }) },
  Intl, Date, TextEncoder, Blob, Uint8Array, atob
};
vm.createContext(sandbox);
vm.runInContext(fs.readFileSync(new URL("../src/Pdf.html", import.meta.url), "utf8").replace(/<\/?script>/g, ""), sandbox);
const tools = sandbox.createPlanningTools();
const date = "2026-12-04";
const person = { id: "p", name: "Persona Test", segments: [
  { from: 540, to: 780, label: "SCARICO", color: "#a84928" },
  { from: 780, to: 900, label: "TTP", color: "#ff44db" },
  { from: 905, to: 910, label: "Attività molto lunga in una banda breve", color: "#ffffff" }
] };
for (const compact of [false, true]) {
  calls.length = 0;
  const result = tools.createPdf([{ name: "Vuota", people: [] }, { name: "Senza turni", people: [{ name: "Assente", segments: [] }] }, { name: "Squadra", people: [person] }], date, "Test", compact);
  assert.equal(result.pages, 1);
  assert.equal(calls.filter(c => c.value === person.name).length, 1);
  assert.ok(!calls.some(c => c.value === "Vuota" || c.value === "Senza turni"));
  for (let h = 7; h <= 22; h++) assert.ok(calls.some(c => c.value === String(h).padStart(2, "0")), `hour ${h}`);
  const bars = calls.filter(c => c.kind === "rect" && c.h === 16 && person.segments.some(s => s.color === c.color));
  assert.equal(bars.length, 3);
  assert.ok(bars.every(b => b.h === 16 && b.y === bars[0].y), "all bars on one line");
  assert.ok(calls.some(c => c.value === "15:05-15:10 / Attività molto lunga in una banda breve"), "short bar label is complete");
  for (const bar of bars) {
    const labels = calls.filter(c => c.kind === "text" && c.x >= bar.x && c.x < bar.x + bar.w && c.y >= bar.y && c.y <= bar.y + bar.h);
    for (const label of labels) {
      assert.ok(label.color === "#000000" || label.color === "#ffffff");
      assert.ok(label.x + label.width <= 802.01, "overflow text stays within the page");
      assert.equal(label.y, bars[0].y + 12, "text stays vertically over bars");
    }
  }
}
assert.throws(() => tools.createPdf([{ name: "Vuota", people: [] }], date, "Test", false), /Nessuna persona/);
const raw = [{ teamName: "Vuota", collaboratorsPlanningGlobalDto: [] }, {
  teamName: "Piena", collaboratorsPlanningGlobalDto: [{ collaboratorUuid: "p", periods: [{
    collaboratorUuid: "p", fromHour: date + "T09:00", toHour: date + "T13:00"
  }] }]
}];
assert.equal(tools.parsePlanning(raw, [{ store: true, title: "Negozio" }], date).length, 1);
const many = Array.from({ length: 8 }, (_, i) => ({ name: "Squadra " + i, people: Array.from({ length: 10 }, () => person) }));
const layout = tools.compactLayout(many, 10);
assert.ok(layout.length > 2);
assert.equal(layout.flatMap(page => page.rows).filter(row => row.person).length, 80);
assert.ok(layout.every(page => page.used <= 443));
calls.length = 0;
const storePdf = tools.createPdf(many, date, "Negozio", true);
assert.equal(storePdf.pages, layout.length);
assert.ok(calls.filter(c => c.kind === "rect" && c.color === "#e8f0fa").every(c => c.x === 28 && c.w === 786));
assert.ok(calls.filter(c => c.kind === "rect" && c.color === person.segments[0].color).every(c => Math.abs(c.w - 4 * 584 / 15) < .01));
const splitTeam = tools.compactLayout([{ name: "Squadra grande", people: Array(40).fill(person) }], 10);
assert.ok(splitTeam[1].rows[0].header[0].includes("continua"), "team can continue on next page");
const firstPage = splitTeam[0];
assert.ok(firstPage.used + firstPage.rows.find(row => row.person).height > 443, "fill page before splitting team");
const simple = { ...person, segments: [person.segments[0]] };
assert.equal(tools.createPdf([{ name: "A", people: [simple] }, { name: "B", people: [simple] }], date, "Squadre", false).pages, 2);
const crowded = { ...person, segments: Array.from({ length: 5 }, (_, i) => ({
  from: 600 + i * 5, to: 605 + i * 5, label: "Attività completa numero " + i, color: "#ff44db"
})) };
const crowdedRow = tools.compactLayout([{ name: "Affollata", people: [crowded] }], 10)[0].rows[1];
assert.equal(crowdedRow.height, 20, "crowded labels stay on one row");
assert.ok(crowdedRow.labelFont < 10, "reduce text size only when required");
for (const [i, item] of crowdedRow.items.entries()) {
    assert.ok(item.labelLeft >= 0 && item.labelLeft + item.labelWidth <= 584, "label stays within timeline");
    for (const other of crowdedRow.items.slice(i + 1)) assert.ok(item.labelLeft + item.labelWidth + 3.99 <= other.labelLeft, "no label collisions");
    assert.ok(item.label.includes(item.segment.label), "full activity label preserved");
}
const longLabel = { ...person, segments: [{ from: 1315, to: 1320, label: "Descrizione completa ".repeat(20).trim(), color: "#243b74" }] };
const longRow = tools.compactLayout([{ name: "Testo lungo", people: [longLabel] }], 10)[0].rows[1];
const longItem = longRow.items[0];
assert.ok(longRow.labelFont < 10 && longRow.height === 20, "very long label shrinks without adding lines");
assert.ok(longItem.label.endsWith(longLabel.segments[0].label), "activity remains complete");
const shortLate = { ...person, segments: [
  { from: 1260, to: 1290, label: "Prima attività", color: "#243b74" },
  { from: 1290, to: 1305, label: "Seconda attività", color: "#ff44db" },
  { from: 1305, to: 1320, label: "Terza attività", color: "#ffffff" }
] };
const lateRow = tools.compactLayout([{ name: "Chiusura", people: [shortLate] }], 10)[0].rows[1];
assert.equal(lateRow.labelFont, 10, "shift labels before reducing the font");
assert.ok(lateRow.items[2].labelLeft < lateRow.items[2].from, "move closing-time labels left to fit");
for (let i = 1; i < lateRow.items.length; i++) {
  assert.ok(lateRow.items[i - 1].labelLeft + lateRow.items[i - 1].labelWidth + 3.99 <= lateRow.items[i].labelLeft);
}
calls.length = 0;
tools.createPdf([{ name: "Affollata", people: [crowded, longLabel] }], date, "Test", true);
assert.ok(calls.filter(c => c.kind === "text" && c.color === "#000000").every(c => c.x >= 218 && c.x + c.width <= 802.01 && !c.value.includes("…")), "all labels fit the page without ellipses");
const large = tools.compactLayout([{ name: "Grande", people: Array(1000).fill(person) }], 10);
assert.equal(large.flatMap(page => page.rows).filter(row => row.person).length, 1000);
for (const orientation of ["landscape", "portrait"]) {
  const portrait = orientation === "portrait";
  const W = portrait ? 595 : 842, H = portrait ? 842 : 595, timeline = portrait ? 180 : 218;
  const width = W - 40 - timeline, font = portrait ? 9 : 10;
  const groups = [{ name: "Squadra grande", people: Array(80).fill(person) }];
  const pageRows = tools.compactLayout(groups, font, orientation);
  assert.equal(pageRows.flatMap(page => page.rows).filter(row => row.person).length, 80);
  assert.ok(pageRows.every(page => page.used <= H - 47 - 105));
  for (const row of pageRows.flatMap(page => page.rows).filter(row => row.person)) {
    for (const [i, item] of row.items.entries()) {
      assert.ok(item.labelLeft >= 1.99 && item.labelLeft + item.labelWidth <= width - 1.99);
      if (i) assert.ok(row.items[i - 1].labelLeft + row.items[i - 1].labelWidth + 3.99 <= item.labelLeft);
    }
  }
  for (const compact of [false, true]) {
    calls.length = 0;
    const pdf = tools.createPdf(groups, date, "Test", compact, orientation);
    const bytes = await pdf.blob.text();
    assert.ok(bytes.includes(`/MediaBox [0 0 ${W} ${H}]`), "correct PDF paper dimensions");
    assert.ok(bytes.includes(`${W} 0 0 ${H} 0 0 cm`), "image fills the chosen page without stretching");
    assert.equal(pdf.pages, compact ? pageRows.length : Math.ceil(80 / Math.floor((H - 47 - 140) / 20)));
    assert.ok(calls.filter(c => c.kind === "rect" && c.color === "#e8f0fa").every(c => c.w === W - 56));
    const labels = calls.filter(c => c.kind === "text" && (c.color === "#000000" || c.color === "#ffffff"));
    assert.ok(labels.every(c => c.x >= timeline && c.x + c.width <= W - 40 + .01 && c.y < H - 47));
    assert.ok(calls.some(c => c.value === "07") && calls.some(c => c.value === "22"), "all hours retained");
  }
}
assert.ok(tools.compactLayout(many, 9, "portrait").length < layout.length, "portrait uses the extra page height");
assert.throws(() => tools.createPdf(many, date, "Test", true, "invalid"), /Orientamento/);
console.log("PDF: OK — A4 landscape/portrait geometry and pagination, hourly axis, full-width bands, contrast, complete single-line labels, horizontal collision avoidance, font fitting, empty teams, dedicated teams, large stores");
