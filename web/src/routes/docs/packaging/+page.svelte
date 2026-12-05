<script>
	import Seo from '#lib/components/Seo.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { PACKAGING } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';
	import { release } from '#lib/stores/release.svelte.js';
</script>

<Seo
	title="Packaging and releases — KMP WinGet Docs"
	description={PACKAGING.description}
	path="/docs/packaging/"
/>

<p>
	Every merge to <code>main</code> is a release. The same workflow regenerates the changelog,
	builds the installers, publishes the GitHub release and updates the package channels. This
	page is the map for maintainers.
</p>

<h2 id="channels">Release channels</h2>
<table>
	<thead>
		<tr><th>Channel</th><th>Artifact</th><th>Updated by</th></tr>
	</thead>
	<tbody>
		<tr><td>GitHub Releases</td><td><code>.msi</code>, <code>.exe</code>, portable <code>.zip</code></td><td><code>release.yml</code></td></tr>
		<tr><td>WinGet</td><td><code>Trishiraj.KMPWinGet</code> manifest</td><td><code>publish-packages.yml</code></td></tr>
		<tr><td>Scoop</td><td><code>kmpwinget</code> in StarkDroid/scoop-bucket</td><td><code>publish-packages.yml</code></td></tr>
		<tr><td>Website</td><td>Static build of <code>web/</code></td><td><code>pages.yml</code></td></tr>
	</tbody>
</table>

<h2 id="releases">Cut a release</h2>
<ol>
	<li>Merge the change into <code>main</code>. The workflow derives the next version from the commit subjects, or you can dispatch it with an explicit bump type.</li>
	<li>It updates <code>composeApp/build.gradle.kts</code> and <code>BuildConfig.kt</code>, then commits the bump.</li>
	<li>Gradle builds the MSI, EXE and portable app image; the image is zipped.</li>
	<li><code>scripts/changelog.py</code> writes the changelog and the release notes include SHA-256 checksums.</li>
	<li>A GitHub release is created with all three assets.</li>
	<li>The package publishing job runs against the new tag.</li>
</ol>

<div class="callout">
	<Icon name="info" size={16} />
	<div>
		<strong>One changelog source</strong>
		<code>scripts/changelog.py</code> is the only generator. The PR preview, the release notes
		and the website's embedded <code>changelog.json</code> all use its output.
	</div>
</div>

<h2 id="winget">WinGet manifests</h2>
<p>
	The manifest lives in <code>packaging/winget/Trishiraj/KMPWinGet/</code> and points at the
	release MSI. Validate it locally before submitting:
</p>
<CodeBlock
	code={`winget validate --manifest packaging/winget/Trishiraj/KMPWinGet/${release.version}\nwinget install --manifest packaging/winget/Trishiraj/KMPWinGet/${release.version}`}
	label="PowerShell"
/>
<p>
	The publish job only updates the package once
	<code>microsoft/winget-pkgs</code> already contains the identifier. The first submission is a
	manual pull request reviewed by the WinGet team.
</p>
<p>
	Regenerate the manifests from a published release, including hashes:
</p>
<CodeBlock code={`python scripts/generate_package_manifests.py --version ${release.version}`} label="PowerShell" />

<h2 id="scoop">Scoop bucket</h2>
<p>
	The generated <code>packaging/scoop/kmpwinget.json</code> is committed to the separate
	<a href={SITE.scoopBucket} target="_blank" rel="noopener">StarkDroid/scoop-bucket</a>
	repository under <code>bucket/</code>. Scoop installs the portable ZIP, so no administrator
	rights are needed.
</p>

<h2 id="automation">Automation</h2>
<table>
	<thead>
		<tr><th>Workflow</th><th>Trigger</th><th>Responsibility</th></tr>
	</thead>
	<tbody>
		<tr><td><code>release.yml</code></td><td>Push to main, tags, manual dispatch</td><td>Version bump, build, changelog, GitHub release</td></tr>
		<tr><td><code>publish-packages.yml</code></td><td>Called by the release, release published, manual</td><td>WinGet and Scoop manifests</td></tr>
		<tr><td><code>pr-changelog.yml</code></td><td>Pull request updates</td><td>Regenerates the changelog block in the PR description</td></tr>
		<tr><td><code>pages.yml</code></td><td>Push to main touching <code>web/</code></td><td>Builds the SvelteKit site and deploys GitHub Pages</td></tr>
	</tbody>
</table>

<h2 id="secrets">Repository secrets</h2>
<table>
	<thead>
		<tr><th>Secret</th><th>Used for</th></tr>
	</thead>
	<tbody>
		<tr><td><code>WINGET_TOKEN</code></td><td>Forking and opening the WinGet manifest update PR</td></tr>
		<tr><td><code>SCOOP_TOKEN</code></td><td>Pushing the generated manifest to the Scoop bucket repository</td></tr>
	</tbody>
</table>
<p>
	If a token is missing, the related job skips with a warning instead of failing the whole
	release. The GitHub release is always independent of these secrets.
</p>

<h2 id="validation">Validation</h2>
<ul>
	<li>Confirm all three release assets exist and their checksums match the notes.</li>
	<li>Install the MSI on a clean VM and launch it without a separate JDK.</li>
	<li>Test <code>scoop install kmpwinget</code>, launch and uninstall.</li>
	<li>Check that the site deployed and that the version on the page matches the release.</li>
	<li>Wait for the WinGet catalog checks and the installer scan before announcing the release.</li>
</ul>

<div class="callout callout-warn">
	<Icon name="alert" size={16} />
	<div>
		<strong>Signing</strong>
		Release builds are not code-signed yet. Do not describe the installers as signed until a
		signing certificate is added to the workflow.
	</div>
</div>
