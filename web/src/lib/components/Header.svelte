<script>
	import { asset, resolve } from '$app/paths';
	import { page } from '$app/state';
	import Icon from './Icon.svelte';
	import ThemeToggle from './ThemeToggle.svelte';
	import { release, formatStars, loadRelease } from '#lib/stores/release.svelte.js';
	import { openPalette, toggleMenu, ui } from '#lib/stores/ui.svelte.js';
	import { onMount } from 'svelte';

	let scrolled = $state(false);
	let shortcut = $state('Ctrl K');
	let activePath = $derived(page.url.pathname);

	const isDocs = $derived(activePath.includes('/docs'));

	onMount(() => {
		loadRelease();
		if (/mac|iphone|ipad/i.test(navigator.platform)) shortcut = '⌘ K';

		let frame = 0;
		const update = () => {
			frame = 0;
			scrolled = window.scrollY > 12;
		};
		const onScroll = () => {
			if (frame) return;
			frame = requestAnimationFrame(update);
		};

		update();
		window.addEventListener('scroll', onScroll, { passive: true });

		return () => {
			if (frame) cancelAnimationFrame(frame);
			window.removeEventListener('scroll', onScroll);
		};
	});

	$effect(() => {
		activePath;
		ui.menuOpen = false;
	});

	function closeMenu() {
		ui.menuOpen = false;
	}
</script>

<svelte:window
	onkeydown={(event) => {
		if (event.key === 'Escape' && ui.menuOpen) closeMenu();
	}}
/>

