<script>
	import Seo from '#lib/components/Seo.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { INSTALLATION } from '#lib/data/docs.js';
	import { release } from '#lib/stores/release.svelte.js';
	import {
		SITE,
		scoopCommands,
		scoopUpdateCommand,
		wingetCommand,
		wingetUpgradeCommand
	} from '#lib/data/site.js';
</script>

<Seo
	title="Installation — KMP WinGet Docs"
	description={INSTALLATION.description}
	path="/docs/installation/"
/>

<p>
	There are four supported channels. The MSI is the safest default, WinGet and Scoop keep
	the app in your existing package workflow, and the portable ZIP is there for machines
	where you cannot run an installer.
</p>

<h2 id="requirements">Requirements</h2>
<table>
	<thead>
		<tr><th>Item</th><th>Minimum</th></tr>
	</thead>
	<tbody>
		<tr><td>Windows</td><td>10 version 1809+ or Windows 11</td></tr>
		<tr><td>Architecture</td><td>x64</td></tr>
		<tr><td>WinGet</td><td><code>winget.exe</code> available on <code>PATH</code></td></tr>
		<tr><td>Disk space</td><td>~250 MB after install</td></tr>
		<tr><td>Administrator</td><td>Only for the per-machine MSI, driver installs and some uninstalls</td></tr>
	</tbody>
</table>

<h2 id="installer">Windows installer</h2>
<p>
	Download the <strong>.msi</strong> from the
	<a href={SITE.latestRelease} target="_blank" rel="noopener">latest release</a>. The MSI
	installs per-machine, registers a normal Add/Remove Programs entry and adds Start Menu
	shortcuts. The <strong>.exe</strong> is the same jpackage build for people who prefer a
	single-file installer.
</p>

<CodeBlock
	code={`msiexec /i kmpwinget-${release.version}.msi /qn\n# Uninstall later:\nmsiexec /x kmpwinget-${release.version}.msi /qn`}
	label="PowerShell — silent install"
/>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>No Java required</strong>
		The installer bundles a trimmed runtime. You do not need to install a JDK to run the app.
	</div>
</div>

<h2 id="winget">WinGet</h2>
<p>
	Once the manifest is accepted into <code>microsoft/winget-pkgs</code>, the package is
	available by identifier:
</p>

<CodeBlock code={wingetCommand} label="PowerShell" />

<p>Upgrade and uninstall use the same identifier:</p>

<CodeBlock code={`${wingetUpgradeCommand}\nwinget uninstall --id ${SITE.wingetId} -e`} label="PowerShell" />

<div class="callout callout-warn">
	<Icon name="alert" size={16} />
	<div>
		<strong>The manifest is still in review</strong>
		Until <a href={SITE.wingetPr} target="_blank" rel="noopener">pull request #497623</a> is merged,
		<code>winget install</code> may not find the package. Use the MSI or Scoop now, then switch to
		<code>winget upgrade</code> when it goes live.
	</div>
</div>

<h2 id="scoop">Scoop</h2>
<p>
	The app is published in the StarkDroid bucket as <code>kmpwinget</code>. Scoop installs the
	portable ZIP, so there is no admin prompt and no installer entry.
</p>

<CodeBlock code={scoopCommands} label="PowerShell" />
<CodeBlock code={scoopUpdateCommand} label="PowerShell — later" />

<p>
	To remove it: <code>scoop uninstall kmpwinget</code>. Scoop keeps your app data unless you
	remove the persist folder yourself.
</p>

<h2 id="portable">Portable ZIP</h2>
<p>
	Every release also attaches <code>kmpwinget-&lt;version&gt;-portable.zip</code>. Extract it
	anywhere and run the launcher. Keep the whole extracted folder together — the
	<code>bin</code> directory contains the native helper that powers driver installs and
	drive-wide cleanup.
</p>
<p>
	The portable build does not register an uninstaller. To remove it, delete the extracted
	folder and, if you want a completely clean slate, the app's settings under your user
	profile.
</p>

<h2 id="verify">Verify the download</h2>
<p>
	Each release lists SHA-256 digests. Compare the file you downloaded before running it:
</p>

<CodeBlock
	code={`Get-FileHash .\\kmpwinget-${release.version}.msi -Algorithm SHA256\nGet-FileHash .\\kmpwinget-${release.version}-portable.zip -Algorithm SHA256`}
	label="PowerShell"
/>

<p>
	The hash must match the release notes exactly. If it does not, delete the file and download
	it again from the official release page.
</p>

<div class="callout callout-warn">
	<Icon name="alert" size={16} />
	<div>
		<strong>SmartScreen and the publisher name</strong>
		Release builds are not code-signed yet. Windows may show an “Unknown publisher” warning;
		verify the SHA-256 first, then use <em>More info → Run anyway</em>.
	</div>
</div>

<h2 id="first-run">First launch</h2>
<p>
	The first window loads the installed-package list from the Windows registry immediately,
	then asks WinGet for catalogue metadata in the background. Expect the registry rows to
	appear in well under a second; the source badges fill in as WinGet responds.
</p>
<ul>
	<li>Run <code>winget --version</code> in a terminal if the app reports that WinGet is missing.</li>
	<li>Allow the network prompt if your firewall asks — WinGet needs its sources.</li>
	<li>Driver installs and some uninstalls will trigger a standard UAC prompt.</li>
	<li>Open the in-app update dialog only when you want to check GitHub for a new release.</li>
</ul>

<h2 id="uninstall">Uninstall</h2>
<p>
	Use the same channel you installed with:
</p>
<ul>
	<li><strong>MSI:</strong> Settings → Apps → Installed apps → KMP WinGet → Uninstall, or <code>msiexec /x</code>.</li>
	<li><strong>WinGet:</strong> <code>winget uninstall --id {SITE.wingetId} -e</code>.</li>
	<li><strong>Scoop:</strong> <code>scoop uninstall kmpwinget</code>.</li>
	<li><strong>Portable:</strong> delete the extracted folder.</li>
</ul>
<p>
	Uninstalling the application does not delete leftover app-data folders. The in-app uninstall
	dialog can move matching folders to the Recycle Bin when you tick <em>Also remove app data</em>.
</p>
