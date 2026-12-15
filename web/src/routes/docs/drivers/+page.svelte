<script>
	import { resolve } from '$app/paths';
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import { DRIVERS } from '#lib/data/docs.js';
</script>

<Seo title="Drivers — KMP WinGet Docs" description={DRIVERS.description} path="/docs/drivers/" />

<p>
	Drivers are a separate world from application packages. KMP WinGet treats them that way:
	the installed list comes from the Windows Driver Store, and updates come from the Windows
	Update Agent.
</p>

<h2 id="overview">How drivers work here</h2>
<p>
	WinGet is an application package manager and does not publish a driver catalogue. Using it
	as a driver source would be misleading. Instead:
</p>
<ul>
	<li>Installed drivers are enumerated with <code>pnputil /enum-drivers</code>.</li>
	<li>Updates are searched through the <strong>Windows Update Agent</strong> COM API.</li>
	<li>Only driver-class packages are shown.</li>
	<li>Installation happens in-app through an elevated helper, with a normal UAC prompt.</li>
</ul>

<h2 id="installed">Installed drivers</h2>
<p>
	The Drivers tab lists the packages Windows actually has in its Driver Store, grouped by
	device class (display, network, audio, storage, and so on). Each row shows the published
	name, provider, version and class.
</p>
<p>
	A driver package can contain several devices. Removing a package affects every device that
	depends on it, which is why deletion is a separate, explicit action.
</p>

<h2 id="scan">Check for updates</h2>
<p>
	Use <strong>Scan</strong> on a row to perform a fresh Windows Update Agent search for that
	driver. If a newer package exists, the row changes to <strong>Update driver</strong>. If not,
	the app reports that the driver is already current.
</p>
<p>The comparison uses the same version logic as packages:</p>
<CodeBlock
	code={'VersionComparator.isNewer(currentVersion, availableVersion)\n\n// Only a strictly newer WUA package becomes an update.'}
	label="Decision rule"
/>

<h2 id="install">Install a driver update</h2>
<ol>
	<li>Click <strong>Update driver</strong> on an available update.</li>
	<li>Windows shows a UAC prompt. Approve it to continue.</li>
	<li>The helper downloads the package from Windows Update and installs it.</li>
	<li>The app reports success or failure, plus any reboot requirement.</li>
</ol>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>Why the UAC prompt?</strong>
		Driver installation modifies the Driver Store and device configuration, which requires
		administrator rights. The app does not silently elevate and does not open Windows Update
		settings for you.
	</div>
</div>

<p>
	A reboot is sometimes required even when installation succeeds. Save your work before
	installing a display or storage driver, and reboot when the result dialog asks for it.
</p>

<h2 id="remove">Remove an old package</h2>
<p>
	The driver table also supports removing an installed driver package with
	<code>pnputil /delete-driver &lt;published-name&gt; /uninstall</code>. This needs
	administrator rights.
</p>

<div class="callout callout-danger">
	<Icon name="alert" size={16} />
	<div>
		<strong>Deleting an active driver can break hardware</strong>
		Only remove a package when you are replacing it or cleaning up an obsolete version and you
		have a recovery path. Windows may prompt for a restart, and the device can stop working
		until a compatible driver is installed again.
	</div>
</div>

<h2 id="limits">Limitations</h2>
<ul>
	<li>No update appears if Windows Update does not publish one for that device.</li>
	<li>Optional/OEM utilities may live in Windows Update but outside the driver class; they are not shown as drivers.</li>
	<li>A cancelled UAC prompt aborts the install cleanly; nothing is changed.</li>
	<li>Driver rollback is handled by Windows, not by this app. Use Device Manager if a new driver misbehaves.</li>
	<li>Temperature sensors are hardware-specific and are covered in <a href={resolve('/docs/system/')}>System tools</a>.</li>
	<li>Orphaned driver packages whose app or device is gone are handled separately in <a href={resolve('/docs/cleanup/')}>Cleanup → Leftover drivers</a>, with safety scoring and PnP removal.</li>
</ul>
