<script>
	import { resolve, asset } from '$app/paths';
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import HeroWindow from '#lib/components/HeroWindow.svelte';
	import Gallery from '#lib/components/Gallery.svelte';
	import InstallTabs from '#lib/components/InstallTabs.svelte';
	import CodeBlock from '#lib/components/CodeBlock.svelte';
	import { reveal, spotlight } from '#lib/actions.js';
	import { downloadHref, release } from '#lib/stores/release.svelte.js';
	import { SITE, wingetCommand } from '#lib/data/site.js';
	import {
		comparisonCapabilities,
		comparisonTools,
		docsTeaser,
		faqs,
		features,
		metrics,
		networkCalls,
		quickLinks,
		showcase
	} from '#lib/data/content.js';

	const native = [
		{
			number: '01',
			icon: 'terminal',
			title: 'The real winget.exe',
			body: 'No reimplementation and no PowerShell detour. Operations run through the actual CLI with streamed stdout and stderr.'
		},
		{
			number: '02',
			icon: 'database',
			title: 'Win32 through JNA',
			body: 'Registry discovery, icon extraction, DWM title-bar theming and hardware counters call native Windows APIs directly.'
		},
		{
			number: '03',
			icon: 'chip',
			title: 'A small Rust helper',
			body: 'Windows Update Agent COM calls, elevated driver installs and drive-wide cleanup scans live in a focused native sidecar.'
		}
	];

	const comparisonMax = comparisonCapabilities.length;
	const comparisonScores = comparisonTools.map((tool) => ({
		...tool,
		score: comparisonCapabilities.reduce(
			(total, capability) => total + (capability.scores[tool.id] ?? 0),
			0
		)
	}));

	const formatScore = (value) => (Number.isInteger(value) ? String(value) : value.toFixed(1));

	const softwareSchema = $derived(
		JSON.stringify(
			{
				'@context': 'https://schema.org',
				'@type': 'SoftwareApplication',
				name: SITE.name,
				applicationCategory: 'UtilitiesApplication',
				operatingSystem: 'Windows 10, Windows 11',
				description: SITE.description,
				url: SITE.baseUrl,
				downloadUrl: SITE.latestRelease,
				softwareVersion: release.version,
				license: SITE.license,
				offers: { '@type': 'Offer', price: '0', priceCurrency: 'USD' },
				author: { '@type': 'Person', name: SITE.author, url: SITE.authorUrl }
			},
			null,
			2
		)
	);

	const faqSchema = JSON.stringify({
		'@context': 'https://schema.org',
		'@type': 'FAQPage',
		mainEntity: faqs.map((item) => ({
			'@type': 'Question',
			name: item.q,
			acceptedAnswer: { '@type': 'Answer', text: item.a }
		}))
	});
</script>

<Seo
	title="KMP WinGet Package Manager — WinGet, finally worth looking at"
	description={SITE.description}
	path="/"
/>

<svelte:head>
	{@html `<script type="application/ld+json">${softwareSchema}</script>`}
	{@html `<script type="application/ld+json">${faqSchema}</script>`}
</svelte:head>

