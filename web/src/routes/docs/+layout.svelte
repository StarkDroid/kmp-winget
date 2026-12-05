<script>
	import { resolve } from '$app/paths';
	import { page } from '$app/state';
	import { tick } from 'svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { DOC_GROUPS, docsEntryForPath, docsNeighbours } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';
	import { release } from '#lib/stores/release.svelte.js';

	let { children } = $props();

	const base = import.meta.env.BASE_URL.replace(/\/$/, '');

	let query = $state('');
	let activeSection = $state('');
	let mobileNav = $state();

	const pathname = $derived(page.url.pathname.startsWith(base) ? page.url.pathname.slice(base.length) || '/' : page.url.pathname);
	const entry = $derived(docsEntryForPath(pathname));
	const group = $derived(entry ? DOC_GROUPS.find((item) => item.pages.includes(entry)) : null);
	const neighbours = $derived(entry ? docsNeighbours(entry.slug) : { previous: null, next: null });
	const filteredGroups = $derived(
		DOC_GROUPS.map((item) => ({
			...item,
			pages: item.pages.filter((doc) => {
				const value = query.trim().toLowerCase();
				if (!value) return true;
				return `${doc.title} ${doc.description} ${doc.short}`.toLowerCase().includes(value);
			})
		})).filter((item) => item.pages.length)
	);

	const editPath = $derived(
		entry
			? entry.slug === '/docs/'
				? 'web/src/routes/docs/+page.svelte'
				: `web/src/routes${entry.slug}+page.svelte`
			: 'web/src/routes/docs/+page.svelte'
	);

	$effect(() => {
		const current = entry;
		if (!current) return;

		activeSection = current.sections[0]?.id ?? '';
		let observer;

		tick().then(() => {
			const headings = current.sections
				.map((section) => document.getElementById(section.id))
				.filter(Boolean);
			if (!headings.length) return;
			observer = new IntersectionObserver(
				(entries) => {
					const visible = entries
						.filter((item) => item.isIntersecting)
						.sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top);
					if (visible[0]) activeSection = visible[0].target.id;
				},
				{ rootMargin: '-15% 0px -70% 0px', threshold: 0 }
			);
			headings.forEach((heading) => observer.observe(heading));
		});

		return () => observer?.disconnect();
	});

	function closeMobileNav() {
		mobileNav?.removeAttribute('open');
	}
</script>

