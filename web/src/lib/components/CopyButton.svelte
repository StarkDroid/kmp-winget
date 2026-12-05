<script>
	import Icon from './Icon.svelte';
	import { copyText } from '#lib/utils/clipboard.js';
	import { showToast } from '#lib/stores/ui.svelte.js';

	let { text, label = 'Copy', compact = false, iconOnly = false } = $props();

	async function handleClick() {
		const copied = await copyText(text);
		showToast(copied ? 'Copied to clipboard' : 'Could not copy — select the text manually');
	}
</script>

<button
	class:compact
	class:icon-only={iconOnly}
	class="copy-button"
	type="button"
	onclick={handleClick}
	aria-label={label}
	title={label}
>
	<Icon name="copy" size={compact ? 14 : 15} />
	{#if !iconOnly}<span>{label}</span>{/if}
</button>

<style>
	.copy-button {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: 0.4rem;
		height: 32px;
		padding: 0 0.65rem;
		border: 1px solid var(--border);
		border-radius: 8px;
		background: var(--surface-2);
		color: var(--text-muted);
		font-family: var(--font-sans);
		font-size: 0.74rem;
		font-weight: 600;
		transition:
			color 180ms var(--ease),
			border-color 180ms var(--ease),
			background 180ms var(--ease);
	}

	.copy-button:hover {
		color: var(--text);
		border-color: var(--border-strong);
		background: var(--surface-3);
	}

	.compact {
		height: 28px;
		padding-inline: 0.5rem;
		font-size: 0.7rem;
	}

	.icon-only {
		width: 30px;
		padding: 0;
	}
</style>
