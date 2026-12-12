function (target, VARIAN, PATH, MAKS) {
  const KEY = "autobeli:" + target;
  function lanjut() {
    if (window.__bayar) return;
    window.__bayar = true;
    const t = setInterval(() => {
      if (Date.now() > target + 60000) return clearInterval(t);
      const path = location.pathname;
      const tombol = (re) => [...document.querySelectorAll("button")].find((b) =>
        re.test(b.innerText.trim()) && !b.disabled && b.getAttribute("aria-disabled") !== "true" &&
        !/disabled/i.test(b.className));
      if (path.startsWith("/cart")) {
        const c = tombol(/^check\s?out/i);
        if (c) c.click();
      } else if (path.startsWith("/checkout")) {
        const m = [...document.body.innerText.matchAll(/Total Pembayaran\D*?Rp\s?([\d.]+)/gi)].pop();
        const b = tombol(/^buat pesanan/i);
        if (!m || !b) return;
        clearInterval(t);
        sessionStorage.setItem(KEY, "selesai");
        const total = Number(m[1].replace(/\./g, ""));
        if (total <= MAKS) b.click();
        else alert("Total Rp" + m[1] + " lewat batas, cek manual");
      }
    }, 100);
  }
  if (sessionStorage.getItem(KEY) === "bayar") return lanjut();
  if (location.pathname !== PATH) return;
  if (window.__ab === target || sessionStorage.getItem(KEY) === "selesai") return;
  window.__ab = target;
  const TOMBOL = ["beli sekarang", "beli dengan voucher"];
  const box = document.createElement("div");
  box.style.cssText = "position:fixed;top:0;left:0;z-index:999999;background:#000;color:#0f0;padding:8px;font:14px monospace";
  document.body.appendChild(box);
  const cari = (t) => [...document.querySelectorAll("button")].find((b) =>
    b.innerText.trim().toLowerCase().startsWith(t.toLowerCase()));
  const aktif = (b) => b && !b.disabled && b.getAttribute("aria-disabled") !== "true" &&
    !/disabled/i.test(b.className);
  function beli() {
    const mulai = Date.now();
    let i = 0;
    const t = setInterval(() => {
      if (location.pathname !== PATH) return;
      if (Date.now() - mulai > 30000) {
        clearInterval(t);
        sessionStorage.setItem(KEY, "selesai");
        box.textContent = "Gagal: tombol gak ketemu / stok habis";
        return;
      }
      if (i < VARIAN.length) {
        const v = cari(VARIAN[i]);
        if (aktif(v)) { v.click(); i++; }
        return;
      }
      const b = TOMBOL.map(cari).find(aktif);
      if (b) {
        clearInterval(t);
        sessionStorage.setItem(KEY, MAKS > 0 ? "bayar" : "selesai");
        b.click();
        box.textContent = "Diklik!";
        if (MAKS > 0) lanjut();
      }
    }, 250);
  }
  if (sessionStorage.getItem(KEY) === "reload") return beli();
  const tunggu = setInterval(() => {
    const sisa = target - Date.now();
    box.textContent = "Mulai dalam " + Math.max(0, Math.ceil(sisa / 1000)) + " detik";
    if (sisa <= 0) {
      clearInterval(tunggu);
      sessionStorage.setItem(KEY, "reload");
      location.reload();
    }
  }, 100);
}
