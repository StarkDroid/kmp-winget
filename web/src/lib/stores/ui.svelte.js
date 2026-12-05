export const ui = $state({
	paletteOpen: false,
	menuOpen: false,
	toast: ''
});

let toastTimer;

export function showToast(message) {
	ui.toast = message;
	if (typeof window === 'undefined') return;
	clearTimeout(toastTimer);
	toastTimer = window.setTimeout(() => {
		ui.toast = '';
	}, 2600);
}

export function openPalette() {
	ui.paletteOpen = true;
	ui.menuOpen = false;
}

export function closePalette() {
	ui.paletteOpen = false;
}

export function toggleMenu() {
	ui.menuOpen = !ui.menuOpen;
}
