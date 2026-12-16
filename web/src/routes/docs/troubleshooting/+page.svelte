<script>
	import Seo from '#lib/components/Seo.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { TROUBLESHOOTING } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';
</script>

<Seo
	title="Troubleshooting — KMP WinGet Docs"
	description={TROUBLESHOOTING.description}
	path="/docs/troubleshooting/"
/>

<p>
	Most problems are environmental: a missing WinGet, an unreachable source or a vendor
	uninstaller that refuses to cooperate. Work through the section that matches the symptom
	before opening an issue.
</p>

<h2 id="winget">WinGet is missing</h2>
<p>
	The app drives the real <code>winget.exe</code>. If it cannot be found, the package list stays
	empty and operations fail immediately.
</p>
<CodeBlock code={'winget --version\nwinget source list'} label="PowerShell" />
<ul>
	<li>Install or update <strong>App Installer</strong> from the Microsoft Store.</li>
	<li>Confirm <code>winget</code> resolves on <code>PATH</code> in a fresh terminal.</li>
	<li>Run <code>winget source reset --force</code> if the sources list is corrupt.</li>
	<li>Restart the app after fixing the CLI so it can pick up the new path.</li>
</ul>

<h2 id="launch">The app will not launch</h2>
<ul>
	<li>Check the Windows version: 10 version 1809 or newer, or Windows 11, on x64.</li>
	<li>If SmartScreen blocks an unsigned build, verify the SHA-256 against the release notes, then choose <em>More info → Run anyway</em>.</li>
	<li>For the portable ZIP, keep the whole folder together — the helper binary must stay in <code>bin</code>.</li>
	<li>Antivirus software occasionally quarantines the helper. Restore it and add an exclusion only if you trust the release checksum.</li>
</ul>

<h2 id="updates">Updates fail or stall</h2>
<ol>
	<li>Open the log drawer and read the last lines. WinGet reports the failing source and reason.</li>
	<li>Run the same package manually to confirm: <code>winget upgrade --id &lt;id&gt; -e</code>.</li>
	<li>Accept source agreements with <code>winget source update</code>.</li>
	<li>For local apps with a confident match, the prepared method is <code>winget install --id</code>; if it fails, the vendor installer may need a manual run. Refresh the package list after fixing WinGet sources so the prepared method is rebuilt.</li>
</ol>
<p>
	A package that constantly shows the same update usually has a version string the comparator
	can read but WinGet cannot apply — pin it in WinGet if you want the badge to stop.
</p>

<h2 id="drivers">Driver updates</h2>
<ul>
	<li>No update appears: Windows Update may simply not publish one for that device.</li>
	<li>The UAC prompt was cancelled: nothing changed. Click <strong>Update driver</strong> again.</li>
	<li>Install succeeded but Windows asks for a reboot: save your work and restart.</li>
	<li>A device misbehaves afterwards: roll back in Device Manager. This app does not implement its own rollback.</li>
	<li>Temperature shows <code>N/A</code>: the GPU vendor does not expose it through a supported interface.</li>
</ul>

<h2 id="cleanup">Cleanup results</h2>
<ul>
	<li><strong>No items found</strong> — try the other mode, a different drive, or lower your expectations: the scanner is intentionally conservative.</li>
	<li><strong>An item was skipped</strong> — it matched a protected path or was in use. The result report lists the reason.</li>
	<li><strong>The scan is slow</strong> — drive-wide empty-folder scans on a large or network drive take time. Cancel and narrow the drive.</li>
	<li><strong>Something broke after cleanup</strong> — restore the folder from the Recycle Bin before doing anything else.</li>
</ul>

<h2 id="uninstall">Uninstall problems</h2>
<p>The pipeline tries the vendor uninstaller first, then WinGet. If both fail:</p>
<ul>
	<li>Re-run the app as administrator for machine-wide MSI entries.</li>
	<li>Check that the uninstall string still points to an existing file.</li>
	<li>Use the opt-in force remove only as a last resort; it deletes the Add/Remove Programs entry and moves the install folder to the Recycle Bin.</li>
	<li>If the registry edit is denied, run the app elevated and try again — the app reports the failure instead of retrying silently.</li>
</ul>

<h2 id="reporting">Reporting a bug</h2>
<p>Include enough detail that the problem can be reproduced:</p>
<ul>
	<li>App version (shown in the header and the About dialog).</li>
	<li>Windows edition and build (<code>winver</code>).</li>
	<li>The package identifier and the installed and target versions.</li>
	<li>The last lines of the operation log, with any personal paths redacted.</li>
	<li>Whether you installed via MSI, Scoop or the portable ZIP.</li>
</ul>
<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>Open an issue</strong>
		Use the <a href={SITE.issues} target="_blank" rel="noopener">GitHub issue tracker</a>. Search
		first — environment problems are often already documented.
	</div>
</div>
