<script>
	import CopyButton from './CopyButton.svelte';

	let { code, label = 'Terminal', showHeader = true } = $props();

	const lines = $derived(code.split('\n'));
	const isComment = (line) => /^\s*(#|\/\/)/.test(line);
</script>

<div class="code-block">
	{#if showHeader}
		<div class="code-head">
			<span class="code-dots" aria-hidden="true"><i></i><i></i><i></i></span>
			<span class="code-label">{label}</span>
			<CopyButton text={code} compact />
		</div>
	{/if}
	<pre><code>{#each lines as line}<span class:comment={isComment(line)}>{line}</span>{'\n'}{/each}</code></pre>
	{#if !showHeader}
		<div class="floating-copy"><CopyButton text={code} compact iconOnly /></div>
	{/if}
</div>

<style>
	.code-block {
		position: relative;
		overflow: hidden;
		border: 1px solid var(--border);
		border-radius: var(--radius-sm);
		background: var(--code-bg);
	}

	.code-head {
		display: flex;
		align-items: center;
		gap: 0.6rem;
		padding: 0.45rem 0.55rem 0.45rem 0.8rem;
		border-bottom: 1px solid rgba(154, 204, 194, 0.12);
		background: rgba(255, 255, 255, 0.02);
	}

	.code-dots {
		display: flex;
		gap: 4px;
	}

	.code-dots i {
		width: 7px;
		height: 7px;
		border-radius: 999px;
		background: rgba(154, 204, 194, 0.22);
	}

	.code-label {
		flex: 1;
		color: #7f9d96;
		font-family: var(--font-mono);
		font-size: 0.68rem;
		letter-spacing: 0.06em;
		text-transform: uppercase;
	}

	pre {
		margin: 0;
		overflow-x: auto;
		padding: 1rem 1.1rem;
		color: var(--code-text);
		font-size: 0.8rem;
		line-height: 1.75;
		tab-size: 2;
	}

	code {
		font-family: var(--font-mono);
	}

	:global(.code-block .copy-button) {
		background: rgba(255, 255, 255, 0.045);
		border-color: rgba(154, 204, 194, 0.16);
		color: #a9c5be;
	}

	:global(.code-block .copy-button:hover) {
		background: rgba(255, 255, 255, 0.09);
		color: #e9f5f1;
	}

	.comment {
		color: #6d8c84;
	}

	.floating-copy {
		position: absolute;
		top: 0.55rem;
		right: 0.55rem;
	}
</style>
