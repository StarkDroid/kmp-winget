<script>
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { resolve } from '$app/paths';
	import { DOCS_HOME } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';

	const map = [
		{ icon: 'download', title: 'Installation', body: 'MSI, Scoop and portable ZIP.', href: '/docs/installation/' },
		{ icon: 'package', title: 'Packages', body: 'Updates, local apps and the uninstall pipeline.', href: '/docs/packages/' },
		{ icon: 'chip', title: 'Drivers', body: 'Driver Store, Windows Update Agent and UAC.', href: '/docs/drivers/' },
		{ icon: 'trash', title: 'Cleanup', body: 'Safety scores, filters, the Recycle Bin and registry backups.', href: '/docs/cleanup/' },
		{ icon: 'activity', title: 'System', body: 'Telemetry, storage and maintenance tools.', href: '/docs/system/' },
		{ icon: 'code', title: 'Building', body: 'Toolchain, local run and installer packaging.', href: '/docs/building/' }
	];
</script>

<Seo
	title="Documentation — KMP WinGet Package Manager"
	description={DOCS_HOME.description}
	path="/docs/"
/>

<p>
	KMP WinGet Package Manager is a native Windows front end for the real
	<code>winget.exe</code>, combined with a registry scanner, a Driver Store view, a
	Windows Update Agent bridge and a safety-first cleanup tool. This documentation covers
	all of it — from the first install to cutting a release.
</p>

<h2 id="what-it-is">What it is</h2>
<p>
	The app manages software that is <strong>already installed</strong> on your PC. It is not a
	store for discovering new packages: WinGet itself already does that well. Think of KMP
	WinGet as the missing desktop surface for everything you normally do from a terminal or
	three different Settings pages.
</p>
<ul>
	<li>See WinGet, Microsoft Store and local registry apps in one list.</li>
	<li>Compare versions properly and queue updates with visible logs.</li>
	<li>Enumerate the Windows Driver Store and install WUA driver updates in-app.</li>
	<li>Find leftover app data and empty folders, scored for safety.</li>
	<li>Watch CPU, RAM, network, GPU and storage from a single dashboard.</li>
</ul>

<h2 id="sixty-second-tour">60-second tour</h2>
<ol>
	<li>
		<strong>Install</strong> with the MSI, Scoop or the portable ZIP. The <a href={resolve('/docs/installation/')}>installation guide</a>
		covers every channel and checksum verification.
	</li>
	<li>
		<strong>Open the Packages tab.</strong> The registry scan is instant, then WinGet is
		queried in the background. Use the source filter or the search field to narrow the list.
	</li>
	<li>
		<strong>Update what matters.</strong> Select one row or several, then queue the updates.
		The live drawer streams the actual WinGet output.
	</li>
	<li>
		<strong>Check Drivers and System.</strong> Driver updates come from Windows Update, not
		WinGet. The System tab shows live telemetry, storage and maintenance tools.
	</li>
	<li>
		<strong>Run Cleanup when you need space.</strong> Review the safety tags, select only what
		you recognise, and confirm. Files go to the Recycle Bin; registry entries are backed up to
		restorable <code>.reg</code> files first.
	</li>
</ol>

<h2 id="requirements">Requirements</h2>
<table>
	<thead>
		<tr><th>Requirement</th><th>Detail</th></tr>
	</thead>
	<tbody>
		<tr><td>Operating system</td><td>Windows 10 version 1809 or newer, or Windows 11</td></tr>
		<tr><td>Architecture</td><td>x64</td></tr>
		<tr><td>Package manager</td><td>WinGet CLI (preinstalled on modern Windows)</td></tr>
		<tr><td>Runtime</td><td>None — the installer bundles a trimmed Java runtime</td></tr>
		<tr><td>Disk</td><td>About 125 MB installed</td></tr>
		<tr><td>Account</td><td>Not required. There is no sign-in and no telemetry.</td></tr>
	</tbody>
</table>

<h2 id="where-to-next">Where to go next</h2>
<div class="doc-map">
	{#each map as item (item.title)}
		<a href={resolve(item.href)}>
			<span class="map-icon"><Icon name={item.icon} size={17} /></span>
			<span>
				<strong>{item.title}</strong>
				<small>{item.body}</small>
			</span>
			<Icon name="arrow-right" size={14} />
		</a>
	{/each}
</div>

<h2 id="getting-help">Getting help</h2>
<p>
	Start with <a href={resolve('/docs/troubleshooting/')}>Troubleshooting</a>, then the
	<a href={resolve('/docs/faq/')}>FAQ</a>. If the answer is not there, open an issue with your
	Windows version, the app version and the exact steps that failed.
</p>
<p>
	The source, release notes and issue tracker are on
	<a href={SITE.repo} target="_blank" rel="noopener">GitHub</a>.
</p>

<style>
	.doc-map {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 0.55rem;
		margin-top: 1rem;
	}

	.doc-map a {
		display: flex;
		align-items: center;
		gap: 0.65rem;
		padding: 0.75rem;
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--surface);
		text-decoration: none;
		transition:
			border-color 180ms var(--ease),
			transform 180ms var(--ease);
	}

	.doc-map a:hover {
		border-color: var(--accent-line);
		transform: translateY(-1px);
	}

	.map-icon {
		display: grid;
		place-items: center;
		width: 32px;
		height: 32px;
		flex: none;
		border: 1px solid var(--border);
		border-radius: 8px;
		color: var(--accent-strong);
	}

	.doc-map a > span:nth-child(2) {
		display: grid;
		min-width: 0;
		gap: 0.05rem;
	}

	.doc-map strong {
		color: var(--text);
		font-size: 0.8rem;
	}

	.doc-map small {
		color: var(--text-faint);
		font-size: 0.68rem;
	}

	.doc-map a > :global(svg:last-child) {
		flex: none;
		margin-left: auto;
		color: var(--text-faint);
	}

	@media (max-width: 620px) {
		.doc-map {
			grid-template-columns: 1fr;
		}
	}
</style>
