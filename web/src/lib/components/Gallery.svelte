<script>
	import { asset, resolve } from '$app/paths';
	import Icon from './Icon.svelte';
	import { screenshots } from '#lib/data/content.js';

	let active = $state(0);
	let lightbox = $state(false);
	const current = $derived(screenshots[active]);

	function select(index) {
		active = (index + screenshots.length) % screenshots.length;
	}

	function onTabKey(event) {
		if (event.key === 'ArrowRight' || event.key === 'ArrowDown') {
			event.preventDefault();
			select(active + 1);
			document.getElementById(`shot-tab-${active}`)?.focus();
		} else if (event.key === 'ArrowLeft' || event.key === 'ArrowUp') {
			event.preventDefault();
			select(active - 1);
			document.getElementById(`shot-tab-${active}`)?.focus();
		} else if (event.key === 'Home') {
			event.preventDefault();
			select(0);
			document.getElementById('shot-tab-0')?.focus();
		} else if (event.key === 'End') {
			event.preventDefault();
			select(screenshots.length - 1);
			document.getElementById(`shot-tab-${screenshots.length - 1}`)?.focus();
		}
	}

	$effect(() => {
		if (typeof document === 'undefined') return;
		document.body.classList.toggle('lightbox-open', lightbox);
		return () => document.body.classList.remove('lightbox-open');
	});

	function handleWindowKey(event) {
		if (!lightbox) return;
		if (event.key === 'Escape') {
			event.preventDefault();
			lightbox = false;
		} else if (event.key === 'ArrowRight') {
			event.preventDefault();
			select(active + 1);
		} else if (event.key === 'ArrowLeft') {
			event.preventDefault();
			select(active - 1);
		}
	}
</script>

<svelte:window onkeydown={handleWindowKey} />

