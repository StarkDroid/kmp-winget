<script>
	import { resolve } from '$app/paths';
	import { goto } from '$app/navigation';
	import { tick } from 'svelte';
	import Icon from './Icon.svelte';
	import { DOC_PAGES } from '#lib/data/docs.js';
	import { SITE, scoopCommands, wingetCommand } from '#lib/data/site.js';
	import { release, downloadHref } from '#lib/stores/release.svelte.js';
	import { closePalette, openPalette, showToast, ui } from '#lib/stores/ui.svelte.js';
	import { toggleTheme } from '#lib/stores/theme.svelte.js';
	import { copyText } from '#lib/utils/clipboard.js';

	const commands = [
		...DOC_PAGES.map((entry) => ({
			id: `doc-${entry.slug}`,
			group: 'Documentation',
			label: entry.title,
			hint: entry.description,
			icon: entry.icon,
			keywords: `${entry.short} ${entry.slug} docs guide`,
			href: resolve(entry.slug),
			internal: true
		})),
		{
			id: 'action-theme',
			group: 'Actions',
			label: 'Toggle color theme',
			hint: 'Switch between the dark and light interface',
			icon: 'sun',
			keywords: 'dark light appearance',
			action: () => toggleTheme()
		},
		{
			id: 'action-copy-winget',
			group: 'Actions',
			label: 'Copy WinGet install command',
			hint: wingetCommand,
			icon: 'copy',
			keywords: 'powershell install clipboard',
			action: async () => {
				const copied = await copyText(wingetCommand);
				showToast(copied ? 'WinGet command copied' : 'Could not copy the command');
			}
		},
		{
			id: 'action-copy-scoop',
			group: 'Actions',
			label: 'Copy Scoop install commands',
			hint: 'Add the StarkDroid bucket and install kmpwinget',
			icon: 'copy',
			keywords: 'powershell portable install clipboard',
			action: async () => {
				const copied = await copyText(scoopCommands);
				showToast(copied ? 'Scoop commands copied' : 'Could not copy the commands');
			}
		},
		{
			id: 'action-download',
			group: 'Actions',
			label: 'Download the latest installer',
			hint: `Grab the .msi from release v${release.version}`,
			icon: 'download',
			keywords: 'msi exe windows release',
			href: downloadHref('msi'),
			external: true
		},
		{
			id: 'link-github',
			group: 'Links',
			label: 'Open the GitHub repository',
			hint: 'Source, issues, releases and discussions',
			icon: 'github',
			keywords: 'source code star',
			href: SITE.repo,
			external: true
		},
		{
			id: 'link-compare',
			group: 'Links',
			label: 'See how it compares',
			hint: 'Capability coverage against other Windows maintenance tools',
			icon: 'sliders',
			keywords: 'comparison competitors graph coverage',
			href: resolve('/') + '#compare',
			internal: true
		},
		{
			id: 'link-release',
			group: 'Links',
			label: 'Latest release notes',
			hint: 'Changelog, checksums and every attached asset',
			icon: 'rocket',
			keywords: 'changelog version download',
			href: SITE.latestRelease,
			external: true
		},
		{
			id: 'link-publishing',
			group: 'Links',
			label: 'Publishing playbook',
			hint: 'Launch timing, copy and distribution channels',
			icon: 'book',
			keywords: 'launch press release winget scoop',
			href: SITE.publishing,
			external: true
		}
	];

	let query = $state('');
	let activeIndex = $state(0);
	let input = $state();
	let dialog = $state();
	let previousFocus = null;

	const filtered = $derived.by(() => {
		const value = query.trim().toLowerCase();
		if (!value) return commands;
		return commands.filter((command) =>
			`${command.label} ${command.hint} ${command.keywords}`.toLowerCase().includes(value)
		);
	});

	const groups = $derived.by(() => {
		const map = new Map();
		for (const command of filtered) {
			if (!map.has(command.group)) map.set(command.group, []);
			map.get(command.group).push(command);
		}
		return [...map.entries()].map(([name, items]) => ({ name, items }));
	});

	const activeCommand = $derived(filtered[activeIndex] ?? null);

	$effect(() => {
		if (!ui.paletteOpen) {
			if (previousFocus) {
				previousFocus.focus?.();
				previousFocus = null;
			}
			return;
		}

		previousFocus = document.activeElement;
		tick().then(() => input?.focus());
	});

	$effect(() => {
		if (!ui.paletteOpen) return;
		query;
		activeIndex = 0;
	});

	$effect(() => {
		if (!ui.paletteOpen) return;
		activeIndex;
		const active = dialog?.querySelector('[data-active="true"]');
		active?.scrollIntoView({ block: 'nearest' });
	});

	$effect(() => {
		if (typeof document === 'undefined') return;
		document.body.classList.toggle('palette-open', ui.paletteOpen);
		return () => document.body.classList.remove('palette-open');
	});

	function close() {
		closePalette();
	}

	function choose(command) {
		if (!command) return;
		close();

		if (command.action) {
			command.action();
			return;
		}

		if (!command.href) return;

		if (command.external) {
			window.open(command.href, '_blank', 'noopener,noreferrer');
			return;
		}

		goto(command.href);
	}

	function move(direction) {
		if (!filtered.length) return;
		activeIndex = (activeIndex + direction + filtered.length) % filtered.length;
	}

	function trapFocus(event) {
		if (!dialog) return;
		const focusable = dialog.querySelectorAll(
			'button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])'
		);
		if (!focusable.length) return;
		const first = focusable[0];
		const last = focusable[focusable.length - 1];
		if (event.shiftKey && document.activeElement === first) {
			event.preventDefault();
			last.focus();
		} else if (!event.shiftKey && document.activeElement === last) {
			event.preventDefault();
			first.focus();
		}
	}

	function handleKeydown(event) {
		if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
			event.preventDefault();
			if (ui.paletteOpen) close();
			else openPalette();
			return;
		}

		if (!ui.paletteOpen) return;

		if (event.key === 'Escape') {
			event.preventDefault();
			close();
		} else if (event.key === 'ArrowDown') {
			event.preventDefault();
			move(1);
		} else if (event.key === 'ArrowUp') {
			event.preventDefault();
			move(-1);
		} else if (event.key === 'Enter') {
			event.preventDefault();
			choose(activeCommand);
		} else if (event.key === 'Tab') {
			trapFocus(event);
		}
	}
