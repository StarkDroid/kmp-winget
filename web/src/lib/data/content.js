import { SITE, scoopCommands, wingetCommand, wingetUpgradeCommand } from './site.js';

export const metrics = [
	{ value: '<30 ms', label: 'registry scan on launch', icon: 'zap' },
	{ value: 'Kotlin', label: 'Compose Desktop tech stack', icon: 'code' },
	{ value: 'Free', label: 'free to use, open source', icon: 'heart' },
	{ value: '10 / 11', label: 'Windows x64 support', icon: 'windows' }
];

export const showcase = [
	{ label: 'Driver updates', icon: 'chip' },
	{ label: 'Deep cleanup', icon: 'trash' },
	{ label: 'Package manager', icon: 'package' },
	{ label: 'Smart uninstaller', icon: 'package-x' },
	{ label: 'System telemetry', icon: 'activity' }
];

export const comparisonTools = [
	{
		id: 'kmp',
		name: 'KMP WinGet',
		short: 'KMP',
		tagline: 'All-in-one native app',
		accent: true
	},
	{
		id: 'unigetui',
		name: 'UniGetUI',
		short: 'UniGetUI',
		tagline: 'Package manager GUI'
	},
	{
		id: 'winget',
		name: 'WinGet CLI',
		short: 'WinGet',
		tagline: 'Command line'
	},
	{
		id: 'chocolatey',
		name: 'Chocolatey GUI',
		short: 'Choco',
		tagline: 'Chocolatey packages'
	}
];

export const comparisonCapabilities = [
	{
		label: 'App package updates',
		hint: 'WinGet, Store and local apps',
		scores: { kmp: 1, unigetui: 1, winget: 1, chocolatey: 1 }
	},
	{
		label: 'Local EXE/MSI discovery',
		hint: 'Add/Remove Programs entries',
		scores: { kmp: 1, unigetui: 1, winget: 0.5, chocolatey: 0 }
	},
	{
		label: 'WUA driver updates',
		hint: 'Windows Update Agent, in-app',
		scores: { kmp: 1, unigetui: 0, winget: 0, chocolatey: 0 }
	},
	{
		label: 'Deep cleanup scan',
		hint: 'Scored app data and empty folders',
		scores: { kmp: 1, unigetui: 0, winget: 0, chocolatey: 0 }
	},
	{
		label: 'Smart uninstall',
		hint: 'Vendor uninstaller plus app data',
		scores: { kmp: 1, unigetui: 0.5, winget: 0.5, chocolatey: 0.5 }
	},
	{
		label: 'System telemetry',
		hint: 'CPU, RAM, GPU and storage',
		scores: { kmp: 1, unigetui: 0, winget: 0, chocolatey: 0 }
	},
	{
		label: 'Unified native UI',
		hint: 'No terminal or second app',
		scores: { kmp: 1, unigetui: 1, winget: 0, chocolatey: 1 }
	}
];

export const features = [
	{
		id: 'updates',
		icon: 'refresh',
		size: 'wide',
		kicker: 'Packages',
		title: 'Updates that find everything',
		body: 'WinGet covers the catalogue. The built-in registry scanner also finds EXE and MSI installs, matches them to WinGet IDs and compares versions properly — so older local apps stop hiding.',
		href: '/docs/packages/',
		demo: 'updates'
	},
	{
		id: 'drivers',
		icon: 'chip',
		size: 'standard',
		kicker: 'Drivers',
		title: 'Driver updates, in-app',
		body: 'See what is in the Windows Driver Store grouped by device class, query the Windows Update Agent catalogue and install matching packages with a standard UAC prompt.',
		href: '/docs/drivers/'
	},
	{
		id: 'cleanup',
		icon: 'trash',
		size: 'cleanup',
		kicker: 'Cleanup',
		title: 'Cleanup with a safety net',
		body: 'Leftover app-data folders and empty folder chains are scored before you see them. Nothing is deleted permanently — confirmed items go to the Recycle Bin.',
		href: '/docs/cleanup/',
		demo: 'safety'
	},
	{
		id: 'uninstall',
		icon: 'package-x',
		size: 'third',
		kicker: 'Uninstall',
		title: 'Remove it completely',
		body: 'Run the vendor uninstaller, fall back to WinGet, then optionally move matching app data to the Recycle Bin. A path-guarded force remove exists for stubborn packages.',
		href: '/docs/packages/#uninstall'
	},
	{
		id: 'dashboard',
		icon: 'activity',
		size: 'narrow',
		kicker: 'System',
		title: 'Your machine, at a glance',
		body: 'Live CPU, RAM and network telemetry, GPU utilisation and temperature where supported, plus a per-drive storage breakdown.',
		href: '/docs/system/'
	},
	{
		id: 'search',
		icon: 'search',
		size: 'third',
		kicker: 'Catalogue',
		title: 'Search, filter, batch',
		body: 'Instant debounced search by name, ID or publisher, source filters, multi-column sorting, multi-select and a background update queue.',
		href: '/docs/packages/#search'
	},
	{
		id: 'local',
		icon: 'lock',
		size: 'third',
		kicker: 'Privacy',
		title: 'Local by design',
		body: 'No account, no sign-in, no analytics. Discovery, driver enumeration and cleanup scans run on your PC through native Win32 APIs and a small Rust helper.',
		href: '/docs/safety/'
	},
	{
		id: 'terminal',
		icon: 'terminal',
		size: 'third',
		kicker: 'Transparency',
		title: 'A live terminal, real answers',
		body: 'Every install, upgrade and uninstall streams stdout and stderr into a live log drawer. You always know what WinGet is doing and why something failed.',
		href: '/docs/packages/#logs'
	}
];