<div class="gallery">
	<div class="shot-tabs" role="tablist" aria-label="App screenshots">
		{#each screenshots as shot, index (shot.id)}
			<button
				id={`shot-tab-${index}`}
				type="button"
				class="shot-tab"
				class:active={index === active}
				role="tab"
				aria-selected={index === active}
				aria-controls="shot-stage"
				tabindex={index === active ? 0 : -1}
				onclick={() => select(index)}
				onkeydown={onTabKey}
			>
				<span class="thumb">
					<img src={asset(shot.src)} alt="" width="960" height="521" loading="lazy" />
				</span>
				<span class="thumb-label">{shot.tab}</span>
			</button>
		{/each}
	</div>

	<div class="shot-stage" id="shot-stage" role="tabpanel" aria-live="polite">
		<div class="shot-window">
			<div class="shot-titlebar">
				<div class="title-left">
					<img src={asset('assets/icon-32.png')} alt="" width="15" height="15" />
					<span>WinGet Package Manager</span>
					<span class="title-divider" aria-hidden="true"></span>
					<span class="title-view">{current.tab}</span>
				</div>
				<button class="expand-button" type="button" onclick={() => (lightbox = true)}>
					<Icon name="search" size={13} />
					<span>Expand</span>
				</button>
			</div>

			<div class="shot-screen">
				{#each screenshots as shot, index (shot.id)}
					<img
						class:active={index === active}
						class="shot-image"
						src={asset(shot.src)}
						alt={index === active ? shot.alt : ''}
						width="960"
						height="521"
						loading={index === 0 ? 'eager' : 'lazy'}
						aria-hidden={index !== active}
					/>
				{/each}
			</div>
		</div>

		<div class="shot-meta">
			<div>
				<h3>{current.title}</h3>
				<p>{current.caption}</p>
			</div>
			<a class="text-link" href={resolve(current.href)}>
				Read the docs <Icon name="arrow-right" size={15} />
			</a>
		</div>
	</div>
</div>

{#if lightbox}
	<div class="lightbox" role="dialog" aria-modal="true" aria-label={`${current.title} screenshot`}>
		<button class="lightbox-scrim" type="button" onclick={() => (lightbox = false)} aria-label="Close screenshot"></button>
		<div class="lightbox-body">
			<div class="lightbox-head">
				<span>{current.tab} · {active + 1} / {screenshots.length}</span>
				<button class="icon-button" type="button" onclick={() => (lightbox = false)} aria-label="Close screenshot">
					<Icon name="x" size={18} />
				</button>
			</div>
			<img src={asset(current.src)} alt={current.alt} width="960" height="521" />
			<div class="lightbox-foot">
				<button class="button button-secondary button-sm" type="button" onclick={() => select(active - 1)}>
					<Icon name="chevron-left" size={15} /> Previous
				</button>
				<span>{current.title}</span>
				<button class="button button-secondary button-sm" type="button" onclick={() => select(active + 1)}>
					Next <Icon name="chevron-right" size={15} />
				</button>
			</div>
		</div>
	</div>
{/if}

<style>
	:global(body.lightbox-open) {
		overflow: hidden;
	}

	.gallery {
		display: grid;
		gap: 1.25rem;
	}

	.shot-tabs {
		display: grid;
		grid-template-columns: repeat(6, minmax(0, 1fr));
		gap: 0.55rem;
	}

	.shot-tab {
		display: grid;
		gap: 0.4rem;
		padding: 0.3rem;
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--surface);
		text-align: left;
		transition:
			border-color 180ms var(--ease),
			background 180ms var(--ease),
			transform 180ms var(--ease);
	}

	.shot-tab:hover {
		border-color: var(--border-strong);
		transform: translateY(-1px);
	}

	.shot-tab.active {
		border-color: var(--accent-line);
		background: var(--accent-soft);
		box-shadow: 0 0 0 1px var(--accent-line);
	}

	.thumb {
		overflow: hidden;
		border-radius: 6px;
		aspect-ratio: 960 / 521;
		background: var(--surface-2);
	}

	.thumb img {
		width: 100%;
		height: 100%;
		object-fit: cover;
		opacity: 0.55;
		transition: opacity 200ms var(--ease);
	}

	.shot-tab.active .thumb img,
	.shot-tab:hover .thumb img {
		opacity: 1;
	}

	.thumb-label {
		padding-inline: 0.15rem;
		color: var(--text-faint);
		font-size: 0.68rem;
		font-weight: 500;
	}

	.shot-tab.active .thumb-label {
		color: var(--text);
	}

	.shot-window {
		overflow: hidden;
		border: 1px solid var(--border-strong);
		border-radius: 16px;
		background: var(--surface-solid);
		box-shadow: var(--shadow);
	}

	.shot-titlebar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.5rem 0.55rem 0.5rem 0.8rem;
		border-bottom: 1px solid var(--border);
		background: var(--surface-2);
	}

	.title-left {
		display: flex;
		align-items: center;
		gap: 0.45rem;
		min-width: 0;
		color: var(--text-faint);
		font-size: 0.66rem;
	}

	.title-left img {
		border-radius: 3px;
	}

	.title-divider {
		width: 1px;
		height: 10px;
		background: var(--border);
	}

	.title-view {
		color: var(--accent-strong);
		font-family: var(--font-mono);
		font-size: 0.6rem;
		letter-spacing: 0.06em;
		text-transform: uppercase;
	}

	.expand-button {
		display: inline-flex;
		align-items: center;
		gap: 0.3rem;
		height: 28px;
		padding: 0 0.55rem;
		border: 1px solid var(--border);
		border-radius: 7px;
		background: var(--surface);
		color: var(--text-muted);
		font-size: 0.66rem;
		transition:
			color 160ms var(--ease),
			border-color 160ms var(--ease);
	}

	.expand-button:hover {
		color: var(--text);
		border-color: var(--border-strong);
	}

	.shot-screen {
		position: relative;
		aspect-ratio: 960 / 521;
		background: var(--surface-solid);
	}

	.shot-image {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		object-fit: cover;
		opacity: 0;
		transform: scale(1.012);
		transition:
			opacity 400ms var(--ease),
			transform 700ms var(--ease);
	}

	.shot-image.active {
		opacity: 1;
		transform: none;
	}

	.shot-meta {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: 2rem;
		padding: 1rem 0.2rem 0;
	}

	.shot-meta h3 {
		color: var(--text);
		font-size: 1.02rem;
	}

	.shot-meta p {
		max-width: 60ch;
		margin-top: 0.25rem;
		color: var(--text-muted);
		font-size: 0.85rem;
	}

	.lightbox {
		position: fixed;
		inset: 0;
		z-index: 8500;
		display: grid;
		place-items: center;
		padding: 1.5rem;
	}

	.lightbox-scrim {
		position: absolute;
		inset: 0;
		width: 100%;
		border: 0;
		background: rgba(2, 8, 7, 0.82);
		backdrop-filter: blur(12px);
	}

	.lightbox-body {
		position: relative;
		width: min(1180px, 100%);
		display: grid;
		gap: 0.6rem;
		padding: 0.6rem;
		border: 1px solid var(--border-strong);
		border-radius: 18px;
		background: var(--surface-solid);
		box-shadow: var(--shadow);
		animation: pop-in 220ms var(--ease-spring);
	}

	.lightbox-head,
	.lightbox-foot {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.3rem 0.4rem;
		color: var(--text-muted);
		font-size: 0.76rem;
	}

	.lightbox-head .icon-button {
		width: 32px;
		height: 32px;
	}

	.lightbox-body > img {
		width: 100%;
		height: auto;
		border: 1px solid var(--border);
		border-radius: 10px;
	}

	.lightbox-foot span {
		color: var(--text);
		font-weight: 500;
	}

	@keyframes pop-in {
		from {
			opacity: 0;
			transform: scale(0.97);
		}
	}

	@media (max-width: 760px) {
		.shot-tabs {
			grid-template-columns: repeat(3, minmax(0, 1fr));
		}

		.shot-meta {
			flex-direction: column;
			gap: 0.7rem;
		}

		.title-view,
		.title-divider {
			display: none;
		}

		.lightbox {
			padding: 0.75rem;
		}

		.lightbox-foot span {
			display: none;
		}
	}
</style>
