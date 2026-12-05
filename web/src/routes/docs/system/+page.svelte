<script>
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { SYSTEM } from '#lib/data/docs.js';
</script>

<Seo title="System tools — KMP WinGet Docs" description={SYSTEM.description} path="/docs/system/" />

<p>
	The System tab is the “how is this machine doing?” view. It combines live telemetry, a
	per-drive storage breakdown and a short list of maintenance actions that normally require
	digging through Settings.
</p>

<h2 id="overview">The dashboard</h2>
<p>
	A single scrollable island holds the current CPU and memory load, network throughput, GPU
	utilisation, temperature where the hardware supports it, and every fixed drive with its free
	space. Values refresh on a short interval while the tab is visible.
</p>

<h2 id="telemetry">Live telemetry</h2>
<table>
	<thead>
		<tr><th>Metric</th><th>Source</th></tr>
	</thead>
	<tbody>
		<tr><td>CPU and memory</td><td>Win32 performance counters through JNA</td></tr>
		<tr><td>Network</td><td>IP Helper API interface statistics</td></tr>
		<tr><td>GPU utilisation</td><td>Windows GPU Engine PDH counters</td></tr>
		<tr><td>GPU temperature</td><td>Intel IGCL where available; otherwise reported as <code>N/A</code></td></tr>
		<tr><td>Storage</td><td><code>DriveInfo</code> for every fixed volume</td></tr>
	</tbody>
</table>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>No invented numbers</strong>
		Temperature is hardware-specific. When the GPU vendor does not expose it through a supported
		interface, the app shows <code>N/A</code> rather than a fabricated reading.
	</div>
</div>

<h2 id="storage">Storage</h2>
<p>
	Each drive row shows total capacity, used space and free space, with the system drive marked.
	A refresh button re-reads the volumes after you connect or remove a disk. Use this view to
	decide whether a cleanup scan is worth running before jumping to the Cleanup tab.
</p>

<h2 id="maintenance">Maintenance tools</h2>
<ul>
	<li><strong>Windows Disk Cleanup</strong> — launches the signed-in system tool directly.</li>
	<li><strong>WinGet health</strong> — checks the WinGet version and reports whether sources are reachable.</li>
	<li><strong>App update check</strong> — queries GitHub Releases when you ask it to.</li>
	<li><strong>Refresh inventory</strong> — re-runs the registry scan and package query.</li>
</ul>

<h2 id="limits">What it does not do</h2>
<ul>
	<li>It does not overclock, tune fans or change power plans.</li>
	<li>It does not install hardware monitoring drivers of its own.</li>
	<li>It does not keep a history or upload telemetry — readings are live and local only.</li>
	<li>It does not replace Task Manager for per-process inspection.</li>
</ul>