export const screenshots = [
	{
		id: 'overview',
		tab: 'Overview',
		title: 'Packages, dark mode',
		src: '/assets/Darkmode.png',
		alt: 'KMP WinGet Package Manager showing installed packages, versions and update actions in dark mode',
		caption: 'The installed-package list with source filters and a single jade accent.',
		href: '/docs/packages/'
	},
	{
		id: 'light',
		tab: 'Light mode',
		title: 'Light mode',
		src: '/assets/Lightmode.png',
		alt: 'KMP WinGet Package Manager in light mode',
		caption: 'The same layout in the light theme, including native title-bar synchronisation.',
		href: '/docs/packages/'
	},
	{
		id: 'drivers',
		tab: 'Drivers',
		title: 'Device drivers',
		src: '/assets/Drivers.png',
		alt: 'Device drivers grouped by device class with Windows Update controls',
		caption: 'Driver Store entries grouped by class, with Windows Update resolution built in.',
		href: '/docs/drivers/'
	},
	{
		id: 'cleanup',
		tab: 'Cleanup',
		title: 'Cleanup and safety',
		src: '/assets/Cleanup.png',
		alt: 'Cleanup scanner with safety filters and selectable leftover items',
		caption: 'Leftovers scored Safe, Recently used or In use before anything is selected.',
		href: '/docs/cleanup/'
	},
	{
		id: 'system',
		tab: 'System',
		title: 'System dashboard',
		src: '/assets/System.png',
		alt: 'System telemetry and storage dashboard',
		caption: 'Telemetry, storage and maintenance tools without opening a second app.',
		href: '/docs/system/'
	},
	{
		id: 'update',
		tab: 'App update',
		title: 'In-app updates',
		src: '/assets/Update.png',
		alt: 'In-app update dialog with a generated changelog',
		caption: 'Check GitHub Releases, read the changelog and launch the installer from inside the app.',
		href: '/docs/faq/#installing'
	}
];

export const installers = [
	{
		id: 'installer',
		tab: 'Windows installer',
		icon: 'download',
		title: 'The straightforward way',
		description:
			'The MSI installs per-machine, adds Start Menu entries and keeps a normal Add/Remove Programs entry. The EXE is the same jpackage build if you prefer it.',
		actions: [
			{ label: 'Download .msi', asset: 'msi', variant: 'primary', icon: 'download' },
			{ label: 'Download .exe', asset: 'exe', variant: 'secondary', icon: 'download' }
		],
		note: 'Checksums and the changelog are on the release page. No Java install is required — the runtime is bundled.'
	},
	{
		id: 'winget',
		tab: 'WinGet',
		icon: 'terminal',
		title: 'One command, native updates',
		description:
			'Install and upgrade through the package manager the app is built around. WinGet also uninstalls it cleanly later.',
		code: wingetCommand,
		secondaryCode: `# later\n${wingetUpgradeCommand}`,
		note: `The manifest is in review at microsoft/winget-pkgs. Until it is accepted, use the installer and then upgrade with the same command.`,
		noteHref: SITE.wingetPr,
		noteLabel: 'Follow the manifest review'
	},
	{
		id: 'scoop',
		tab: 'Scoop',
		icon: 'box',
		title: 'Portable, no admin prompt',
		description:
			'Add the StarkDroid bucket once and keep KMP WinGet inside your Scoop folder. Updates arrive with the rest of your Scoop apps.',
		code: scoopCommands,
		secondaryCode: `# later\nscoop update ${SITE.scoopPackage}`,
		note: 'The portable ZIP is also attached to every GitHub release for manual use.'
	},
	{
		id: 'portable',
		tab: 'Portable ZIP',
		icon: 'archive',
		title: 'Unzip and run',
		description:
			'No installer, no registry entry. Download the portable ZIP, extract it anywhere and run the launcher. Great for a USB drive or a locked-down PC.',
		actions: [{ label: 'Download portable .zip', asset: 'zip', variant: 'primary', icon: 'archive' }],
		note: 'The helper binary lives next to the app, so keep the extracted folder together when you move it.'
	}
];

