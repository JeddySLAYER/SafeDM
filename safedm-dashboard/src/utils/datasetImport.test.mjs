import assert from "node:assert";
import { test } from "node:test";
import * as m from "./datasetImport.js";
test("import pipeline", () => {
let r = m.parseDatasetFile("a.csv", 'id;texte;classe\n1;"Bonjour; ça va ?\nsuite";ham\n2;"Gagnez ""500 000"" F maintenant";scam\n3;;spam\n');
assert.deepEqual(r.columns, ["id","texte","classe"]); assert.equal(r.rows.length, 3); assert.equal(r.rows[0].texte, "Bonjour; ça va ?\nsuite"); assert.equal(r.rows[1].texte, 'Gagnez "500 000" F maintenant');
let g = m.guessMapping(r.columns, r.rows); assert.deepEqual(g, {message:"texte", label:"classe"});
r = m.parseDatasetFile("b.tsv", "v1\tv2\nham\tSalut, on se voit demain à 18h ?\nspam\tURGENT gagnez de l'argent facile ici\n");
g = m.guessMapping(r.columns, r.rows); assert.deepEqual(g, {message:"v2", label:"v1"}); assert.equal(r.format,"TSV");
r = m.parseDatasetFile("c.jsonl", '{"sms":"Votre colis est bloqué, payez","tag":"fraud"}\n{"sms":"Réunion à 9h demain","tag":"ok"}\n');
assert.equal(r.format,"JSONL"); g = m.guessMapping(r.columns, r.rows); assert.deepEqual(g,{message:"sms",label:"tag"});
const lv = m.labelValues(r.rows, "tag"); assert.deepEqual(lv.map(x=>x.guess).sort(), ["legitimate","malicious"]);
const b = m.buildCases(r.rows, {message:"sms", label:"tag", labelMap:{fraud:"malicious", ok:"legitimate"}});
assert.equal(b.cases.length,2);
const d = m.buildCases([{t:"Salut  tout le monde",l:"a"},{t:"salut tout le monde",l:"a"},{t:"x",l:"a"},{t:"",l:"a"}], {message:"t",label:"l",labelMap:{a:"legitimate"}});
assert.deepEqual([d.report.kept,d.report.duplicates,d.report.tooShort,d.report.empty],[1,1,1,1]);
r = m.parseDatasetFile("d.txt","Premier message sans étiquette\nDeuxième\n"); assert.equal(r.format,"Texte");
assert.equal(m.chunk([1,2,3,4,5],2).length,3);
});
