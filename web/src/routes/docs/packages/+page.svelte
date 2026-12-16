<script>
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import { PACKAGES } from '#lib/data/docs.js';
</script>

<Seo
	title="Packages and updates — KMP WinGet Docs"
	description={PACKAGES.description}
	path="/docs/packages/"
/>

<p>
	The Packages tab is the centre of the app. It combines three sources into one list, marks
	what has a newer version and runs the actual WinGet commands with their output visible.
</p>

<h2 id="overview">Overview</h2>
<p>Rows can come from three places:</p>
<ul>
	<li><strong>WinGet</strong> — packages that WinGet knows about by identifier.</li>
	<li><strong>Microsoft Store (msstore)</strong> — packages managed through the Store source.</li>
	<li><strong>Local</strong> — EXE and MSI programs discovered in the Windows registry (Add/Remove Programs).</li>
</ul>
<p>
	Every row shows the installed version, the available version when one exists, its source and
	the package identifier. Update badges only appear when the version comparator confirms the
	available version is strictly newer.
</p>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>This is not an app store</strong>
		KMP WinGet manages what is already installed. To discover and install new software, use
		<code>winget search</code> or the WinGet CLI directly.
	</div>
</div>

<p>
	App icons are resolved locally from the installed software itself — Add/Remove Programs
	entries, Start Menu shortcuts and package folders — so rows show real icons without sending
	anything to a server. Packages that register no icon anywhere fall back to a letter tile.
</p>

<h2 id="browse">Browse and sort</h2>
<p>
	The table is designed for density rather than cards. Click a column header to sort by name,
	version, source or update state; click again to reverse the order. Filters sit above the
	table and can be combined with the search field.
</p>
<ul>
	<li>Use the source filter to hide Store packages or focus on local registry entries.</li>
	<li>Select rows with the checkboxes to reveal the batch action bar.</li>
	<li>The update count in the tab underglow reflects the current filtered view.</li>
</ul>

<h2 id="search">Search and filter</h2>
<p>
	Search is debounced and matches the package name, identifier and publisher. It runs locally
	against the list already loaded, so typing stays instant even with hundreds of packages.
	Filters and sorting are applied to the same list, which keeps the “select all” behaviour
	predictable.
</p>

<h2 id="updates">Run updates</h2>
<p>
	The Updates tab loads progressively: WinGet and Store updates appear as soon as the package
	list arrives, then matches for local apps stream in behind a small progress indicator. Local
	matches are cached on disk for 12 hours, so later launches and refreshes are fast. A manual
	refresh always re-checks everything.
</p>
<ol>
	<li>Select a single package or several with the row checkboxes.</li>
	<li>Choose <strong>Update</strong> (or <strong>Update selected</strong>).</li>
	<li>The app builds a queue and processes it in the background.</li>
	<li>The live log drawer streams stdout and stderr for the current operation.</li>
	<li>When the queue finishes, the list refreshes and the result dialog reports what changed.</li>
</ol>

<p>Under the hood, the command includes the non-interactive safety flags:</p>

<CodeBlock
	code={'winget upgrade --id <PackageId> -e --disable-interactivity --accept-package-agreements --accept-source-agreements --silent'}
	label="Command shape"
/>

<p>
	Before an update is shown, the app prepares one concrete update method for each package:
	Scoop-managed installs prepare <code>scoop update</code>; exact WinGet and Store identities
	prepare a WinGet upgrade; confidently matched local packages prepare
	<code>winget install --id &lt;id&gt; --exact</code>; and unmatched local packages prepare the
	registered vendor installer, or an interactive WinGet install by name when no vendor installer
	exists. This preparation also checks the catalogue display name against the local product name,
	so an identifier that points to a different product variant is never executed — such a package
	uses its vendor installer instead.
</p>
<p>
	Clicking <strong>Update</strong> runs only the prepared method, with no extra source probing,
	validation or retry loop at click time. Every update is still verified afterwards against the
	installed version. Vendor installers sometimes exit successfully without changing anything; when
	the version did not move, the app reports an honest error naming the prepared method and the
	version still installed instead of claiming success.
</p>

<h2 id="local-apps">Local and non-WinGet apps</h2>
<p>
	Many desktop apps are installed by an EXE or MSI and never appear in the WinGet catalogue by
	their exact name. The registry scanner picks them up instantly and the catalogue resolver
	then tries a sanitized search:
</p>
<ul>
	<li>Strip vendor suffixes, architecture tags and version numbers from the display name.</li>
	<li>Search WinGet for candidate packages.</li>
	<li>Use <code>VersionComparator.isNewer</code> to decide whether an update really exists.</li>
	<li>Attach the matched identifier and the available version only on a confident match: the
		normalized names must be equivalent, so product variants (for example a cloud edition of a
		desktop app) are never silently substituted.</li>
</ul>
<p>
	Matches are deliberately strict. When no confident match exists, updates for that package go
	through the vendor installer registered for it instead of a guessed catalogue entry.
</p>

<h2 id="uninstall">Uninstall a package</h2>
<p>The uninstall pipeline depends on where the package came from:</p>
<ol>
	<li>For local/ARP packages, run the registered <code>QuietUninstallString</code> or <code>UninstallString</code>.</li>
	<li>If that is unavailable or fails, fall back to <code>winget uninstall --id</code>.</li>
	<li>Translate MsiExec <code>/I</code> verbs to <code>/X</code> and append <code>/qn /norestart</code> for unattended runs.</li>
	<li>If the package is still installed afterwards, retry interactively so you can drive the
		vendor wizard yourself.</li>
	<li>After a verified uninstall, optionally move matching app-data folders to the Recycle Bin.</li>
</ol>
<p>
	An uninstall only counts as successful once the package is verifiably gone from the installed
	list. Batch uninstalls are strictly sequential: each package — including any interactive
	uninstaller window it opens — finishes completely before the next one starts, so wizards
	never pile up and nothing is reported done early.
</p>

<p>
	The confirmation dialog has two opt-in options. <strong>Also remove app data</strong> shows a
	preview of matching folders and their size before you confirm. <strong>Force remove on
	failure</strong> is a separate checkbox for packages whose vendor uninstaller and WinGet both
	fail.
</p>

<div class="callout callout-danger">
	<Icon name="alert" size={16} />
	<div>
		<strong>Force remove is a last resort</strong>
		It deletes the Add/Remove Programs registry entry and moves the registered install folder
		to the Recycle Bin. Registry removal is not reversible. Protected paths are skipped, and
		machine-wide edits need administrator rights.
	</div>
</div>

<h2 id="logs">Read the live log</h2>
<p>
	Every install, upgrade and uninstall opens a log drawer that streams both output streams.
	The drawer is the fastest way to see a source error, a package agreement prompt or a failed
	installer exit code. Nothing is hidden behind a spinner.
</p>
<p>
	When an operation fails, copy the last lines of the log into a bug report. Include the package
	identifier, the installed and target versions, and your Windows build.
</p>
