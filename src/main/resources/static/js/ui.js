// JS kecil untuk komponen UI bersama (Vanilla JS): menu mobile, notifikasi, dan modal.

document.addEventListener("DOMContentLoaded", () => {
  // ---- Menu navigasi di layar kecil ----
  const toggle = document.querySelector(".nav-toggle");
  const menu = document.querySelector(".nav-menu");
  if (toggle && menu) {
    toggle.addEventListener("click", () => {
      const open = menu.classList.toggle("open");
      toggle.setAttribute("aria-expanded", String(open));
    });
  }

  // ---- Notifikasi: tombol tutup, dan notifikasi sukses hilang sendiri setelah 5 detik ----
  document.querySelectorAll(".alert .alert-close").forEach((btn) => {
    btn.addEventListener("click", () => btn.closest(".alert").remove());
  });
  document.querySelectorAll(".alert-success").forEach((alertEl) => {
    setTimeout(() => alertEl.remove(), 5000);
  });

  // ---- Modal ----
  // Pemakaian: <button data-modal-open="id-modal" data-action="/url/hapus/5">Hapus</button>
  // Jika modal punya <form>, atribut action-nya diisi dari data-action tombol.
  let lastTrigger = null;

  function openModal(id, trigger) {
    const modal = document.getElementById(id);
    if (!modal) return;
    const form = modal.querySelector("form");
    if (form && trigger && trigger.dataset.action) {
      form.setAttribute("action", trigger.dataset.action);
    }
    lastTrigger = trigger;
    modal.hidden = false;
    const firstButton = modal.querySelector("button, a, input");
    if (firstButton) firstButton.focus();
  }

  function closeModals() {
    document.querySelectorAll(".modal").forEach((m) => { m.hidden = true; });
    if (lastTrigger) lastTrigger.focus();
  }

  document.querySelectorAll("[data-modal-open]").forEach((btn) => {
    btn.addEventListener("click", () => openModal(btn.dataset.modalOpen, btn));
  });
  document.querySelectorAll("[data-modal-close]").forEach((el) => {
    el.addEventListener("click", closeModals);
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") closeModals();
  });
});
