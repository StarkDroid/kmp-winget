/**
 * Single source for product metadata, links and the current version.
 * The version is also refreshed in the browser from the latest GitHub release.
 */
export const SITE = {
	name: 'KMP WinGet Package Manager',
	shortName: 'KMP WinGet',
	tagline: 'WinGet, finally worth looking at.',
	description:
		'A fast, native WinGet GUI for Windows 10 and 11. Update apps and drivers, reclaim disk space and watch your machine from one calm, local desktop app.',
	url: 'https://starkdroid.github.io',
	baseUrl: 'https://starkdroid.github.io/kmp-winget',
	repo: 'https://github.com/StarkDroid/kmp-winget',
	releases: 'https://github.com/StarkDroid/kmp-winget/releases',
	latestRelease: 'https://github.com/StarkDroid/kmp-winget/releases/latest',
	issues: 'https://github.com/StarkDroid/kmp-winget/issues',
	license: 'https://github.com/StarkDroid/kmp-winget/blob/main/LICENSE',
	publishing: 'https://github.com/StarkDroid/kmp-winget/blob/main/PUBLISHING.md',
	readme: 'https://github.com/StarkDroid/kmp-winget#readme',
	scoopBucket: 'https://github.com/StarkDroid/scoop-bucket',
	wingetPr: 'https://github.com/microsoft/winget-pkgs/pull/497623',
	author: 'Trishiraj',
	authorUrl: 'https://github.com/StarkDroid',
	wingetId: 'Trishiraj.KMPWinGet',
	scoopPackage: 'kmpwinget',
	version: '2.3.0'
};

export const wingetCommand = `winget install --id ${SITE.wingetId} -e`;
export const wingetUpgradeCommand = `winget upgrade --id ${SITE.wingetId} -e`;
export const scoopCommands = `scoop bucket add starkdroid ${SITE.scoopBucket}\nscoop install ${SITE.scoopPackage}`;
export const scoopUpdateCommand = `scoop update ${SITE.scoopPackage}`;
