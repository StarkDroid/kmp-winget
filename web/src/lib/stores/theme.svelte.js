import { browser } from '$app/environment';

export const theme = $state({ value: 'dark' });

function paint(value) {
	theme.value = value;
	if (!browser) return;
	document.documentElement.dataset.theme = value;
	try {
		localStorage.setItem('kmp-theme', value);
	} catch (error) {
		/* Storage can be unavailable in private or embedded contexts. */
	}
	const meta = document.querySelector('meta[name="theme-color"]');
	if (meta) meta.setAttribute('content', value === 'dark' ? '#050d0c' : '#f4faf8');
}

export function initTheme() {
	if (!browser) return;
	paint(document.documentElement.dataset.theme === 'light' ? 'light' : 'dark');
}

export function toggleTheme() {
	paint(theme.value === 'light' ? 'dark' : 'light');
}
