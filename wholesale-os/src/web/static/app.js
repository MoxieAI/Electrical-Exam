// Small helpers. Every page works without them.
document.addEventListener("submit", (e) => {
  const ask = e.target.dataset.confirm;
  if (ask && !confirm(ask)) { e.preventDefault(); return; }
  if (e.target.dataset.once !== undefined) setTimeout(() => e.target.querySelectorAll("button").forEach((b) => (b.disabled = true)), 0);
});
document.addEventListener("click", (e) => {
  const copy = e.target.closest("[data-copy]");
  if (copy) navigator.clipboard.writeText(copy.dataset.copy).then(() => (copy.textContent = "Copied"));
  if (e.target.id === "locate") {
    const note = document.getElementById("where");
    note.textContent = "Finding you";
    navigator.geolocation.getCurrentPosition(
      (p) => { document.getElementById("lat").value = p.coords.latitude; document.getElementById("lng").value = p.coords.longitude;
               note.textContent = "Location saved. Still type the address off the house."; },
      () => { note.textContent = "Your phone did not share its location. The address alone is fine."; });
  }
});