</script>

<svelte:window onkeydown={handleKeydown} />

{#if ui.paletteOpen}
	<div class="palette-layer">
		<button class="palette-scrim" type="button" onclick={close} aria-label="Close search"></button>

		<div
			class="palette"
			role="dialog"
			aria-modal="true"
			aria-labelledby="palette-title"
			bind:this={dialog}
		>
			<h2 id="palette-title" class="visually-hidden">Search KMP WinGet</h2>

			<div class="palette-input">
				<Icon name="search" size={18} />
				<input
					bind:this={input}
					bind:value={query}
					type="text"
					placeholder="Search docs, actions and links…"
					autocomplete="off"
					spellcheck="false"
					aria-controls="palette-results"
					aria-activedescendant={activeCommand ? `palette-option-${activeIndex}` : undefined}
				/>
				<kbd>ESC</kbd>
			</div>

			<div class="palette-results" id="palette-results" role="listbox" aria-label="Results">
				{#if groups.length === 0}
					<div class="palette-empty">
						<Icon name="search" size={22} />
						<p>No matches for “{query.trim()}”.</p>
						<a class="text-link" href="https://github.com/StarkDroid/kmp-winget/issues" target="_blank" rel="noopener">
							Ask in the issue tracker <Icon name="arrow-up-right" size={14} />
						</a>
					</div>
				{/if}

				{#each groups as group (group.name)}
					<div class="palette-group">
						<div class="palette-group-label">{group.name}</div>
						{#each group.items as command (command.id)}
							{@const index = filtered.indexOf(command)}
							<button
								type="button"
								class="palette-option"
								class:active={index === activeIndex}
								role="option"
								aria-selected={index === activeIndex}
								data-active={index === activeIndex}
								id={`palette-option-${index}`}
								onmouseenter={() => (activeIndex = index)}
								onclick={() => choose(command)}
							>
								<span class="option-icon"><Icon name={command.icon} size={17} /></span>
								<span class="option-copy">
									<span class="option-label">{command.label}</span>
									<span class="option-hint">{command.hint}</span>
								</span>
								<span class="option-arrow"><Icon name="arrow-right" size={15} /></span>
							</button>
						{/each}
					</div>
				{/each}
			</div>

			<div class="palette-foot">
				<span><kbd>↑</kbd><kbd>↓</kbd> navigate</span>
				<span><kbd>↵</kbd> open</span>
				<span class="palette-count">{filtered.length} results</span>
			</div>
		</div>
	</div>
{/if}

<style>
	:global(body.palette-open) {
		overflow: hidden;
	}

	.palette-layer {
		position: fixed;
		inset: 0;
		z-index: 8000;
		display: grid;
		place-items: start center;
		padding: min(12vh, 110px) 1rem 1rem;
	}

	.palette-scrim {
		position: absolute;
		inset: 0;
		width: 100%;
		border: 0;
		background: rgba(3, 10, 9, 0.62);
		backdrop-filter: blur(8px);
		animation: scrim-in 180ms var(--ease);
	}

	.palette {
		position: relative;
		width: min(680px, 100%);
		max-height: min(72vh, 620px);
		display: flex;
		flex-direction: column;
		overflow: hidden;
		border: 1px solid var(--border-strong);
		border-radius: 18px;
		background: var(--surface-solid);
		box-shadow:
			0 0 0 1px rgba(255, 255, 255, 0.02) inset,
			var(--shadow);
		animation: palette-in 240ms var(--ease-spring);
	}

	.palette-input {
		display: flex;
		align-items: center;
		gap: 0.7rem;
		padding: 0.95rem 1.1rem;
		border-bottom: 1px solid var(--border);
		color: var(--text-faint);
	}

	.palette-input input {
		flex: 1;
		min-width: 0;
		border: 0;
		outline: 0;
		background: transparent;
		color: var(--text);
		font-size: 0.98rem;
	}

	.palette-input input::placeholder {
		color: var(--text-faint);
	}

	kbd {
		padding: 0.12rem 0.3rem;
		border: 1px solid var(--border);
		border-radius: 5px;
		background: var(--surface-2);
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.6rem;
	}

	.palette-results {
		overflow-y: auto;
		padding: 0.55rem;
	}

	.palette-group + .palette-group {
		margin-top: 0.4rem;
	}

	.palette-group-label {
		padding: 0.5rem 0.6rem 0.35rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.6rem;
		font-weight: 600;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.palette-option {
		display: flex;
		align-items: center;
		gap: 0.7rem;
		width: 100%;
		padding: 0.55rem 0.6rem;
		border: 1px solid transparent;
		border-radius: 10px;
		background: transparent;
		text-align: left;
		transition:
			background 120ms var(--ease),
			border-color 120ms var(--ease);
	}

	.palette-option.active {
		border-color: var(--border);
		background: var(--surface-2);
	}

	.option-icon {
		display: grid;
		place-items: center;
		width: 34px;
		height: 34px;
		flex: none;
		border: 1px solid var(--border);
		border-radius: 9px;
		background: var(--surface);
		color: var(--accent-strong);
	}

	.option-copy {
		display: grid;
		min-width: 0;
		gap: 0.08rem;
	}

	.option-label {
		color: var(--text);
		font-size: 0.86rem;
		font-weight: 500;
	}

	.option-hint {
		overflow: hidden;
		color: var(--text-faint);
		font-size: 0.72rem;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.option-arrow {
		flex: none;
		margin-left: auto;
		color: var(--text-faint);
		opacity: 0;
		transform: translateX(-4px);
		transition:
			opacity 140ms var(--ease),
			transform 140ms var(--ease);
	}

	.palette-option.active .option-arrow {
		opacity: 1;
		transform: none;
	}

	.palette-empty {
		display: grid;
		justify-items: center;
		gap: 0.5rem;
		padding: 2.4rem 1rem;
		color: var(--text-faint);
		text-align: center;
	}

	.palette-empty p {
		font-size: 0.86rem;
	}

	.palette-foot {
		display: flex;
		align-items: center;
		gap: 1rem;
		padding: 0.55rem 0.9rem;
		border-top: 1px solid var(--border);
		color: var(--text-faint);
		font-size: 0.68rem;
	}

	.palette-foot span {
		display: inline-flex;
		align-items: center;
		gap: 0.25rem;
	}

	.palette-count {
		margin-left: auto;
		font-family: var(--font-mono);
	}

	@keyframes palette-in {
		from {
			opacity: 0;
			transform: translateY(-10px) scale(0.985);
		}
	}

	@keyframes scrim-in {
		from {
			opacity: 0;
		}
	}

	@media (max-width: 600px) {
		.palette-layer {
			padding-top: 76px;
		}

		.palette {
			max-height: 78vh;
		}

		.palette-foot span:nth-child(1),
		.palette-foot span:nth-child(2) {
			display: none;
		}
	}
</style>
