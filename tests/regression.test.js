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



test("Sinematik mod yalnızca görsel efektleri içerir; HUD ve ek kamera yoktur", () => {
  assert.match(html, /const SURUM="\d+\.\d+"/);
  assert.ok(html.includes("#ufuk.uSinema::after"));
  assert.ok(html.includes("gl.uniform1f(pSon.u.si,al('ufukSinema',true)?1:0)"));
  assert.doesNotMatch(html, /uCinemaHud|ufukSinemaHudOlustur|uHudCamera|Mercek/);
  assert.match(html, /const UFUK_ACI=\[\{ad:'Ufuk'.*\{ad:'Kutup'/);
  assert.doesNotMatch(html, /localStorage\.clear\s*\(/);
});

test("çalışma günü 04:00'te biter", () => {
  const satirlar = ["const GUN_BASI=", "const kaydir=", "const gun="].map(on => {
    const x = html.split("\n").find(l => l.startsWith(on));
    assert.ok(x, on + " bulunamadı");
    return x;
  });
  const gun = vm.runInNewContext(satirlar.join("\n") + ";gun");
  assert.equal(gun(new Date(2026, 11, 29, 3, 59).getTime()), "2026-12-28");
  assert.equal(gun(new Date(2026, 11, 29, 4, 0).getTime()), "2026-12-29");
  assert.equal(gun(new Date(2027, 0, 1, 0, 30).getTime()), "2026-12-31");
});

test("Meridian üçüncü sayaç tasarımı ayarlardan seçilir ve mevcut sayaç akışına bağlanır", () => {
  assert.match(html, /const SURUM="10\\.78"/);
  assert.ok(html.includes("function sayacMeridian()"));
  assert.ok(html.includes("function meridianYazi(g,h)"));
  assert.ok(html.includes("['meridian','Meridian']"));
  assert.ok(html.includes("ayar().tasarim==='meridian'?sayacMeridian"));
  assert.ok(html.includes("else if($('zenit'))meridianYazi(g,h)"));
  assert.ok(html.includes('id="znArc"'));
  assert.ok(html.includes('id="bugunK"'));
  assert.ok(html.includes('id="kalanK"'));
  assert.doesNotMatch(html, /localStorage\\.clear\\s*\\(/);
});
