const page = (slug, title, short, icon, description, sections) => ({
	slug,
	title,
	short,
	icon,
	description,
	sections
});

export const DOCS_HOME = page(
	'/docs/',
	'Documentation',
	'Overview',
	'book',
	'Everything you need to install, use and understand KMP WinGet Package Manager.',
	[
		{ id: 'what-it-is', title: 'What it is' },
		{ id: 'sixty-second-tour', title: '60-second tour' },
		{ id: 'requirements', title: 'Requirements' },
		{ id: 'where-to-next', title: 'Where to go next' },
		{ id: 'getting-help', title: 'Getting help' }
	]
);

export const INSTALLATION = page(
	'/docs/installation/',
	'Installation',
	'Installation',
	'download',
	'Install with the MSI, WinGet, Scoop or the portable ZIP — then verify it and launch it.',
	[
		{ id: 'requirements', title: 'Requirements' },
		{ id: 'installer', title: 'Windows installer' },
		{ id: 'winget', title: 'WinGet' },
		{ id: 'scoop', title: 'Scoop' },
		{ id: 'portable', title: 'Portable ZIP' },
		{ id: 'verify', title: 'Verify the download' },
		{ id: 'first-run', title: 'First launch' },
		{ id: 'uninstall', title: 'Uninstall' }
	]
);

export const PACKAGES = page(
	'/docs/packages/',
	'Packages and updates',
	'Packages',
	'package',
	'Browse installed software, compare versions correctly and run updates through a visible queue.',
	[
		{ id: 'overview', title: 'Overview' },
		{ id: 'browse', title: 'Browse and sort' },
		{ id: 'search', title: 'Search and filter' },
		{ id: 'updates', title: 'Run updates' },
		{ id: 'local-apps', title: 'Local and non-WinGet apps' },
		{ id: 'uninstall', title: 'Uninstall a package' },
		{ id: 'logs', title: 'Read the live log' }
	]
);

export const DRIVERS = page(
	'/docs/drivers/',
	'Drivers',
	'Drivers',
	'chip',
	'See the Windows Driver Store, query Windows Update for newer driver packages and install them in-app.',
	[
		{ id: 'overview', title: 'How drivers work here' },
		{ id: 'installed', title: 'Installed drivers' },
		{ id: 'scan', title: 'Check for updates' },
		{ id: 'install', title: 'Install a driver update' },
		{ id: 'remove', title: 'Remove an old package' },
		{ id: 'limits', title: 'Limitations' }
	]
);

export const CLEANUP = page(
	'/docs/cleanup/',
	'Cleanup',
	'Cleanup',
	'trash',
	'Find leftover app data and empty folders with safety scoring, explicit selection and Recycle Bin deletion.',
	[
		{ id: 'modes', title: 'Two scan modes' },
		{ id: 'scan', title: 'Run a scan' },
		{ id: 'safety', title: 'Safety scores' },
		{ id: 'selection', title: 'Select and remove' },
		{ id: 'protected', title: 'Protected paths' },
		{ id: 'results', title: 'After the cleanup' }
	]
);

export const SYSTEM = page(
	'/docs/system/',
	'System tools',
	'System',
	'activity',
	'Live telemetry, storage breakdown, Windows Disk Cleanup and WinGet health tools in one dashboard.',
	[
		{ id: 'overview', title: 'The dashboard' },
		{ id: 'telemetry', title: 'Live telemetry' },
		{ id: 'storage', title: 'Storage' },
		{ id: 'maintenance', title: 'Maintenance tools' },
		{ id: 'limits', title: 'What it does not do' }
	]
);

export const SAFETY = page(
	'/docs/safety/',
	'Safety and privacy',
	'Safety & privacy',
	'shield',
	'What stays on your PC, when the app touches the network and how destructive actions are guarded.',
	[
		{ id: 'local', title: 'Local by default' },
		{ id: 'network', title: 'Network access' },
		{ id: 'deletion', title: 'Reversible deletion' },
		{ id: 'consent', title: 'Explicit consent' },
		{ id: 'paths', title: 'Path guards' },
		{ id: 'license', title: 'Open source' }
	]
);

export const TROUBLESHOOTING = page(
	'/docs/troubleshooting/',
	'Troubleshooting',
	'Troubleshooting',
	'wrench',
	'Fix the usual suspects: missing WinGet, failed updates, driver prompts and stubborn uninstallers.',
	[
		{ id: 'winget', title: 'WinGet is missing' },
		{ id: 'launch', title: 'The app will not launch' },
		{ id: 'updates', title: 'Updates fail or stall' },
		{ id: 'drivers', title: 'Driver updates' },
		{ id: 'cleanup', title: 'Cleanup results' },
		{ id: 'uninstall', title: 'Uninstall problems' },
		{ id: 'reporting', title: 'Reporting a bug' }
	]
);

export const FAQ = page(
	'/docs/faq/',
	'FAQ',
	'FAQ',
	'help',
	'Short answers about installs, updates, drivers, cleanup and privacy.',
	[
		{ id: 'general', title: 'General' },
		{ id: 'installing', title: 'Installing and updating' },
		{ id: 'packages', title: 'Packages' },
		{ id: 'drivers', title: 'Drivers' },
		{ id: 'cleanup', title: 'Cleanup' },
		{ id: 'privacy', title: 'Privacy' }
	]
);

export const BUILDING = page(
	'/docs/building/',
	'Build from source',
	'Building',
	'code',
	'Run the desktop app, compile the native helper and produce your own installers.',
	[
		{ id: 'requirements', title: 'Toolchain' },
		{ id: 'run', title: 'Run locally' },
		{ id: 'package', title: 'Build installers' },
		{ id: 'structure', title: 'Project structure' },
		{ id: 'checks', title: 'Checks before a PR' }
	]
);

export const PACKAGING = page(
	'/docs/packaging/',
	'Packaging and releases',
	'Packaging',
	'rocket',
	'How releases, WinGet manifests, the Scoop bucket and the landing page are published.',
	[
		{ id: 'channels', title: 'Release channels' },
		{ id: 'releases', title: 'Cut a release' },
		{ id: 'winget', title: 'WinGet manifests' },
		{ id: 'scoop', title: 'Scoop bucket' },
		{ id: 'automation', title: 'Automation' },
		{ id: 'secrets', title: 'Repository secrets' },
		{ id: 'validation', title: 'Validation' }
	]
);

export const DOC_GROUPS = [
	{
		title: 'Start here',
		pages: [DOCS_HOME, INSTALLATION]
	},
	{
		title: 'Using the app',
		pages: [PACKAGES, DRIVERS, CLEANUP, SYSTEM, SAFETY]
	},
	{
		title: 'Reference',
		pages: [TROUBLESHOOTING, FAQ]
	},
	{
		title: 'Maintainers',
		pages: [BUILDING, PACKAGING]
	}
];

export const DOC_PAGES = DOC_GROUPS.flatMap((group) => group.pages);

export function docsEntryForPath(pathname) {
	const normalized = `/${pathname.replace(/^\/+|\/+$/g, '')}/`.replace('//', '/');
	return DOC_PAGES.find((entry) => entry.slug === normalized) ?? null;
}

export function docsNeighbours(slug) {
	const index = DOC_PAGES.findIndex((entry) => entry.slug === slug);
	return {
		previous: index > 0 ? DOC_PAGES[index - 1] : null,
		next: index >= 0 && index < DOC_PAGES.length - 1 ? DOC_PAGES[index + 1] : null
	};
}
