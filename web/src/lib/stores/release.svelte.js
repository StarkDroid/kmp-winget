import { browser } from '$app/environment';
import { SITE } from '#lib/data/site.js';

const CACHE_KEY = 'kmp-release-v1';
const MAX_AGE = 6 * 60 * 60 * 1000;

export const release = $state({
	version: SITE.version,
	assets: {},
	stars: null,
	loading: false,
	loaded: false
});

let requested = false;

function extensionOf(name = '') {
	const lower = name.toLowerCase();
	if (lower.endsWith('.msi')) return 'msi';
	if (lower.endsWith('.exe')) return 'exe';
	if (lower.endsWith('.zip')) return 'zip';
	return null;
}

function apply(data) {
	if (!data) return;
	if (data.version) release.version = data.version;
	if (data.assets) release.assets = data.assets;
	release.stars = data.stars ?? release.stars;
}

function cache(data) {
	try {
		localStorage.setItem(CACHE_KEY, JSON.stringify({ ...data, at: Date.now() }));
	} catch (error) {
		/* A full or unavailable storage should never break the page. */
	}
}

export async function loadRelease() {
	if (!browser || requested) return;
	requested = true;

	try {
		const cached = JSON.parse(localStorage.getItem(CACHE_KEY) || 'null');
		if (cached && cached.at && Date.now() - cached.at < MAX_AGE) apply(cached);
	} catch (error) {
		/* Ignore malformed caches. */
	}

	release.loading = true;

	const headers = { Accept: 'application/vnd.github+json' };

	try {
		const [releaseResponse, repoResponse] = await Promise.all([
			fetch('https://api.github.com/repos/StarkDroid/kmp-winget/releases/latest', { headers }),
			fetch('https://api.github.com/repos/StarkDroid/kmp-winget', { headers })
		]);

		let version = release.version;
		let assets = release.assets;

		if (releaseResponse.ok) {
			const data = await releaseResponse.json();
			const tag = String(data.tag_name || '').replace(/^v/i, '');
			if (/^\d+\.\d+\.\d+$/.test(tag)) version = tag;

			const nextAssets = {};
			for (const asset of data.assets || []) {
				const extension = extensionOf(asset.name);
				if (extension && !nextAssets[extension]) {
					nextAssets[extension] = asset.browser_download_url;
				}
			}
			if (Object.keys(nextAssets).length) assets = nextAssets;
		}

		let stars = release.stars;
		if (repoResponse.ok) {
			const repo = await repoResponse.json();
			if (Number.isFinite(repo.stargazers_count)) stars = repo.stargazers_count;
		}

		apply({ version, assets, stars });
		cache({ version: release.version, assets: release.assets, stars: release.stars });
	} catch (error) {
		/* Offline or rate-limited: keep the bundled version and release links. */
	} finally {
		release.loading = false;
		release.loaded = true;
	}
}

export function downloadHref(extension) {
	return release.assets[extension] || SITE.latestRelease;
}

export function formatStars(value) {
	if (!value) return null;
	if (value >= 1000) return `${(value / 1000).toFixed(value >= 10000 ? 0 : 1)}k`;
	return String(value);
}