export const faqs = [
	{
		q: 'Is it really free?',
		a: 'Yes. KMP WinGet is open source under AGPL-3.0. There is no paid tier, no account and no feature locked behind a subscription.'
	},
	{
		q: 'Does it replace WinGet?',
		a: 'No — it is a native front end for it. Installs, upgrades and uninstalls run through the real winget.exe with the safety flags set for you. The app manages what is already installed; it is not a store for discovering new packages.'
	},
	{
		q: 'Can I install it with WinGet yet?',
		a: 'The Trishiraj.KMPWinGet manifest is in review with microsoft/winget-pkgs. Until it is accepted, use the MSI or Scoop, then switch to winget upgrade once the package is live.'
	},
	{
		q: 'Why do driver updates use Windows Update and not WinGet?',
		a: 'WinGet is an application package manager and does not publish a driver catalogue. KMP WinGet lists what is in the Windows Driver Store with pnputil, then queries the Windows Update Agent for matching driver packages and installs them in-app.'
	},
	{
		q: 'Do I need Java installed?',
		a: 'No. The installer bundles a trimmed Java runtime, and the native helper is compiled into the app. You only need Windows and WinGet.'
	},
	{
		q: 'Will cleanup delete my files permanently?',
		a: 'No. Confirmed cleanup items and matching app-data folders are moved to the Recycle Bin. Protected system paths are skipped and every candidate is scored before you can select it.'
	},
	{
		q: 'Can it remove an app whose uninstaller is broken?',
		a: 'Yes, if you opt in per uninstall. The flow tries the vendor uninstaller, then WinGet. The force-remove fallback deletes the Add/Remove Programs entry and moves the registered install folder to the Recycle Bin, with path guards and a log of anything skipped.'
	},
	{
		q: 'Does it collect telemetry?',
		a: 'No analytics, tracking or accounts. The app checks GitHub Releases for a newer version when you open the update dialog, and WinGet itself talks to its configured sources when you run an operation.'
	}
];

export const docsTeaser = [
	{
		icon: 'download',
		kicker: 'Start',
		title: 'Installation',
		body: 'Every channel, checksum verification and first-launch notes.',
		href: '/docs/installation/'
	},
	{
		icon: 'package',
		kicker: 'Use',
		title: 'Packages and updates',
		body: 'Sources, smart filtering, the update queue and the uninstall pipeline.',
		href: '/docs/packages/'
	},
	{
		icon: 'trash',
		kicker: 'Understand',
		title: 'Cleanup safety',
		body: 'How scores, protected paths and the Recycle Bin actually work.',
		href: '/docs/cleanup/'
	},
	{
		icon: 'code',
		kicker: 'Build',
		title: 'Build from source',
		body: 'Toolchain, local run, native helper and installer packaging.',
		href: '/docs/building/'
	}
];

export const quickLinks = [
	{ label: 'Windows 10 1809+ or Windows 11', icon: 'windows' },
	{ label: 'x64 · ~250 MB installed', icon: 'hard-drive' },
	{ label: 'WinGet CLI available', icon: 'terminal' },
	{ label: 'No account required', icon: 'shield' }
];

export const networkCalls = [
	{
		label: 'WinGet operations',
		detail: 'When you install, upgrade or uninstall: the same source traffic WinGet would make on its own.',
		icon: 'terminal'
	},
	{
		label: 'GitHub release check',
		detail: 'Only when you open the in-app update dialog, to read the latest release and changelog.',
		icon: 'refresh'
	},
	{
		label: 'Nothing else',
		detail: 'No analytics endpoint, no account service, no background telemetry.',
		icon: 'lock'
	}
];