<header class:scrolled class="site-header">
	<div class="container nav-shell">
		<div class="brand-group">
			<a class="brand" href={resolve('/')} aria-label="KMP WinGet Package Manager home">
				<span class="brand-mark">
					<img src={asset('assets/icon-64.png')} alt="" width="30" height="30" />
				</span>
				<span class="brand-text">KMP WinGet<span class="brand-accent">.</span></span>
			</a>
			<span class="version-pill">v{release.version}</span>
		</div>

		<nav class="nav-links" aria-label="Main navigation">
			<a href={resolve('/') + '#features'}>Features</a>
			<a href={resolve('/') + '#compare'}>Compare</a>
			<a href={resolve('/') + '#screenshots'}>Screenshots</a>
			<a class:is-active={isDocs} href={resolve('/docs/')}>Docs</a>
			<a href={resolve('/') + '#install'}>Install</a>
		</nav>

		<div class="nav-actions">
			<a
				class="github-link"
				href="https://github.com/StarkDroid/kmp-winget"
				target="_blank"
				rel="noopener"
				aria-label="KMP WinGet on GitHub"
			>
				<Icon name="github" size={17} />
				{#if release.stars}
					<span class="star-count">{formatStars(release.stars)}</span>
				{:else}
					<span class="github-label">GitHub</span>
				{/if}
			</a>

			<button class="search-trigger" type="button" onclick={openPalette} aria-label="Search docs and pages">
				<Icon name="search" size={15} />
				<span class="search-text">Search</span>
				<kbd>{shortcut}</kbd>
			</button>

			<ThemeToggle />

			<button
				class="icon-button menu-toggle"
				type="button"
				onclick={toggleMenu}
				aria-label={ui.menuOpen ? 'Close menu' : 'Open menu'}
				aria-expanded={ui.menuOpen}
			>
				<Icon name={ui.menuOpen ? 'x' : 'menu'} size={19} />
			</button>
		</div>
	</div>

	{#if ui.menuOpen}
		<div class="mobile-shell">
			<button class="mobile-backdrop" type="button" onclick={closeMenu} aria-label="Close menu"></button>
			<nav class="mobile-menu container" aria-label="Mobile navigation">
				<a href={resolve('/') + '#features'} onclick={closeMenu}>
					<span>Features</span><Icon name="arrow-right" size={16} />
				</a>
				<a href={resolve('/') + '#compare'} onclick={closeMenu}>
					<span>Compare</span><Icon name="arrow-right" size={16} />
				</a>
				<a href={resolve('/') + '#screenshots'} onclick={closeMenu}>
					<span>Screenshots</span><Icon name="arrow-right" size={16} />
				</a>
				<a class:is-active={isDocs} href={resolve('/docs/')} onclick={closeMenu}>
					<span>Documentation</span><Icon name="arrow-right" size={16} />
				</a>
				<a href={resolve('/') + '#install'} onclick={closeMenu}>
					<span>Install</span><Icon name="arrow-right" size={16} />
				</a>

				<div class="mobile-footer">
					<button class="button button-secondary button-block" type="button" onclick={openPalette}>
						<Icon name="search" size={16} /> Search everything
					</button>
					<a
						class="button button-primary button-block"
						href={resolve('/') + '#install'}
						onclick={closeMenu}
					>
						Download for Windows
					</a>
				</div>
			</nav>
		</div>
	{/if}
</header>

<style>
	.site-header {
		position: sticky;
		top: 0;
		z-index: 100;
		transition:
			background 260ms var(--ease),
			border-color 260ms var(--ease),
			backdrop-filter 260ms var(--ease);
		border-bottom: 1px solid transparent;
	}

	.site-header.scrolled {
		border-bottom-color: var(--border);
		background: var(--header-bg);
		backdrop-filter: blur(18px) saturate(1.35);
	}

	.nav-shell {
		display: flex;
		align-items: center;
		gap: 1.25rem;
		height: var(--header-height);
	}

	.brand-group {
		display: flex;
		align-items: center;
		gap: 0.65rem;
		min-width: 0;
	}

	.brand {
		display: inline-flex;
		align-items: center;
		gap: 0.6rem;
		min-width: 0;
	}

	.brand-mark {
		display: grid;
		place-items: center;
		width: 38px;
		height: 38px;
		border: 1px solid var(--border);
		border-radius: 11px;
		background: var(--surface);
		box-shadow: 0 6px 18px rgba(0, 0, 0, 0.18);
	}

	.brand-mark img {
		border-radius: 7px;
	}

	.brand-text {
		font-family: var(--font-display);
		font-size: 1.02rem;
		font-weight: 700;
		letter-spacing: -0.03em;
		white-space: nowrap;
	}

	.brand-accent {
		color: var(--accent);
	}

	.version-pill {
		padding: 0.18rem 0.45rem;
		border: 1px solid var(--border);
		border-radius: 999px;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.62rem;
		letter-spacing: 0.02em;
		white-space: nowrap;
	}

	.nav-links {
		display: flex;
		align-items: center;
		gap: 0.2rem;
		margin-inline: auto;
	}

	.nav-links a {
		position: relative;
		padding: 0.42rem 0.72rem;
		border-radius: 999px;
		color: var(--text-muted);
		font-size: 0.86rem;
		font-weight: 500;
		transition:
			color 180ms var(--ease),
			background 180ms var(--ease);
	}

	.nav-links a:hover,
	.nav-links a.is-active {
		color: var(--text);
		background: var(--surface-2);
	}

	.nav-links a.is-active::after {
		content: '';
		position: absolute;
		left: 50%;
		bottom: 2px;
		width: 14px;
		height: 2px;
		border-radius: 999px;
		background: var(--accent);
		box-shadow: 0 0 8px var(--accent);
		transform: translateX(-50%);
	}

	.nav-actions {
		display: flex;
		align-items: center;
		gap: 0.5rem;
	}

	.github-link {
		display: inline-flex;
		align-items: center;
		gap: 0.42rem;
		height: 36px;
		padding: 0 0.65rem;
		border: 1px solid transparent;
		border-radius: 999px;
		color: var(--text-muted);
		font-size: 0.8rem;
		font-weight: 500;
		transition:
			color 180ms var(--ease),
			background 180ms var(--ease),
			border-color 180ms var(--ease);
	}

	.github-link:hover {
		color: var(--text);
		border-color: var(--border);
		background: var(--surface);
	}

	.star-count {
		font-family: var(--font-mono);
		font-size: 0.7rem;
	}

	.search-trigger {
		display: inline-flex;
		align-items: center;
		gap: 0.45rem;
		height: 36px;
		padding: 0 0.55rem 0 0.7rem;
		border: 1px solid var(--border);
		border-radius: 999px;
		background: var(--surface);
		color: var(--text-faint);
		font-size: 0.78rem;
		transition:
			color 180ms var(--ease),
			border-color 180ms var(--ease),
			background 180ms var(--ease);
	}

	.search-trigger:hover {
		color: var(--text);
		border-color: var(--border-strong);
		background: var(--surface-2);
	}

	kbd {
		padding: 0.12rem 0.32rem;
		border: 1px solid var(--border);
		border-radius: 5px;
		background: var(--surface-2);
		color: var(--text-faint);
		font-size: 0.62rem;
		line-height: 1.4;
	}

	.menu-toggle {
		display: none;
	}

	.mobile-shell {
		position: fixed;
		inset: var(--header-height) 0 0;
		z-index: 99;
	}

	.mobile-backdrop {
		position: absolute;
		inset: 0;
		width: 100%;
		border: 0;
		background: rgba(3, 10, 9, 0.55);
		backdrop-filter: blur(6px);
		animation: fade-in 200ms var(--ease);
	}

	.mobile-menu {
		position: relative;
		display: grid;
		gap: 0.25rem;
		max-height: calc(100dvh - var(--header-height));
		overflow-y: auto;
		padding-block: 1rem 1.5rem;
		border-bottom: 1px solid var(--border);
		background: var(--bg-soft);
		box-shadow: var(--shadow);
		animation: menu-in 260ms var(--ease);
	}

	.mobile-menu > a {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0.85rem 0.5rem;
		border-bottom: 1px solid var(--border);
		color: var(--text-muted);
		font-size: 0.95rem;
	}

	.mobile-menu > a:hover,
	.mobile-menu > a.is-active {
		color: var(--text);
	}

	.mobile-footer {
		display: grid;
		gap: 0.6rem;
		margin-top: 1rem;
	}

	@keyframes menu-in {
		from {
			opacity: 0;
			transform: translateY(-8px);
		}
	}

	@keyframes fade-in {
		from {
			opacity: 0;
		}
	}

	@media (max-width: 1020px) {
		.github-label,
		.search-text {
			display: none;
		}

		.search-trigger {
			padding-inline: 0.65rem;
		}

		.search-trigger kbd {
			display: none;
		}
	}

	@media (max-width: 880px) {
		.nav-links {
			display: none;
		}

		.nav-actions {
			margin-left: auto;
		}

		.menu-toggle {
			display: inline-flex;
		}
	}

	@media (max-width: 560px) {
		.version-pill {
			display: none;
		}

		.nav-shell {
			gap: 0.75rem;
		}

		.github-link {
			display: none;
		}

		.brand-text {
			font-size: 0.95rem;
		}
	}
</style>
