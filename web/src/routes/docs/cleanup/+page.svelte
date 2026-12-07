<script>
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { CLEANUP } from '#lib/data/docs.js';
</script>

<Seo title="Cleanup — KMP WinGet Docs" description={CLEANUP.description} path="/docs/cleanup/" />

<p>
	Cleanup finds space that uninstalled programs left behind: leftover app data, empty folder
	chains and broken registry references. It is deliberately conservative: every candidate is
	scored, nothing is preselected, and file items go to the Recycle Bin instead of being deleted
	outright.
</p>

<h2 id="modes">Three scan modes</h2>
<h3>Leftover app data</h3>
<p>
	Compares app-data roots against the names and publishers of the software you still have
	installed. The scanner looks only at immediate children of:
</p>
<ul>
	<li><code>%LOCALAPPDATA%</code>, <code>%APPDATA%</code> and <code>%LOCALAPPDATA%Low%</code></li>
	<li><code>%PROGRAMDATA%</code></li>
	<li>Documents and Saved Games</li>
</ul>
<p>
	Shared folders, caches, reparse points and system-attributed entries are skipped. Matching
	happens on normalized folder names with a conservative prefix rule, never on the publisher
	alone.
</p>

<h3>Empty folders</h3>
<p>
	Walks the drive you select and reports folder chains that contain no files. Protected system
	trees are never entered, and the traversal is depth- and entry-capped so a huge drive cannot
	hang the scan.
</p>

<h3>Registry cleaning</h3>
<p>
	Checks a small set of well-known registry roots for references to files that no longer exist:
</p>
<ul>
	<li><strong>Uninstall entries</strong> whose uninstaller executable and install folder are gone.</li>
	<li><strong>Startup commands</strong> in the Run keys that point to missing executables.</li>
	<li><strong>Shared DLL tracking</strong> entries for files that no longer exist.</li>
	<li><strong>MuiCache</strong> entries left behind by long-removed applications.</li>
	<li><strong>App Paths</strong> shortcuts whose target executable is missing.</li>
</ul>
<p>
	Unlike file cleanup, registry entries cannot go to the Recycle Bin. Before anything is
	removed, the entry is exported to a <code>.reg</code> backup under
	<code>%LOCALAPPDATA%\KMPWinGet\registry-backups</code>. Double-click a backup file to restore
	the entry later. Machine-wide entries may require administrator rights; the result report
	shows which items could not be removed.
</p>

<h2 id="scan">Run a scan</h2>
<ol>
	<li>Open the <strong>Cleanup</strong> tab.</li>
	<li>Pick a mode and, for empty folders, the drive to walk.</li>
	<li>Press <strong>Scan</strong>. Progress streams in with a percentage; press cancel at any time.</li>
	<li>Review the results table. Each row shows its path, size, category and safety tag.</li>
</ol>
<p>
	Scans run off the UI thread with cancellation checks between directories. The native Rust
	helper handles drive-wide work and streams NDJSON events back to the app; a slower in-process
	scanner exists only as a development fallback when the helper binary is missing.
</p>

<h2 id="safety">Safety scores</h2>
<p>Each candidate is tagged before you can select it:</p>
<table>
	<thead>
		<tr><th>Tag</th><th>Meaning</th></tr>
	</thead>
	<tbody>
		<tr><td><strong>Safe</strong></td><td>Old and unused: past the category threshold and not referenced by a running process.</td></tr>
		<tr><td><strong>Recently used</strong></td><td>Modified inside the threshold window. Still selectable, but check it first.</td></tr>
		<tr><td><strong>In use</strong></td><td>A running process references a path inside the item. Leave it alone.</td></tr>
	</tbody>
</table>
<p>
	Thresholds are per category: 7 days for temp data, 30 days for empty folders and 90 days for
	app data. The tag uses the newest modification timestamp inside the item; last-access time is
	ignored because Windows often disables it and traversal itself can update it.
</p>

<h2 id="selection">Select and remove</h2>
<ul>
	<li>The tag chips filter the visible list. Clicking the active tag again clears the filter.</li>
	<li>Select rows individually, with <strong>Select all</strong>, or with <strong>Select safe</strong>.</li>
	<li>Selection, select-all and select-safe operate only on the currently visible rows.</li>
	<li>Changing the mode or drive clears the tag filter so the list cannot mislead you.</li>
</ul>
<p>
	The confirmation dialog lists exactly what will move and how large it is. On confirm, items are
	moved to the Recycle Bin through the shell API and a result report shows what succeeded and
	what was skipped.
</p>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>Recoverable on purpose</strong>
		Nothing is deleted permanently. File items can be restored from the Recycle Bin, and
		registry entries from their <code>.reg</code> backups.
	</div>
</div>

<h2 id="protected">Protected paths</h2>
<p>
	The scanner refuses any path containing protected segments such as <code>Windows</code>,
	<code>System32</code>, <code>WinSxS</code>, <code>DriverStore</code>, <code>$Recycle.Bin</code>
	and known package caches. Symbolic links and reparse points are never followed, so a junction
	cannot trick the scanner into walking outside the intended tree.
</p>

<h2 id="results">After the cleanup</h2>
<p>
	Space is reclaimed when the Recycle Bin is emptied. If a program starts behaving oddly after a
	cleanup, restore its app-data folder from the Recycle Bin before doing anything else. When in
	doubt, keep the folder — the safety score is a guide, not a guarantee.
</p>