<div class="docs-wrap">
	<div class="container docs-grid">
		<aside class="docs-sidebar" aria-label="Documentation navigation">
			<div class="sidebar-brand">
				<div>
					<span class="sidebar-kicker">KMP WinGet</span>
					<strong>Documentation</strong>
				</div>
				<span class="sidebar-version mono">v{release.version}</span>
			</div>

			<label class="docs-search">
				<Icon name="search" size={14} />
				<input bind:value={query} type="search" placeholder="Filter docs…" autocomplete="off" />
			</label>

			<nav class="sidebar-nav">
				{#each filteredGroups as section (section.title)}
					<div class="sidebar-group">
						<div class="sidebar-group-label">{section.title}</div>
						{#each section.pages as doc (doc.slug)}
							<a
								href={resolve(doc.slug)}
								class:active={doc.slug === entry?.slug}
								aria-current={doc.slug === entry?.slug ? 'page' : undefined}
							>
								<Icon name={doc.icon} size={14} />
								<span>{doc.short}</span>
							</a>
						{/each}
					</div>
				{/each}
				{#if !filteredGroups.length}
					<p class="sidebar-empty">No pages match “{query.trim()}”.</p>
				{/if}
			</nav>

			<div class="sidebar-foot">
				<a href={SITE.repo} target="_blank" rel="noopener">
					<Icon name="github" size={14} /> Source and issues
				</a>
				<a href={resolve('/docs/installation/')}>
					<Icon name="download" size={14} /> Install the app
				</a>
			</div>
		</aside>

		<article class="docs-main">
			<details class="mobile-docs-nav" bind:this={mobileNav}>
				<summary>
					<span><Icon name="menu" size={15} /> Browse documentation</span>
					<Icon name="chevron-down" size={16} />
				</summary>
				<nav>
					{#each DOC_GROUPS as section (section.title)}
						<div class="mobile-group-label">{section.title}</div>
						{#each section.pages as doc (doc.slug)}
							<a
								href={resolve(doc.slug)}
								class:active={doc.slug === entry?.slug}
								onclick={closeMobileNav}
							>
								<Icon name={doc.icon} size={14} /> {doc.title}
							</a>
						{/each}
					{/each}
				</nav>
			</details>

			{#if entry}
				<header class="docs-header">
					<div class="breadcrumb">
						<a href={resolve('/docs/')}>Docs</a>
						<span aria-hidden="true">/</span>
						<span>{group?.title ?? 'Documentation'}</span>
					</div>
					<h1>{entry.title}</h1>
					<p>{entry.description}</p>
					<div class="docs-header-meta">
						<span class="chip"><Icon name="check" size={11} /> Applies to v{release.version}</span>
						<span class="chip"><Icon name="clock" size={11} /> {entry.sections.length} sections</span>
					</div>
				</header>

				<div class="prose docs-prose">
					{@render children()}
				</div>

				<nav class="docs-pager" aria-label="Documentation pages">
					{#if neighbours.previous}
						<a class="pager-link previous" href={resolve(neighbours.previous.slug)}>
							<span><Icon name="arrow-left" size={14} /> Previous</span>
							<strong>{neighbours.previous.title}</strong>
						</a>
					{:else}
						<span></span>
					{/if}
					{#if neighbours.next}
						<a class="pager-link next" href={resolve(neighbours.next.slug)}>
							<span>Next <Icon name="arrow-right" size={14} /></span>
							<strong>{neighbours.next.title}</strong>
						</a>
					{/if}
				</nav>

				<div class="docs-help">
					<div>
						<strong>Something missing?</strong>
						<p>Edit this page on GitHub or open an issue with the details.</p>
					</div>
					<div class="docs-help-actions">
						<a class="button button-secondary button-sm" href={`${SITE.repo}/edit/main/${editPath}`} target="_blank" rel="noopener">
							<Icon name="git-branch" size={14} /> Edit page
						</a>
						<a class="button button-ghost button-sm" href={SITE.issues} target="_blank" rel="noopener">
							<Icon name="alert" size={14} /> Report an issue
						</a>
					</div>
				</div>
			{:else}
				<div class="prose docs-prose">{@render children()}</div>
			{/if}
		</article>

		{#if entry}
			<aside class="docs-toc" aria-label="On this page">
				<div class="toc-sticky">
					<span class="toc-title">On this page</span>
					<nav>
						{#each entry.sections as section (section.id)}
							<a
								href={`#${section.id}`}
								class:active={activeSection === section.id}
								onclick={() => (activeSection = section.id)}
							>
								{section.title}
							</a>
						{/each}
					</nav>
					<a class="toc-edit" href={`${SITE.repo}/edit/main/${editPath}`} target="_blank" rel="noopener">
						<Icon name="git-branch" size={13} /> Edit this page
					</a>
				</div>
			</aside>
		{/if}
	</div>
</div>

<style>
	.docs-wrap {
		padding-block: clamp(1.5rem, 4vw, 3rem) clamp(3rem, 6vw, 5rem);
	}

	.docs-grid {
		display: grid;
		grid-template-columns: 218px minmax(0, 1fr) 190px;
		gap: clamp(1.5rem, 3.5vw, 3rem);
		align-items: start;
	}

	.docs-sidebar {
		position: sticky;
		top: calc(var(--header-height) + 1.2rem);
		display: grid;
		gap: 0.9rem;
		max-height: calc(100vh - var(--header-height) - 2.4rem);
		overflow-y: auto;
		padding-right: 0.25rem;
		scrollbar-width: thin;
	}

	.sidebar-brand {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 0.5rem;
	}

	.sidebar-brand strong {
		display: block;
		margin-top: 0.1rem;
		color: var(--text);
		font-family: var(--font-display);
		font-size: 0.98rem;
		letter-spacing: -0.02em;
	}

	.sidebar-kicker {
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.58rem;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.sidebar-version {
		color: var(--text-faint);
		font-size: 0.6rem;
	}

	.docs-search {
		display: flex;
		align-items: center;
		gap: 0.45rem;
		padding: 0.42rem 0.55rem;
		border: 1px solid var(--border);
		border-radius: 9px;
		background: var(--surface);
		color: var(--text-faint);
	}

	.docs-search:focus-within {
		border-color: var(--accent-line);
		box-shadow: 0 0 0 3px var(--accent-soft);
	}

	.docs-search input {
		width: 100%;
		min-width: 0;
		border: 0;
		outline: 0;
		background: transparent;
		color: var(--text);
		font-size: 0.76rem;
	}

	.docs-search input::placeholder {
		color: var(--text-faint);
	}

	.sidebar-nav {
		display: grid;
		gap: 1.15rem;
	}

	.sidebar-group {
		display: grid;
		gap: 0.15rem;
	}

	.sidebar-group-label {
		padding-inline: 0.5rem;
		margin-bottom: 0.2rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.56rem;
		font-weight: 600;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.sidebar-group a {
		display: flex;
		align-items: center;
		gap: 0.45rem;
		padding: 0.38rem 0.5rem;
		border-radius: 7px;
		color: var(--text-muted);
		font-size: 0.78rem;
		transition:
			color 160ms var(--ease),
			background 160ms var(--ease);
	}

	.sidebar-group a :global(svg) {
		flex: none;
		opacity: 0.7;
	}

	.sidebar-group a:hover {
		color: var(--text);
		background: var(--surface);
	}

	.sidebar-group a.active {
		background: var(--accent-soft);
		color: var(--accent-strong);
	}

	.sidebar-empty {
		padding-inline: 0.5rem;
		color: var(--text-faint);
		font-size: 0.72rem;
	}

	.sidebar-foot {
		display: grid;
		gap: 0.1rem;
		padding-top: 0.8rem;
		border-top: 1px solid var(--border);
	}

	.sidebar-foot a {
		display: flex;
		align-items: center;
		gap: 0.4rem;
		padding: 0.28rem 0.5rem;
		color: var(--text-faint);
		font-size: 0.7rem;
	}

	.sidebar-foot a:hover {
		color: var(--accent-strong);
	}

	.docs-main {
		min-width: 0;
		max-width: 780px;
	}

	.mobile-docs-nav {
		display: none;
		margin-bottom: 1.2rem;
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--surface);
	}

	.mobile-docs-nav summary {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0.7rem 0.8rem;
		color: var(--text);
		font-size: 0.8rem;
		cursor: pointer;
		list-style: none;
	}

	.mobile-docs-nav summary::-webkit-details-marker {
		display: none;
	}

	.mobile-docs-nav summary span {
		display: inline-flex;
		align-items: center;
		gap: 0.45rem;
	}

	.mobile-docs-nav[open] summary :global(svg:last-child) {
		transform: rotate(180deg);
	}

	.mobile-docs-nav nav {
		display: grid;
		gap: 0.05rem;
		padding: 0.3rem 0.4rem 0.6rem;
		border-top: 1px solid var(--border);
	}

	.mobile-group-label {
		padding: 0.5rem 0.45rem 0.15rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.55rem;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.mobile-docs-nav nav a {
		display: flex;
		align-items: center;
		gap: 0.45rem;
		padding: 0.4rem 0.45rem;
		border-radius: 6px;
		color: var(--text-muted);
		font-size: 0.78rem;
	}

	.mobile-docs-nav nav a.active {
		background: var(--accent-soft);
		color: var(--accent-strong);
	}

	.docs-header {
		padding-bottom: 1.5rem;
		border-bottom: 1px solid var(--border);
	}

	.breadcrumb {
		display: flex;
		align-items: center;
		gap: 0.4rem;
		margin-bottom: 0.9rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.62rem;
		letter-spacing: 0.04em;
	}

	.breadcrumb a {
		color: var(--text-faint);
	}

	.breadcrumb a:hover {
		color: var(--accent-strong);
	}

	.docs-header h1 {
		font-size: clamp(2rem, 4.5vw, 2.9rem);
	}

	.docs-header > p {
		max-width: 60ch;
		margin-top: 0.7rem;
		color: var(--text-muted);
		font-size: 0.95rem;
	}

	.docs-header-meta {
		display: flex;
		flex-wrap: wrap;
		gap: 0.35rem;
		margin-top: 1rem;
	}

	.docs-prose {
		padding-top: 0.5rem;
	}

	.docs-pager {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: 0.7rem;
		margin-top: 3rem;
		padding-top: 1.4rem;
		border-top: 1px solid var(--border);
	}

	.pager-link {
		display: grid;
		gap: 0.2rem;
		padding: 0.8rem 0.9rem;
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--surface);
		transition:
			border-color 180ms var(--ease),
			background 180ms var(--ease);
	}

	.pager-link:hover {
		border-color: var(--accent-line);
		background: var(--surface-2);
	}

	.pager-link span {
		display: inline-flex;
		align-items: center;
		gap: 0.25rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.58rem;
		letter-spacing: 0.08em;
		text-transform: uppercase;
	}

	.pager-link strong {
		color: var(--text);
		font-size: 0.82rem;
		font-weight: 500;
	}

	.pager-link.next {
		text-align: right;
	}

	.pager-link.next span {
		justify-content: flex-end;
	}

	.docs-help {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		margin-top: 1.5rem;
		padding: 0.9rem 1rem;
		border: 1px dashed var(--border-strong);
		border-radius: 10px;
	}

	.docs-help strong {
		color: var(--text);
		font-size: 0.8rem;
	}

	.docs-help p {
		margin-top: 0.1rem;
		color: var(--text-faint);
		font-size: 0.72rem;
	}

	.docs-help-actions {
		display: flex;
		flex-wrap: wrap;
		gap: 0.4rem;
	}

	.docs-toc {
		position: sticky;
		top: calc(var(--header-height) + 1.2rem);
	}

	.toc-sticky {
		display: grid;
		gap: 0.6rem;
		padding-left: 0.9rem;
		border-left: 1px solid var(--border);
	}

	.toc-title {
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.56rem;
		font-weight: 600;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.toc-sticky nav {
		display: grid;
		gap: 0.1rem;
	}

	.toc-sticky nav a {
		position: relative;
		padding: 0.18rem 0;
		color: var(--text-faint);
		font-size: 0.72rem;
		line-height: 1.45;
		transition: color 160ms var(--ease);
	}

	.toc-sticky nav a:hover {
		color: var(--text-muted);
	}

	.toc-sticky nav a.active {
		color: var(--accent-strong);
	}

	.toc-sticky nav a.active::before {
		content: '';
		position: absolute;
		left: calc(-0.9rem - 1px);
		top: 0.2rem;
		bottom: 0.2rem;
		width: 2px;
		border-radius: 999px;
		background: var(--accent);
	}

	.toc-edit {
		display: inline-flex;
		align-items: center;
		gap: 0.35rem;
		margin-top: 0.5rem;
		color: var(--text-faint);
		font-size: 0.66rem;
	}

	.toc-edit:hover {
		color: var(--accent-strong);
	}

	@media (max-width: 1100px) {
		.docs-grid {
			grid-template-columns: 200px minmax(0, 1fr);
		}

		.docs-toc {
			display: none;
		}
	}

	@media (max-width: 820px) {
		.docs-grid {
			grid-template-columns: 1fr;
		}

		.docs-sidebar {
			display: none;
		}

		.mobile-docs-nav {
			display: block;
		}

		.docs-main {
			max-width: none;
		}
	}

	@media (max-width: 560px) {
		.docs-help {
			flex-direction: column;
			align-items: flex-start;
		}

		.docs-pager {
			grid-template-columns: 1fr;
		}

		.pager-link.next {
			text-align: left;
		}

		.pager-link.next span {
			justify-content: flex-start;
		}
	}
</style>
