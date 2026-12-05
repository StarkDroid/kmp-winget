<script>
	import { resolve } from '$app/paths';
	import Seo from '#lib/components/Seo.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { BUILDING } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';
</script>

<Seo title="Build from source — KMP WinGet Docs" description={BUILDING.description} path="/docs/building/" />

<p>
	The whole project builds on Windows with Gradle. The Kotlin app, the Rust helper and this
	website are separate builds; you only need the pieces you intend to change.
</p>

<h2 id="requirements">Toolchain</h2>
<table>
	<thead>
		<tr><th>Tool</th><th>Version / notes</th></tr>
	</thead>
	<tbody>
		<tr><td>JDK</td><td>17 or newer</td></tr>
		<tr><td>Gradle</td><td>Use the wrapper (<code>gradlew</code>), 9.3.1</td></tr>
		<tr><td>Kotlin</td><td>2.4.21 (managed by the build)</td></tr>
		<tr><td>Rust</td><td>Stable with a Windows linker</td></tr>
		<tr><td>MSVC</td><td>Visual Studio Build Tools, or the GNU toolchain below</td></tr>
		<tr><td>Node.js</td><td>22.17+ for the documentation site</td></tr>
	</tbody>
</table>
<p>
	Without Visual Studio Build Tools, use the GNU Rust toolchain and MinGW. Pass the toolchain
	to Gradle so the helper is compiled with it:
</p>
<CodeBlock code={'./gradlew run -PrustToolchain=stable-x86_64-pc-windows-gnu'} label="PowerShell" />

<h2 id="run">Run locally</h2>
<CodeBlock
	code={'git clone https://github.com/StarkDroid/kmp-winget\ncd kmp-winget\n\n# Desktop app\n./gradlew run\n\n# Documentation site\ncd web\nnpm install\nnpm run dev'}
	label="PowerShell"
/>
<p>
	The app starts from <code>main.kt</code>. The helper binary is built by Gradle and copied into
	the app resources under <code>bin</code>. If you run the app without building the helper, the
	cleanup and driver features fall back or report that the helper is unavailable.
</p>

<h2 id="package">Build installers</h2>
<CodeBlock
	code={'# .msi and .exe\n./gradlew packageDistributionForCurrentOS\n\n# portable app image\n./gradlew createDistributable'}
	label="PowerShell"
/>
<p>
	Outputs land under <code>composeApp/build/compose/binaries/main/</code>. Release builds also
	create the portable ZIP from the app image and attach SHA-256 checksums.
</p>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>Packaging flags</strong>
		Keep <code>includeAllModules = false</code> and the explicit jlink module list current. Re-run
		<code>suggestModules</code> after adding a library. The packaged launcher keeps
		<code>-Xms64m</code>, <code>-Xmx768m</code>, G1GC and UTF-8 file encoding.
	</div>
</div>

<h2 id="structure">Project structure</h2>
<table>
	<thead>
		<tr><th>Path</th><th>What lives there</th></tr>
	</thead>
	<tbody>
		<tr><td><code>composeApp/src/desktopMain/kotlin/…</code></td><td>Compose UI, view model, domain, data and platform code</td></tr>
		<tr><td><code>tools/kmpwinget-helper</code></td><td>Rust sidecar: WUA COM, elevation and drive-wide cleanup</td></tr>
		<tr><td><code>packaging/winget</code></td><td>WinGet manifests</td></tr>
		<tr><td><code>packaging/scoop</code></td><td>Scoop manifest</td></tr>
		<tr><td><code>web</code></td><td>SvelteKit documentation and landing page</td></tr>
		<tr><td><code>scripts</code></td><td>Changelog and package manifest generators</td></tr>
	</tbody>
</table>

<h2 id="checks">Checks before a PR</h2>
<ul>
	<li>Run <code>./gradlew build</code> and fix every warning you introduced.</li>
	<li>Run <code>npm run build</code> in <code>web</code> when the site changed, and check the prerendered output for broken links.</li>
	<li>Test the desktop app at 720×560, 960×800 and 1920×1080 to confirm scaling and no overflow.</li>
	<li>Keep destructive paths behind explicit confirmation and the Recycle Bin.</li>
	<li>Use signed commits and conventional commit subjects.</li>
</ul>

<p>
	The full contribution and release process is in
	<a href={SITE.publishing} target="_blank" rel="noopener">PUBLISHING.md</a>; the
	<a href={resolve('/docs/packaging/')}>packaging page</a> covers the automated channels.
</p>
