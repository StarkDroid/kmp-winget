<script>
	import Icon from './Icon.svelte';
	import { ui } from '#lib/stores/ui.svelte.js';
</script>

<div class="toast-region" role="status" aria-live="polite">
	{#if ui.toast}
		<div class="toast">
			<Icon name="check" size={15} />
			<span>{ui.toast}</span>
		</div>
	{/if}
</div>

<style>
	.toast-region {
		position: fixed;
		left: 50%;
		bottom: 1.5rem;
		z-index: 9000;
		transform: translateX(-50%);
		pointer-events: none;
	}

	.toast {
		display: flex;
		align-items: center;
		gap: 0.55rem;
		padding: 0.62rem 0.95rem;
		border: 1px solid var(--border-strong);
		border-radius: 999px;
		background: var(--surface-solid);
		color: var(--text);
		font-size: 0.82rem;
		font-weight: 500;
		box-shadow: var(--shadow-soft);
		animation: toast-in 260ms var(--ease-spring);
	}

	.toast :global(svg) {
		color: var(--accent-strong);
	}

	@keyframes toast-in {
		from {
			opacity: 0;
			transform: translateY(10px) scale(0.96);
		}
		to {
			opacity: 1;
			transform: none;
		}
	}
</style>