<section class="hero" id="top">
	<div class="hero-grid-bg" aria-hidden="true"></div>

	<div class="container hero-grid">
		<div class="hero-copy">
			<div class="eyebrow" data-reveal use:reveal>
				<span class="pulse-dot" aria-hidden="true"></span>
				Free &amp; open source · Windows 10 &amp; 11
			</div>

			<h1 data-reveal use:reveal style="--reveal-delay: 60ms">
				WinGet, finally<br /><span class="gradient-text">worth looking at.</span>
			</h1>

			<p class="lede" data-reveal use:reveal style="--reveal-delay: 120ms">
				KMP WinGet Package Manager turns the Windows package manager into a fast, native
				desktop app. Update apps and drivers, reclaim disk space and watch your system — all
				from one calm, focused window.
			</p>

			<div class="hero-cta" data-reveal use:reveal style="--reveal-delay: 180ms">
				<a class="button button-primary" href={downloadHref('msi')} rel="noopener">
					<Icon name="download" size={17} />
					Download for Windows
				</a>
				<a class="button button-secondary" href={resolve('/docs/')}>
					<Icon name="book" size={17} />
					Explore the docs
				</a>
			</div>

			<div class="hero-meta" data-reveal use:reveal style="--reveal-delay: 240ms">
				<span>v{release.version}</span>
				<span class="dot-separator" aria-hidden="true"></span>
				<span>~101 MB</span>
				<span class="dot-separator" aria-hidden="true"></span>
				<span>No account</span>
				<span class="dot-separator" aria-hidden="true"></span>
				<span>No telemetry</span>
			</div>
		</div>

		<div data-reveal use:reveal style="--reveal-delay: 120ms">
			<HeroWindow />
		</div>
	</div>

	<div class="container" data-reveal use:reveal style="--reveal-delay: 220ms">
		<div class="marquee" aria-label="Core capabilities">
			<div class="marquee-track">
				{#each [0, 1] as half}
					<div class="marquee-set" aria-hidden={half === 1}>
						{#each [0, 1] as pass}
							<span class="marquee-pass" aria-hidden={pass === 1}>
								{#each showcase as item (item.label + '-' + pass)}
									<span class="source-chip">
										<Icon name={item.icon} size={13} />
										{item.label}
									</span>
								{/each}
							</span>
						{/each}
					</div>
				{/each}
			</div>
		</div>
	</div>
</section>

<section class="proof" aria-label="At a glance">
	<div class="container">
		<div class="metrics" data-reveal use:reveal>
			{#each metrics as metric (metric.label)}
				<div class="metric">
					<span class="metric-icon"><Icon name={metric.icon} size={15} /></span>
					<strong>{metric.value}</strong>
					<span>{metric.label}</span>
				</div>
			{/each}
		</div>
	</div>
</section>

<section class="section" id="features">
	<div class="container">
		<div class="section-head" data-reveal use:reveal>
			<span class="section-kicker">One window, zero friction</span>
			<h2>Everything WinGet does.<br />Plus everything it never showed you.</h2>
			<p>
				No more juggling Settings pages, PowerShell snippets and four different utilities.
				KMP WinGet gives the Windows package manager a proper home.
			</p>
		</div>

		<div class="bento">
			{#each features as feature, index (feature.id)}
				<article
					class="feature-card {feature.size}"
					data-reveal
					use:reveal
					use:spotlight
					style="--reveal-delay: {(index % 3) * 70}ms"
				>
					<div class="feature-top">
						<span class="feature-icon"><Icon name={feature.icon} size={20} /></span>
						<a class="feature-link" href={resolve(feature.href)} aria-label={`Read about ${feature.title}`}>
							<Icon name="arrow-up-right" size={16} />
						</a>
					</div>
					<span class="feature-kicker">{feature.kicker}</span>
					<h3>{feature.title}</h3>
					<p>{feature.body}</p>

					{#if feature.demo === 'updates'}
						<div class="update-demo" aria-hidden="true">
							<div class="demo-bar">
								<span class="demo-live"><i></i> 3 updates ready</span>
								<span class="demo-source">winget + local</span>
							</div>
							<div class="demo-row">
								<span class="demo-name">Git</span>
								<span class="demo-version">2.47.1 <Icon name="arrow-right" size={10} /> 2.48.0</span>
								<span class="demo-status">Queued</span>
							</div>
							<div class="demo-row">
								<span class="demo-name">Node.js</span>
								<span class="demo-version">22.11.0 <Icon name="arrow-right" size={10} /> 22.12.0</span>
								<span class="demo-status">Queued</span>
							</div>
							<div class="demo-row">
								<span class="demo-name">PowerToys</span>
								<span class="demo-version">0.86.0 <Icon name="arrow-right" size={10} /> 0.87.1</span>
								<span class="demo-status ready">Ready</span>
							</div>
						</div>
					{:else if feature.demo === 'safety'}
						<div class="safety-demo" aria-hidden="true">
							<span class="safety-path mono">%LOCALAPPDATA%\OldApp\Cache</span>
							<div class="safety-chips">
								<span class="safety-chip safe"><i></i>Safe <b>18</b></span>
								<span class="safety-chip recent"><i></i>Recent <b>6</b></span>
								<span class="safety-chip used"><i></i>In use <b>2</b></span>
							</div>
						</div>
					{:else if feature.id === 'dashboard'}
						<div class="spark" aria-hidden="true">
							{#each [38, 62, 44, 78, 56, 88, 70, 94, 64] as height}
								<span style="--h: {height}%"></span>
							{/each}
						</div>
					{/if}
				</article>
			{/each}
		</div>
	</div>
</section>

<section class="section native-section">
	<div class="container">
		<div class="native-head" data-reveal use:reveal>
			<div>
				<span class="section-kicker">Under the hood</span>
				<h2>Native all the way down.</h2>
			</div>
			<p>
				No Electron. No embedded browser. No PowerShell wrapper pretending to be an app.
				Just Kotlin, Compose and direct calls into the Windows APIs that already know your PC.
			</p>
		</div>

		<div class="native-grid">
			{#each native as item (item.number)}
				<article class="native-card" data-reveal use:reveal style="--reveal-delay: {Number(item.number) * 70}ms">
					<div class="native-top">
						<span class="native-number mono">{item.number}</span>
						<Icon name={item.icon} size={18} />
					</div>
					<h3>{item.title}</h3>
					<p>{item.body}</p>
				</article>
			{/each}
		</div>
	</div>
</section>

<section class="section section-tinted" id="screenshots">
	<div class="container">
		<div class="section-head" data-reveal use:reveal>
			<span class="section-kicker">Take a look</span>
			<h2>A calm interface for a messy job.</h2>
			<p>
				Switch themes, drill into drivers, scan for leftovers or check your machine — every
				screen keeps the same restrained, readable language.
			</p>
		</div>

		<Gallery />
	</div>
</section>

<section class="section compare-section" id="compare">
	<div class="container">
		<div class="compare-head" data-reveal use:reveal>
			<span class="section-kicker">How it compares</span>
			<h2>Four maintenance jobs.<br />One window.</h2>
			<p>
				Most Windows upkeep still means hopping between a package manager, Windows Update,
				a cleanup utility and Task Manager. KMP WinGet folds those workflows into one native
				app — and keeps the terminal optional.
			</p>
		</div>

		<div class="compare-grid">
			<div class="compare-copy" data-reveal use:reveal>
				<div class="compare-stats">
					<div class="compare-stat">
						<strong>4 → 1</strong>
						<span>Package manager, driver updater, cleanup tool and system monitor in one app.</span>
					</div>
					<div class="compare-stat">
						<strong>0</strong>
						<span>Terminal windows needed for the workflows this app covers.</span>
					</div>
					<div class="compare-stat">
						<strong>100%</strong>
						<span>Local processing. No account, no analytics, no cloud.</span>
					</div>
				</div>
				<p class="compare-note">
					The chart is a coverage map, not a performance benchmark. It counts the capabilities
					listed below that each workflow handles directly or partially.
				</p>
				<a class="text-link" href={resolve('/docs/')}>
					Read how the features work <Icon name="arrow-right" size={15} />
				</a>
			</div>

			<div
				class="compare-chart-panel"
				data-reveal
				use:reveal
				style="--reveal-delay: 90ms"
			>
				<div class="panel-head">
					<div>
						<strong>Workflow coverage</strong>
						<span>Scores from the capability map</span>
					</div>
					<span class="panel-count mono">{comparisonMax} checks</span>
				</div>

				<div class="chart-list" role="list">
					{#each comparisonScores as tool (tool.id)}
						<div
							class="chart-row"
							class:is-kmp={tool.accent}
							role="listitem"
							aria-label={`${tool.name}: ${formatScore(tool.score)} out of ${comparisonMax}`}
						>
							<div class="chart-label">
								<span>{tool.name}</span>
								<small>{tool.tagline}</small>
							</div>
							<div class="chart-track" aria-hidden="true">
								{#each comparisonCapabilities as capability (capability.label)}
									{@const value = capability.scores[tool.id] ?? 0}
									<span
										class="chart-segment"
										class:full={value === 1}
										class:partial={value === 0.5}
									></span>
								{/each}
							</div>
							<span class="chart-value">
								{formatScore(tool.score)}<small>/{comparisonMax}</small>
							</span>
						</div>
					{/each}
				</div>

				<div class="chart-axis" aria-hidden="true">
					<span>Each segment is one capability</span>
					<span>{comparisonMax} tracked workflows</span>
				</div>
			</div>
		</div>

		<div class="matrix-panel" data-reveal use:reveal style="--reveal-delay: 120ms">
			<div class="matrix-head">
				<div>
					<span class="matrix-kicker mono">Capability map</span>
					<h3>What is covered where</h3>
				</div>
				<div class="matrix-legend" aria-hidden="true">
					<span><i class="legend-full"></i>Direct</span>
					<span><i class="legend-partial"></i>Partial</span>
					<span><i class="legend-none"></i>Outside scope</span>
				</div>
			</div>

			<div class="matrix-scroll">
				<div class="matrix">
					<div class="matrix-row matrix-header">
						<span>Capability</span>
						{#each comparisonTools as tool (tool.id)}
							<span class:is-kmp={tool.accent}>{tool.short}</span>
						{/each}
					</div>

					{#each comparisonCapabilities as capability (capability.label)}
						<div class="matrix-row">
							<span class="cap">
								<strong>{capability.label}</strong>
								<small>{capability.hint}</small>
							</span>
							{#each comparisonTools as tool (tool.id)}
								{@const value = capability.scores[tool.id] ?? 0}
								<span
									class="matrix-cell"
									class:full={value === 1}
									class:partial={value === 0.5}
									data-tool={tool.short}
									role="img"
									aria-label={`${tool.name}: ${capability.label} — ${value === 1 ? 'covered' : value === 0.5 ? 'partial' : 'outside scope'}`}
								>
									{#if value === 1}
										<Icon name="check" size={13} />
									{:else if value === 0.5}
										<i class="partial-dot"></i>
									{:else}
										<i class="none-dash"></i>
									{/if}
								</span>
							{/each}
						</div>
					{/each}
				</div>
			</div>

			<p class="matrix-note">
				Qualitative comparison of the workflows this app targets, reviewed December 2026.
				Other products may add features; check their current documentation.
			</p>
		</div>
	</div>
</section>

<section class="section" id="docs">
	<div class="container docs-layout">
		<div class="docs-intro" data-reveal use:reveal>
			<span class="section-kicker">Documentation</span>
			<h2>The manual,<br />minus the fluff.</h2>
			<p>
				Every channel, every safety rule and every “why does it do that?” answered in plain
				language. The docs are part of this site, so they follow the same release.
			</p>

			<a class="button button-secondary" href={resolve('/docs/')}>
				Browse the documentation
				<Icon name="arrow-right" size={16} />
			</a>

			<div class="quickstart">
				<span class="quickstart-label">Try it in ten seconds</span>
				<CodeBlock code={wingetCommand} label="PowerShell" />
				<p>
					WinGet manifest in review? Use the
					<a href={resolve('/docs/installation/')}>installer</a> or
					<a href={resolve('/docs/installation/#scoop')}>Scoop</a>.
				</p>
			</div>
		</div>

		<div class="docs-cards">
			{#each docsTeaser as card, index (card.title)}
				<a
					class="docs-card"
					href={resolve(card.href)}
					data-reveal
					use:reveal
					use:spotlight
					style="--reveal-delay: {index * 70}ms"
				>
					<span class="docs-icon"><Icon name={card.icon} size={19} /></span>
					<span class="docs-kicker">{card.kicker}</span>
					<h3>{card.title}</h3>
					<p>{card.body}</p>
					<span class="docs-arrow"><Icon name="arrow-right" size={15} /></span>
				</a>
			{/each}

			<div class="docs-note" data-reveal use:reveal style="--reveal-delay: 280ms">
				<Icon name="info" size={16} />
				<p>
					Looking for the architecture, release process or manifest schemas? The
					<a href={resolve('/docs/packaging/')}>maintainer docs</a> are here too.
				</p>
			</div>
		</div>
	</div>
</section>

<section class="section" id="install">
	<div class="container">
		<div class="section-head" data-reveal use:reveal>
			<span class="section-kicker">Install in seconds</span>
			<h2>Pick your favourite way.</h2>
			<p>
				Windows 10 1809 or newer, 64-bit, and WinGet. No Java install, no runtime setup — the
				app ships with its own runtime.
			</p>
		</div>

		<div data-reveal use:reveal>
			<InstallTabs />
		</div>

		<div class="requirements" data-reveal use:reveal style="--reveal-delay: 80ms">
			{#each quickLinks as item (item.label)}
				<div class="requirement">
					<Icon name={item.icon} size={15} />
					<span>{item.label}</span>
				</div>
			{/each}
		</div>
	</div>
</section>

<section class="section split-section" aria-labelledby="privacy-title">
	<div class="container split-grid">
		<div class="split-copy" data-reveal use:reveal>
			<span class="section-kicker">Private by default</span>
			<h2 id="privacy-title">Your PC data stays on your PC.</h2>
			<p>
				KMP WinGet has no account system, analytics key or cloud dashboard. Package
				discovery, driver enumeration, cleanup scans and telemetry all run locally through
				Win32, JNA and a small native helper.
			</p>

			<ul class="check-list">
				<li><Icon name="check" size={14} /> No sign-in, tracking pixels or usage profiles.</li>
				<li><Icon name="check" size={14} /> Destructive actions are confirmed and reversible.</li>
				<li><Icon name="check" size={14} /> AGPL-3.0 source — audit every line.</li>
			</ul>

			<a class="text-link" href={resolve('/docs/safety/')}>
				Read the safety notes <Icon name="arrow-right" size={15} />
			</a>
		</div>

		<div class="network-panel" data-reveal use:reveal style="--reveal-delay: 90ms">
			<div class="network-head">
				<span class="mono">NETWORK ACCESS</span>
				<span class="network-count">3 lines</span>
			</div>
			{#each networkCalls as call (call.label)}
				<div class="network-row">
					<span class="network-icon"><Icon name={call.icon} size={16} /></span>
					<div>
						<strong>{call.label}</strong>
						<p>{call.detail}</p>
					</div>
				</div>
			{/each}
			<div class="network-foot">
				<Icon name="lock" size={14} />
				That is the whole list. No exceptions hidden in a settings page.
			</div>
		</div>
	</div>
</section>

<section class="section" id="faq">
	<div class="container faq-shell">
		<div class="faq-intro" data-reveal use:reveal>
			<span class="section-kicker">Good questions</span>
			<h2>Before you install.</h2>
			<p>Short answers to the things people ask most.</p>
			<a class="text-link" href={resolve('/docs/faq/')}>
				More questions <Icon name="arrow-right" size={15} />
			</a>
		</div>

		<div class="faq-list" data-reveal use:reveal style="--reveal-delay: 80ms">
			{#each faqs as faq, index (faq.q)}
				<details open={index === 0}>
					<summary>
						<span>{faq.q}</span>
						<span class="plus" aria-hidden="true"><Icon name="chevron-down" size={16} /></span>
					</summary>
					<p>{faq.a}</p>
				</details>
			{/each}
		</div>
	</div>
</section>

<section class="section cta-section">
	<div class="container">
		<div class="cta" data-reveal use:reveal>
			<div class="cta-grid" aria-hidden="true"></div>
			<div class="cta-glow" aria-hidden="true"></div>
			<img src={asset('assets/icon-180.png')} alt="" width="64" height="64" />
			<h2>Give WinGet the window it deserves.</h2>
			<p>Install in under a minute. Keep it forever, for free.</p>
			<div class="cta-actions">
				<a class="button button-primary" href={downloadHref('msi')} rel="noopener">
					<Icon name="download" size={17} />
					Download for Windows
				</a>
				<a class="button button-secondary" href={SITE.repo} target="_blank" rel="noopener">
					<Icon name="github" size={16} />
					Star on GitHub
				</a>
			</div>
			<p class="cta-fine">
				AGPL-3.0 · Windows 10 &amp; 11 · x64 · <a href={resolve('/docs/installation/')}>Install guide</a>
			</p>
		</div>
	</div>
</section>

<style>
	/* Hero ------------------------------------------------------------------ */

	.hero {
		position: relative;
		overflow: clip;
		padding-block: clamp(3rem, 6vw, 5.5rem) 1.5rem;
	}

	.hero-grid-bg {
		position: absolute;
		inset: -20% -10% auto;
		height: 120%;
		background-image:
			linear-gradient(var(--grid-line) 1px, transparent 1px),
			linear-gradient(90deg, var(--grid-line) 1px, transparent 1px);
		background-size: 56px 56px;
		mask-image: radial-gradient(ellipse 70% 60% at 60% 20%, #000 10%, transparent 75%);
		pointer-events: none;
	}

	.hero-grid {
		position: relative;
		display: grid;
		grid-template-columns: minmax(0, 1.02fr) minmax(0, 1fr);
		gap: clamp(2rem, 5vw, 4.5rem);
		align-items: center;
	}

	.hero-copy {
		position: relative;
		z-index: 1;
	}

	.hero-copy h1 {
		margin-top: 1.2rem;
		font-size: clamp(2.55rem, 5.2vw, 4.15rem);
		line-height: 1;
		letter-spacing: -0.048em;
	}

	.lede {
		max-width: 56ch;
		margin-top: 1.4rem;
		color: var(--text-muted);
		font-size: clamp(1rem, 1.35vw, 1.12rem);
	}

	.hero-cta {
		display: flex;
		flex-wrap: wrap;
		gap: 0.65rem;
		margin-top: 2rem;
	}

	.hero-meta {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 0.55rem;
		margin-top: 1.4rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.68rem;
		letter-spacing: 0.02em;
	}

	/* Marquee --------------------------------------------------------------- */

	.marquee {
		margin-top: clamp(2.5rem, 5vw, 3.8rem);
		overflow: hidden;
		padding-block: 0.25rem;
		mask-image: linear-gradient(90deg, transparent, #000 8%, #000 92%, transparent);
	}

	.marquee-track {
		display: flex;
		width: max-content;
		gap: 0.5rem;
		animation: marquee 38s linear infinite;
	}

	.marquee:hover .marquee-track {
		animation-play-state: paused;
	}

	.marquee-set {
		display: flex;
		gap: 0.5rem;
		padding-right: 0.5rem;
	}

	.marquee-pass {
		display: contents;
	}

	.source-chip {
		display: inline-flex;
		align-items: center;
		gap: 0.4rem;
		padding: 0.4rem 0.7rem;
		border: 1px solid var(--border);
		border-radius: 999px;
		background: var(--surface);
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.64rem;
		letter-spacing: 0.03em;
		white-space: nowrap;
	}

	.source-chip :global(svg) {
		color: var(--accent-strong);
		opacity: 0.8;
	}

	@keyframes marquee {
		to {
			transform: translateX(-50%);
		}
	}

	/* Metrics --------------------------------------------------------------- */

	.proof {
		padding-block: 1rem 0;
	}

	.metrics {
		display: grid;
		grid-template-columns: repeat(4, minmax(0, 1fr));
		border-block: 1px solid var(--border);
	}

	.metric {
		display: grid;
		grid-template-columns: auto 1fr;
		align-items: center;
		gap: 0.15rem 0.55rem;
		padding: 1.15rem 1.2rem;
		border-left: 1px solid var(--border);
	}

	.metric:first-child {
		border-left: 0;
		padding-left: 0;
	}

	.metric-icon {
		grid-row: span 2;
		display: grid;
		place-items: center;
		width: 34px;
		height: 34px;
		border: 1px solid var(--border);
		border-radius: 9px;
		background: var(--surface);
		color: var(--accent-strong);
	}

	.metric strong {
		color: var(--text);
		font-family: var(--font-display);
		font-size: 1.18rem;
		font-weight: 600;
		letter-spacing: -0.03em;
		line-height: 1.1;
	}

	.metric > span:last-child {
		color: var(--text-faint);
		font-size: 0.68rem;
	}

	/* Bento ----------------------------------------------------------------- */

	.bento {
		display: grid;
		grid-template-columns: repeat(12, minmax(0, 1fr));
		gap: 0.75rem;
	}

	.feature-card {
		position: relative;
		display: flex;
		flex-direction: column;
		gap: 0.45rem;
		min-width: 0;
		padding: 1.35rem;
		border: 1px solid var(--border);
		border-radius: var(--radius);
		background:
			linear-gradient(165deg, var(--surface) 0%, color-mix(in srgb, var(--bg-soft) 78%, transparent) 100%);
		overflow: hidden;
		transition:
			border-color 240ms var(--ease),
			transform 240ms var(--ease),
			box-shadow 240ms var(--ease);
	}

	.feature-card::before {
		content: '';
		position: absolute;
		inset: 0;
		z-index: 0;
		background: radial-gradient(
			320px circle at var(--spot-x, 50%) var(--spot-y, 0%),
			var(--accent-soft),
			transparent 68%
		);
		opacity: 0;
		transition: opacity 300ms var(--ease);
		pointer-events: none;
	}

	.feature-card.is-spotlit::before {
		opacity: 1;
	}

	.feature-card:hover {
		border-color: var(--accent-line);
		transform: translateY(-2px);
		box-shadow: var(--shadow-soft);
	}

	.feature-card > * {
		position: relative;
		z-index: 1;
	}

	.feature-card.wide {
		grid-column: span 7;
	}

	.feature-card.standard,
	.feature-card.cleanup {
		grid-column: span 5;
	}

	.feature-card.third {
		grid-column: span 4;
	}

	.feature-card.narrow {
		grid-column: span 3;
	}

	.feature-top {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 1rem;
		margin-bottom: 0.35rem;
	}

	.feature-icon {
		display: grid;
		place-items: center;
		width: 40px;
		height: 40px;
		border: 1px solid var(--accent-line);
		border-radius: 11px;
		background: var(--accent-soft);
		color: var(--accent-strong);
	}

	.feature-link {
		display: grid;
		place-items: center;
		width: 30px;
		height: 30px;
		border: 1px solid var(--border);
		border-radius: 999px;
		color: var(--text-faint);
		opacity: 0.55;
		transition:
			opacity 200ms var(--ease),
			color 200ms var(--ease),
			border-color 200ms var(--ease),
			transform 200ms var(--ease);
	}

	.feature-card:hover .feature-link {
		opacity: 1;
		color: var(--accent-strong);
		border-color: var(--accent-line);
		transform: translate(1px, -1px);
	}

	.feature-kicker {
		color: var(--accent-strong);
		font-family: var(--font-mono);
		font-size: 0.6rem;
		font-weight: 600;
		letter-spacing: 0.14em;
		text-transform: uppercase;
	}

	.feature-card h3 {
		color: var(--text);
		font-size: 1.03rem;
		letter-spacing: -0.02em;
	}

	.feature-card p {
		color: var(--text-muted);
		font-size: 0.8rem;
		line-height: 1.65;
	}

	/* Mini demos ------------------------------------------------------------ */

	.update-demo {
		margin-top: auto;
		padding-top: 0.8rem;
	}

	.update-demo {
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--code-bg);
		overflow: hidden;
	}

	.demo-bar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.45rem 0.65rem;
		border-bottom: 1px solid rgba(154, 204, 194, 0.1);
		color: #9dbab2;
		font-family: var(--font-mono);
		font-size: 0.58rem;
	}

	.demo-live {
		display: inline-flex;
		align-items: center;
		gap: 0.35rem;
	}

	.demo-live i {
		width: 5px;
		height: 5px;
		border-radius: 999px;
		background: #5eead4;
		box-shadow: 0 0 7px #5eead4;
	}

	.demo-source {
		color: #6d8c84;
	}

	.demo-row {
		display: grid;
		grid-template-columns: minmax(0, 1fr) auto auto;
		align-items: center;
		gap: 0.75rem;
		padding: 0.42rem 0.65rem;
		border-bottom: 1px solid rgba(154, 204, 194, 0.07);
		color: #cfe7e0;
		font-size: 0.66rem;
	}

	.demo-row:last-child {
		border-bottom: 0;
	}

	.demo-name {
		font-weight: 500;
	}

	.demo-version {
		display: inline-flex;
		align-items: center;
		gap: 0.25rem;
		color: #7f9d96;
		font-family: var(--font-mono);
		font-size: 0.56rem;
	}

	.demo-status {
		padding: 0.08rem 0.35rem;
		border: 1px solid rgba(154, 204, 194, 0.18);
		border-radius: 999px;
		color: #9dbab2;
		font-family: var(--font-mono);
		font-size: 0.5rem;
		letter-spacing: 0.04em;
		text-transform: uppercase;
	}

	.demo-status.ready {
		border-color: rgba(94, 234, 212, 0.35);
		background: rgba(94, 234, 212, 0.1);
		color: #5eead4;
	}

	.safety-demo {
		display: grid;
		gap: 0.55rem;
		margin-top: auto;
		padding-top: 0.9rem;
	}

	.safety-path {
		overflow: hidden;
		padding: 0.4rem 0.55rem;
		border: 1px dashed var(--border-strong);
		border-radius: 7px;
		color: var(--text-faint);
		font-size: 0.6rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.safety-chips {
		display: flex;
		flex-wrap: wrap;
		gap: 0.35rem;
	}

	.safety-chip {
		display: inline-flex;
		align-items: center;
		gap: 0.3rem;
		padding: 0.22rem 0.45rem;
		border: 1px solid var(--border);
		border-radius: 999px;
		font-size: 0.62rem;
	}

	.safety-chip i {
		width: 5px;
		height: 5px;
		border-radius: 999px;
		background: currentColor;
	}

	.safety-chip b {
		font-family: var(--font-mono);
		font-size: 0.58rem;
		font-weight: 600;
	}

	.safety-chip.safe {
		border-color: color-mix(in srgb, var(--ok) 30%, transparent);
		background: color-mix(in srgb, var(--ok) 8%, transparent);
		color: var(--ok);
	}

	.safety-chip.recent {
		border-color: color-mix(in srgb, var(--warn) 30%, transparent);
		background: color-mix(in srgb, var(--warn) 8%, transparent);
		color: var(--warn);
	}

	.safety-chip.used {
		border-color: color-mix(in srgb, var(--danger) 28%, transparent);
		background: color-mix(in srgb, var(--danger) 7%, transparent);
		color: var(--danger);
	}

	.spark {
		display: flex;
		align-items: flex-end;
		gap: 3px;
		height: 38px;
		margin-top: auto;
		padding-top: 1rem;
		opacity: 0.8;
	}

	.spark span {
		flex: 1;
		height: var(--h);
		border-radius: 2px 2px 0 0;
		background: linear-gradient(180deg, var(--accent), var(--accent-line));
	}

	/* Native ---------------------------------------------------------------- */

	.native-section {
		padding-top: 0;
	}

	.native-head {
		display: grid;
		grid-template-columns: minmax(0, 1fr) minmax(0, 0.85fr);
		gap: clamp(1.5rem, 5vw, 4rem);
		align-items: end;
		padding-block: clamp(2rem, 5vw, 3.5rem);
		border-top: 1px solid var(--border);
	}

	.native-head h2 {
		font-size: clamp(1.9rem, 4vw, 2.8rem);
	}

	.native-head p {
		max-width: 52ch;
		color: var(--text-muted);
		font-size: 0.9rem;
	}

	.native-grid {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 0.75rem;
	}

	.native-card {
		padding: 1.2rem;
		border: 1px solid var(--border);
		border-radius: var(--radius);
		background: var(--surface);
	}

	.native-top {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 1.4rem;
		color: var(--accent-strong);
	}

	.native-number {
		color: var(--text-faint);
		font-size: 0.62rem;
		letter-spacing: 0.12em;
	}

	.native-card h3 {
		font-size: 0.95rem;
	}

	.native-card p {
		margin-top: 0.35rem;
		color: var(--text-muted);
		font-size: 0.78rem;
	}

	/* Comparison ------------------------------------------------------------ */

	.compare-section {
		padding-top: 0;
	}

	.compare-head {
		max-width: 780px;
		margin-bottom: clamp(2rem, 4vw, 3rem);
	}

	.compare-head h2 {
		margin-top: 0.2rem;
		font-size: clamp(2rem, 4vw, 3rem);
	}

	.compare-head p {
		max-width: 62ch;
		margin-top: 1rem;
		color: var(--text-muted);
		font-size: 0.92rem;
	}

	.compare-grid {
		display: grid;
		grid-template-columns: minmax(0, 0.78fr) minmax(0, 1.22fr);
		gap: clamp(1.5rem, 4vw, 3rem);
		align-items: stretch;
	}

	.compare-copy {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: 1rem;
	}

	.compare-stats {
		display: grid;
		gap: 0.55rem;
		width: 100%;
	}

	.compare-stat {
		display: flex;
		align-items: center;
		gap: 0.9rem;
		padding: 0.8rem 0.95rem;
		border: 1px solid var(--border);
		border-radius: 12px;
		background: var(--surface);
	}

	.compare-stat strong {
		min-width: 3.6ch;
		color: var(--accent-strong);
		font-family: var(--font-display);
		font-size: 1.25rem;
		font-weight: 600;
		letter-spacing: -0.03em;
		white-space: nowrap;
	}

	.compare-stat span {
		color: var(--text-muted);
		font-size: 0.76rem;
		line-height: 1.5;
	}

	.compare-note {
		color: var(--text-faint);
		font-size: 0.7rem;
		line-height: 1.6;
	}

	.compare-chart-panel {
		display: flex;
		flex-direction: column;
		gap: 0.9rem;
		padding: clamp(1.1rem, 2.6vw, 1.6rem);
		border: 1px solid var(--border-strong);
		border-radius: var(--radius);
		background:
			radial-gradient(520px 240px at 100% 0%, var(--accent-soft), transparent 72%),
			var(--surface-solid);
		box-shadow: var(--shadow-soft);
	}

	.panel-head {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 1rem;
		padding-bottom: 0.85rem;
		border-bottom: 1px solid var(--border);
	}

	.panel-head strong {
		display: block;
		color: var(--text);
		font-size: 0.92rem;
	}

	.panel-head span {
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.6rem;
		letter-spacing: 0.08em;
		text-transform: uppercase;
	}

	.panel-count {
		white-space: nowrap;
	}

	.chart-list {
		display: grid;
		gap: 1rem;
	}

	.chart-row {
		display: grid;
		grid-template-columns: minmax(86px, 0.9fr) minmax(0, 2fr) 42px;
		align-items: center;
		gap: 0.7rem;
	}

	.chart-label {
		display: grid;
		gap: 0.05rem;
		min-width: 0;
	}

	.chart-label span {
		overflow: hidden;
		color: var(--text);
		font-size: 0.78rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.chart-label small {
		overflow: hidden;
		color: var(--text-faint);
		font-size: 0.6rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.chart-row.is-kmp .chart-label span {
		color: var(--accent-strong);
		font-weight: 600;
	}

	.chart-track {
		display: grid;
		grid-template-columns: repeat(7, minmax(0, 1fr));
		gap: 3px;
		height: 9px;
	}

	.chart-segment {
		border-radius: 999px;
		background: var(--surface-3);
		opacity: 0.45;
	}

	.chart-segment.full {
		background: var(--border-strong);
		opacity: 1;
	}

	.chart-segment.partial {
		background: color-mix(in srgb, var(--text-faint) 55%, var(--surface-3));
		opacity: 0.95;
	}

	.chart-row.is-kmp .chart-segment.full {
		background: var(--accent);
		box-shadow: 0 0 9px var(--accent-line);
	}

	.chart-row.is-kmp .chart-segment.partial {
		background: var(--accent-strong);
	}

	.chart-value {
		color: var(--text);
		font-family: var(--font-mono);
		font-size: 0.78rem;
		text-align: right;
		white-space: nowrap;
	}

	.chart-value small {
		color: var(--text-faint);
		font-size: 0.6rem;
	}

	.chart-axis {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding-top: 0.2rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.55rem;
		letter-spacing: 0.04em;
	}

	.matrix-panel {
		margin-top: clamp(1rem, 2.5vw, 1.6rem);
		padding: clamp(1.1rem, 2.6vw, 1.6rem);
		border: 1px solid var(--border);
		border-radius: var(--radius);
		background: var(--surface);
		backdrop-filter: blur(14px);
	}

	.matrix-head {
		display: flex;
		align-items: flex-end;
		justify-content: space-between;
		gap: 1rem;
		margin-bottom: 0.8rem;
	}

	.matrix-kicker {
		color: var(--accent-strong);
		font-size: 0.58rem;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.matrix-head h3 {
		margin-top: 0.15rem;
		color: var(--text);
		font-size: 1.05rem;
	}

	.matrix-legend {
		display: flex;
		flex-wrap: wrap;
		gap: 0.8rem;
		color: var(--text-faint);
		font-size: 0.62rem;
	}

	.matrix-legend span {
		display: inline-flex;
		align-items: center;
		gap: 0.35rem;
	}

	.matrix-legend i {
		width: 9px;
		height: 9px;
		border-radius: 3px;
		border: 1px solid var(--border);
		background: var(--surface-3);
	}

	.legend-full {
		border-color: var(--accent-line) !important;
		background: var(--accent) !important;
	}

	.legend-partial {
		border-color: var(--border-strong) !important;
		background: var(--text-faint) !important;
		opacity: 0.6;
	}

	.legend-none {
		opacity: 0.5;
	}

	.matrix-scroll {
		overflow-x: auto;
		scrollbar-width: thin;
	}

	.matrix {
		display: grid;
		min-width: 620px;
	}

	.matrix-row {
		display: grid;
		grid-template-columns: minmax(220px, 1.7fr) repeat(4, minmax(64px, 1fr));
		align-items: center;
		gap: 0.6rem;
		padding: 0.52rem 0.15rem;
		border-bottom: 1px solid var(--border);
	}

	.matrix-row:last-child {
		border-bottom: 0;
	}

	.matrix-header {
		padding-block: 0.3rem 0.5rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.55rem;
		letter-spacing: 0.1em;
		text-transform: uppercase;
	}

	.matrix-header span {
		text-align: center;
	}

	.matrix-header span:first-child {
		text-align: left;
	}

	.matrix-header span.is-kmp {
		color: var(--accent-strong);
	}

	.cap {
		display: grid;
		gap: 0.05rem;
	}

	.cap strong {
		color: var(--text);
		font-size: 0.77rem;
		font-weight: 500;
	}

	.cap small {
		color: var(--text-faint);
		font-size: 0.63rem;
	}

	.matrix-cell {
		display: grid;
		place-items: center;
		justify-self: center;
		width: 30px;
		height: 24px;
		border: 1px solid var(--border);
		border-radius: 7px;
		background: var(--surface-2);
		color: var(--text-faint);
	}

	.matrix-cell.full {
		border-color: var(--accent-line);
		background: var(--accent-soft);
		color: var(--accent-strong);
	}

	.matrix-cell.partial {
		border-color: var(--border-strong);
		background: color-mix(in srgb, var(--text-faint) 12%, transparent);
	}

	.partial-dot {
		width: 10px;
		height: 3px;
		border-radius: 999px;
		background: var(--text-muted);
	}

	.none-dash {
		width: 8px;
		height: 1px;
		background: var(--text-faint);
		opacity: 0.6;
	}

	.matrix-note {
		margin-top: 0.8rem;
		color: var(--text-faint);
		font-size: 0.66rem;
		line-height: 1.6;
	}

	/* Docs ------------------------------------------------------------------ */

	.docs-layout {
		display: grid;
		grid-template-columns: minmax(0, 0.85fr) minmax(0, 1.15fr);
		gap: clamp(2rem, 5vw, 4rem);
		align-items: start;
	}

	.docs-intro h2 {
		margin-top: 0.2rem;
		font-size: clamp(2rem, 4vw, 3rem);
	}

	.docs-intro > p {
		max-width: 44ch;
		margin-top: 1rem;
		color: var(--text-muted);
		font-size: 0.92rem;
	}

	.docs-intro > .button {
		margin-top: 1.4rem;
	}

	.quickstart {
		margin-top: 2rem;
		padding: 0.9rem;
		border: 1px solid var(--border);
		border-radius: var(--radius);
		background: var(--surface);
	}

	.quickstart-label {
		display: block;
		margin-bottom: 0.5rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.6rem;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.quickstart p {
		margin-top: 0.55rem;
		color: var(--text-faint);
		font-size: 0.7rem;
	}

	.quickstart a {
		color: var(--accent-strong);
		text-decoration: underline;
		text-underline-offset: 0.18em;
	}

	.docs-cards {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 0.7rem;
	}

	.docs-card {
		position: relative;
		display: flex;
		flex-direction: column;
		gap: 0.35rem;
		padding: 1.15rem;
		border: 1px solid var(--border);
		border-radius: var(--radius);
		background: var(--surface);
		overflow: hidden;
		transition:
			border-color 200ms var(--ease),
			transform 200ms var(--ease),
			background 200ms var(--ease);
	}

	.docs-card::before {
		content: '';
		position: absolute;
		inset: 0;
		background: radial-gradient(
			240px circle at var(--spot-x, 70%) var(--spot-y, 0%),
			var(--accent-soft),
			transparent 70%
		);
		opacity: 0;
		transition: opacity 260ms var(--ease);
	}

	.docs-card.is-spotlit::before {
		opacity: 1;
	}

	.docs-card > * {
		position: relative;
	}

	.docs-card:hover {
		border-color: var(--accent-line);
		transform: translateY(-2px);
	}

	.docs-icon {
		display: grid;
		place-items: center;
		width: 34px;
		height: 34px;
		margin-bottom: 0.4rem;
		border: 1px solid var(--border);
		border-radius: 9px;
		color: var(--accent-strong);
	}

	.docs-kicker {
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.55rem;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.docs-card h3 {
		font-size: 0.9rem;
	}

	.docs-card p {
		color: var(--text-muted);
		font-size: 0.72rem;
	}

	.docs-arrow {
		position: absolute;
		top: 1.1rem;
		right: 1.1rem;
		color: var(--text-faint);
		opacity: 0;
		transform: translateX(-3px);
		transition:
			opacity 200ms var(--ease),
			transform 200ms var(--ease),
			color 200ms var(--ease);
	}

	.docs-card:hover .docs-arrow {
		opacity: 1;
		transform: none;
		color: var(--accent-strong);
	}

	.docs-note {
		grid-column: 1 / -1;
		display: flex;
		gap: 0.6rem;
		padding: 0.75rem 0.9rem;
		border: 1px dashed var(--border-strong);
		border-radius: 12px;
		color: var(--text-faint);
		font-size: 0.72rem;
	}

	.docs-note :global(svg) {
		flex: none;
		margin-top: 0.15rem;
		color: var(--accent-strong);
	}

	.docs-note a {
		color: var(--text-muted);
		text-decoration: underline;
		text-underline-offset: 0.18em;
	}

	/* Requirements ---------------------------------------------------------- */

	.requirements {
		display: grid;
		grid-template-columns: repeat(4, minmax(0, 1fr));
		gap: 0.6rem;
		margin-top: 1rem;
	}

	.requirement {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		padding: 0.65rem 0.8rem;
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--surface);
		color: var(--text-muted);
		font-size: 0.72rem;
	}

	.requirement :global(svg) {
		flex: none;
		color: var(--accent-strong);
	}

	/* Privacy --------------------------------------------------------------- */

	.split-section {
		background: var(--bg-soft);
		border-block: 1px solid var(--border);
	}

	.split-grid {
		display: grid;
		grid-template-columns: minmax(0, 1fr) minmax(0, 0.95fr);
		gap: clamp(2rem, 6vw, 5rem);
		align-items: center;
	}

	.split-copy h2 {
		font-size: clamp(2rem, 4vw, 3rem);
	}

	.split-copy > p {
		max-width: 50ch;
		margin-top: 1rem;
		color: var(--text-muted);
		font-size: 0.92rem;
	}

	.check-list {
		display: grid;
		gap: 0.55rem;
		margin-block: 1.4rem;
	}

	.check-list li {
		display: flex;
		align-items: flex-start;
		gap: 0.5rem;
		color: var(--text-muted);
		font-size: 0.82rem;
	}

	.check-list :global(svg) {
		flex: none;
		margin-top: 0.22rem;
		color: var(--ok);
	}

	.network-panel {
		overflow: hidden;
		border: 1px solid var(--border-strong);
		border-radius: var(--radius);
		background: var(--surface-solid);
		box-shadow: var(--shadow-soft);
	}

	.network-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0.7rem 0.95rem;
		border-bottom: 1px solid var(--border);
		background: var(--surface-2);
		color: var(--text-faint);
		font-size: 0.58rem;
		letter-spacing: 0.12em;
	}

	.network-count {
		font-family: var(--font-mono);
	}

	.network-row {
		display: flex;
		gap: 0.7rem;
		padding: 0.85rem 0.95rem;
		border-bottom: 1px solid var(--border);
	}

	.network-icon {
		display: grid;
		place-items: center;
		width: 32px;
		height: 32px;
		flex: none;
		border: 1px solid var(--border);
		border-radius: 9px;
		background: var(--surface-2);
		color: var(--accent-strong);
	}

	.network-row strong {
		color: var(--text);
		font-size: 0.78rem;
		font-weight: 600;
	}

	.network-row p {
		margin-top: 0.1rem;
		color: var(--text-faint);
		font-size: 0.7rem;
		line-height: 1.55;
	}

	.network-foot {
		display: flex;
		align-items: center;
		gap: 0.45rem;
		padding: 0.7rem 0.95rem;
		background: var(--accent-soft);
		color: var(--accent-strong);
		font-size: 0.68rem;
	}

	/* FAQ ------------------------------------------------------------------- */

	.faq-shell {
		display: grid;
		grid-template-columns: minmax(0, 0.7fr) minmax(0, 1.3fr);
		gap: clamp(2rem, 6vw, 5rem);
		align-items: start;
	}

	.faq-intro {
		position: sticky;
		top: calc(var(--header-height) + 2rem);
	}

	.faq-intro h2 {
		font-size: clamp(2rem, 4vw, 3rem);
	}

	.faq-intro p {
		max-width: 34ch;
		margin-top: 0.8rem;
		color: var(--text-muted);
		font-size: 0.9rem;
	}

	.faq-intro .text-link {
		margin-top: 1.2rem;
	}

	.faq-list {
		display: grid;
		gap: 0.5rem;
	}

	.faq-list details {
		border: 1px solid var(--border);
		border-radius: 12px;
		background: var(--surface);
		transition:
			border-color 200ms var(--ease),
			background 200ms var(--ease);
	}

	.faq-list details[open] {
		border-color: var(--border-strong);
		background: var(--surface-2);
	}

	.faq-list summary {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.9rem 1rem;
		color: var(--text);
		font-size: 0.86rem;
		font-weight: 500;
		cursor: pointer;
		list-style: none;
	}

	.faq-list summary::-webkit-details-marker {
		display: none;
	}

	.plus {
		display: grid;
		place-items: center;
		width: 24px;
		height: 24px;
		flex: none;
		border: 1px solid var(--border);
		border-radius: 999px;
		color: var(--text-faint);
		transition:
			transform 220ms var(--ease),
			color 220ms var(--ease),
			border-color 220ms var(--ease);
	}

	details[open] .plus {
		transform: rotate(180deg);
		color: var(--accent-strong);
		border-color: var(--accent-line);
	}

	.faq-list details p {
		padding: 0 1rem 1rem;
		color: var(--text-muted);
		font-size: 0.8rem;
		line-height: 1.7;
	}

	/* CTA ------------------------------------------------------------------- */

	.cta-section {
		padding-top: 0;
	}

	.cta {
		position: relative;
		overflow: hidden;
		display: grid;
		justify-items: center;
		gap: 0.8rem;
		padding: clamp(2.5rem, 6vw, 4.5rem) 1.5rem;
		border: 1px solid var(--border-strong);
		border-radius: var(--radius-lg);
		background:
			radial-gradient(600px 300px at 50% 0%, var(--accent-soft), transparent 70%),
			var(--surface-solid);
		text-align: center;
		box-shadow: var(--shadow);
	}

	.cta-grid {
		position: absolute;
		inset: 0;
		background-image:
			linear-gradient(var(--grid-line) 1px, transparent 1px),
			linear-gradient(90deg, var(--grid-line) 1px, transparent 1px);
		background-size: 40px 40px;
		mask-image: radial-gradient(ellipse 70% 80% at 50% 40%, #000, transparent 75%);
	}

	.cta-glow {
		position: absolute;
		top: -40%;
		width: 60%;
		height: 80%;
		border-radius: 50%;
		background: var(--accent-soft);
		filter: blur(60px);
	}

	.cta > *:not(.cta-grid, .cta-glow) {
		position: relative;
	}

	.cta img {
		border-radius: 16px;
		box-shadow: var(--shadow-soft);
	}

	.cta h2 {
		max-width: 18ch;
		font-size: clamp(1.9rem, 4.4vw, 3rem);
	}

	.cta > p {
		color: var(--text-muted);
		font-size: 0.95rem;
	}

	.cta-actions {
		display: flex;
		flex-wrap: wrap;
		justify-content: center;
		gap: 0.6rem;
		margin-top: 0.5rem;
	}

	.cta-fine {
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.62rem;
		letter-spacing: 0.03em;
	}

	.cta-fine a {
		color: var(--text-muted);
		text-decoration: underline;
		text-underline-offset: 0.2em;
	}

	/* Responsive ------------------------------------------------------------ */

	@media (max-width: 1080px) {
		.hero-grid {
			grid-template-columns: 1fr;
			gap: 2rem;
		}

		.hero-copy {
			max-width: 760px;
		}

		.hero-copy h1 {
			font-size: clamp(2.55rem, 7.2vw, 3.9rem);
		}

		.feature-card.narrow {
			grid-column: span 4;
		}
	}

	@media (max-width: 960px) {
		.metrics {
			grid-template-columns: repeat(2, minmax(0, 1fr));
		}

		.metric:nth-child(3) {
			border-left: 0;
			padding-left: 0;
		}

		.metric:nth-child(n + 3) {
			border-top: 1px solid var(--border);
		}

		.bento {
			grid-template-columns: repeat(6, minmax(0, 1fr));
		}

		.feature-card.wide,
		.feature-card.standard,
		.feature-card.cleanup {
			grid-column: span 6;
		}

		.feature-card.third,
		.feature-card.narrow {
			grid-column: span 3;
		}

		.native-grid {
			grid-template-columns: 1fr;
		}

		.native-head {
			grid-template-columns: 1fr;
			gap: 1rem;
			align-items: start;
		}

		.docs-layout,
		.split-grid {
			grid-template-columns: 1fr;
		}

		.compare-grid {
			grid-template-columns: 1fr;
		}

		.compare-chart-panel {
			order: -1;
		}

		.faq-shell {
			grid-template-columns: 1fr;
		}

		.faq-intro {
			position: static;
		}

		.requirements {
			grid-template-columns: repeat(2, minmax(0, 1fr));
		}
	}

	@media (max-width: 720px) {
		.bento {
			grid-template-columns: repeat(12, minmax(0, 1fr));
		}

		.feature-card.wide,
		.feature-card.standard,
		.feature-card.cleanup,
		.feature-card.third,
		.feature-card.narrow {
			grid-column: span 12;
		}

		.docs-cards {
			grid-template-columns: 1fr;
		}

		.matrix-head {
			flex-direction: column;
			align-items: flex-start;
			gap: 0.6rem;
		}

		.matrix-legend {
			gap: 0.6rem;
		}

		.hero-cta .button {
			flex: 1 1 auto;
		}
	}

	@media (max-width: 640px) {
		.matrix {
			min-width: 0;
		}

		.matrix-header {
			display: none;
		}

		.matrix-row {
			grid-template-columns: repeat(4, minmax(0, 1fr));
			gap: 0.4rem;
			padding: 0.8rem 0.1rem;
		}

		.cap {
			grid-column: 1 / -1;
		}

		.matrix-cell {
			justify-self: stretch;
			width: 100%;
			height: 42px;
			gap: 0.15rem;
			padding-block: 0.25rem;
		}

		.matrix-cell::after {
			content: attr(data-tool);
			color: var(--text-faint);
			font-family: var(--font-mono);
			font-size: 0.48rem;
			letter-spacing: 0.05em;
			text-transform: uppercase;
		}

		.matrix-cell.full::after {
			color: var(--accent-strong);
			opacity: 0.8;
		}
	}

	@media (max-width: 560px) {
		.hero {
			padding-top: 2rem;
		}

		.hero-meta .dot-separator {
			display: none;
		}

		.metrics {
			grid-template-columns: 1fr;
		}

		.metric {
			border-left: 0;
			padding-left: 0;
		}

		.metric + .metric {
			border-top: 1px solid var(--border);
		}

		.requirements {
			grid-template-columns: 1fr;
		}

		.chart-row {
			grid-template-columns: minmax(0, 1fr) auto;
			row-gap: 0.35rem;
		}

		.chart-label {
			grid-column: 1;
			grid-row: 1;
		}

		.chart-value {
			grid-column: 2;
			grid-row: 1;
		}

		.chart-track {
			grid-column: 1 / -1;
			grid-row: 2;
		}

		.chart-axis span:last-child {
			display: none;
		}

		.compare-stat {
			align-items: flex-start;
		}

		.cta {
			padding-inline: 1rem;
		}
	}
</style>
