<script>
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { resolve } from '$app/paths';
	import { SAFETY } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';
</script>

<Seo title="Safety and privacy — KMP WinGet Docs" description={SAFETY.description} path="/docs/safety/" />

<p>
	KMP WinGet is a local desktop utility. It has no account system, no analytics endpoint and no
	cloud component. This page explains exactly what runs on your machine, what leaves it and how
	destructive actions are guarded.
</p>

<h2 id="local">Local by default</h2>
<p>
	Package discovery reads the Windows registry. Driver discovery runs <code>pnputil</code>.
	Telemetry reads performance counters. Cleanup scans the file system. All of that happens on
	your PC, and the results never leave it.
</p>
<ul>
	<li>No sign-in, licence key or activation.</li>
	<li>No usage profiles, crash uploads or identifier generation.</li>
	<li>Settings are stored locally for the current user.</li>
</ul>

<h2 id="network">Network access</h2>
<p>Network traffic comes from the tools the app drives, not from a hidden service:</p>
<table>
	<thead>
		<tr><th>When</th><th>What happens</th></tr>
	</thead>
	<tbody>
		<tr>
			<td>Install, upgrade or uninstall</td>
			<td><code>winget.exe</code> contacts its configured sources, exactly as it would in a terminal.</td>
		</tr>
		<tr>
			<td>Driver scan or install</td>
			<td>The Windows Update Agent contacts Microsoft Update.</td>
		</tr>
		<tr>
			<td>You open the update dialog</td>
			<td>The app requests the latest release and repository metadata from the public GitHub API.</td>
		</tr>
	</tbody>
</table>
<p>
	There is no fourth row. If you want a fully offline session, avoid those actions; the package
	list, registry scan, cleanup and telemetry all work without a connection.
</p>

<h2 id="deletion">Reversible deletion</h2>
<p>
	Cleanup items and matching app-data folders are moved to the Recycle Bin through the Windows
	shell API. The app never calls a permanent recursive delete for user data. Registry cleanup
	is the one place files are not involved: each entry is first exported to a restorable
	<code>.reg</code> backup under <code>%LOCALAPPDATA%\KMPWinGet\registry-backups</code>, and
	nothing is changed when that backup cannot be written. Uninstalling an application runs its
	own uninstaller, which may of course remove its own files permanently — that is the vendor's
	behaviour, not a cleanup action.
</p>

<div class="callout callout-danger">
	<Icon name="alert" size={16} />
	<div>
		<strong>The one exception: force remove</strong>
		If you explicitly opt in, the force-remove fallback deletes the Add/Remove Programs registry
		entry and moves the registered install folder to the Recycle Bin. The registry change is not
		reversible. It never runs without the checkbox and a confirmation click.
	</div>
</div>

<h2 id="consent">Explicit consent</h2>
<ul>
	<li>Updates are queued only for rows you selected.</li>
	<li>Uninstall always opens a confirmation dialog.</li>
	<li>“Also remove app data” is unchecked by default and shows a live folder and size preview.</li>
	<li>“Force remove on failure” is a separate opt-in on the same dialog.</li>
	<li>Cleanup never preselects items and always asks before moving anything.</li>
	<li>Driver installs require your click and a standard UAC prompt.</li>
</ul>

<h2 id="paths">Path guards</h2>
<p>
	Destructive file operations refuse protected locations: <code>Windows</code>,
	<code>System32</code>, <code>WinSxS</code>, <code>DriverStore</code>,
	<code>$Recycle.Bin</code>, drive roots and Program Files roots. Reparse points and symbolic
	links are skipped so a junction cannot redirect a delete outside the intended folder. Every
	skipped path is logged.
</p>

<h2 id="license">Open source</h2>
<p>
	The full source is available under AGPL-3.0, including the Kotlin app, the Rust helper and this
	website. You can audit every native call and build the binaries yourself using the
	<a href={resolve('/docs/building/')}>build guide</a>.
</p>
<p>
	Read the <a href={SITE.license} target="_blank" rel="noopener">licence text</a> or browse the
	<a href={SITE.repo} target="_blank" rel="noopener">repository</a>.
</p>
