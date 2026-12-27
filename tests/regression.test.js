const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");

const html = fs.readFileSync("index.html", "utf8");
const scripts = [...html.matchAll(/<script\b[^>]*>([\s\S]*?)<\/script>/gi)];
test("inline JavaScript parses", () => {
  assert.ok(scripts.length > 0, "index.html içinde script bulunamadı");
  for (const [i, match] of scripts.entries()) new vm.Script(match[1], { filename: "index.html script " + i });
});

function helper(prefix, name) {
  const line = html.split("\n").find(x => x.startsWith(prefix));
  assert.ok(line, name + " yardımcısı bulunamadı");
  return vm.runInNewContext(line + ";" + name);
}

test("bulut aylık kayıtları bozuk JSON veya dizi olmayan veriyle reddedilir", () => {
  const coz = helper("const bulutKayitlariniCoz=", "bulutKayitlariniCoz");
  assert.deepEqual(JSON.parse(JSON.stringify(coz({
    "kayit-2026-12": JSON.stringify([{ ders: "Matematik", sure: 60, zaman: 1 }])
  }))), [{ ders: "Matematik", sure: 60, zaman: 1 }]);
  assert.throws(() => coz({ "kayit-2026-12": "bozuk" }));
  assert.throws(() => coz({ "kayit-2026-12": "{}" }));
});

test("bulut ve cihaz kayıtları birleştirilir, çakışmada cihaz kaydı korunur", () => {
  const birlestir = helper("const kayitlariBirlestir=", "kayitlariBirlestir");
  const sonuc = JSON.parse(JSON.stringify(birlestir(
    [{ ders: "Matematik", sure: 60, zaman: 1 }, { ders: "Türkçe", sure: 30, zaman: 2 }],
    [{ ders: "Matematik", sure: 90, zaman: 1 }, { ders: "Fen", sure: 45, zaman: 3 }]
  )));
  assert.equal(sonuc.length, 3);
  assert.equal(sonuc.find(x => x.zaman === 1).sure, 90);
  assert.ok(sonuc.some(x => x.ders === "Türkçe"));
  assert.ok(sonuc.some(x => x.ders === "Fen"));
});

test("yerel dk_ kayıtlarını topluca silen işlem yok ve 250ms döngüsü azaltılmış", () => {
  assert.doesNotMatch(html, /localStorage\.clear\s*\(/);
  const geldi = html.slice(html.indexOf("function geldi(r){"), html.indexOf("async function baglan(){"));
  assert.doesNotMatch(geldi, /Object\.keys\(bellek\)\.forEach\(k=>delete bellek\[k\]\)/);
  assert.match(geldi, /kayitlariBirlestir/);
  assert.match(html, /setInterval\(\(\)=>\{if\(yuklendi\)\{kontrol\(\);alarmEsitle\(\);tazele\(\)/);
  assert.match(html, /\},1000\);/);
});

test("kronometre çalışan ve duraklatılmış süreyi doğru hesaplar", () => {
  const line = html.split("\n").find(x => x.startsWith("const gecen="));
  assert.ok(line, "gecen hesaplayıcısı bulunamadı");
  const gecen = vm.runInNewContext(line + ";gecen", { Date: { now: () => 5000 } });
  assert.equal(gecen({ birikmis: 2000, bas: 3000 }), 4);
  assert.equal(gecen({ birikmis: 2500, bas: 0 }), 2.5);
});

test("Özel sayaç tasarımı kaldırılmıştır; Kadran, Olay Ufku ve kayıtlar korunur", () => {
  assert.match(html, /const SURUM="\d+\.\d+"/);
  assert.doesNotMatch(html, /sayacZenit|zenitYazi|zenit-ui|zGoalFill|zenitIlkKurulum|Zenit/);
  assert.ok(html.includes("function sayacKadran()"));
  assert.ok(html.includes("function sayacUfuk()"));
  assert.ok(html.includes("ayar().tasarim==='zenit'){const y=ayar();y.tasarim='kadran'"));
  assert.doesNotMatch(html, /localStorage\.clear\s*\(/);
});

test("Olay Ufku bakış düğmeleri yoktur; sahneye dokunarak açı değişir", () => {
  assert.ok(html.includes("function ufukAciSec(indeks)"));
  assert.doesNotMatch(html, /uBakislar|uBakisBtn|aria-pressed/);
  assert.ok(html.includes("ufukAciSec((uf.aci+1)%UFUK_ACI.length)"));
  assert.ok(html.includes("localStorage.setItem('ufukAci'"));
  assert.ok(html.includes("prefers-reduced-motion: reduce"));
  assert.ok(html.includes("k.reduce?90:31"));
  assert.ok(html.includes("innerWidth<600?1.75:2"));
});

test("Olay Ufku sinematik modu gözlemevi HUD'u, canlı telemetri ve kamera seçimi içerir", () => {
  assert.match(html, /const SURUM="10\.63"/);
  assert.ok(html.includes("function ufukSinemaHudOlustur()"));
  assert.ok(html.includes("function ufukHudGuncelle(g,h,ev,p)"));
  assert.ok(html.includes("uHudProgressFill"));
  assert.ok(html.includes("uHudCameraNo"));
  assert.ok(html.includes("{ad:'Mercek',E:.82,RL:.3,k:.68}"));
  assert.ok(html.includes("ufukAciSec((uf.aci+1)%UFUK_ACI.length)"));
  assert.ok(html.includes("al('ufukSinema',true)!==false"));
  assert.ok(html.includes("localStorage.setItem('ufukAci'"));
  assert.match(html, /prefers-reduced-motion:reduce/);
  assert.doesNotMatch(html, /localStorage\.clear\s*\(/);
});

test("Sinematik HUD, Odak ekranına taşınır ve mevcut çalışma kayıtlarına dokunmaz", () => {
  assert.ok(html.includes("const hud=$('uCinemaHud');if(hud)kutu.append(hud)"));
  assert.ok(html.includes("function ufukHudGuncelle"));
  assert.ok(html.includes("kayitlariBirlestir"));
  assert.match(html, /const SURUM="10\.63"/);
});

