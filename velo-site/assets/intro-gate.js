/* Home page, before the first paint: on the first visit of a session the hero starts as the QRX_ letters (home.js flies into them). */
try {
	if (!matchMedia("(prefers-reduced-motion: reduce)").matches && sessionStorage.getItem("velo.intro") !== "1") {
		document.documentElement.classList.add("intro-play");
	}
} catch (e) { /* storage blocked: no intro */ }
