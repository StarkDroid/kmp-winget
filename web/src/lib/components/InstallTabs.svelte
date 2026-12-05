<script>
	import Icon from './Icon.svelte';
	import CodeBlock from './CodeBlock.svelte';
	import { installers } from '#lib/data/content.js';
	import { downloadHref, release } from '#lib/stores/release.svelte.js';

	let activeId = $state('installer');
	const method = $derived(installers.find((item) => item.id === activeId) ?? installers[0]);
</script>

<div class="install-widget">
	<div class="install-tabs" role="tablist" aria-label="Installation methods">
		{#each installers as item (item.id)}
			<button
				type="button"
				class="install-tab"
				class:active={item.id === activeId}
				role="tab"
				aria-selected={item.id === activeId}
				tabindex={item.id === activeId ? 0 : -1}
				onclick={() => (activeId = item.id)}
			>
				<span class="tab-icon"><Icon name={item.icon} size={17} /></span>
				<span class="tab-label">{item.tab}</span>
				{#if item.id === 'installer'}<span class="tab-flag">Recommended</span>{/if}
			</button>
		{/each}
	</div>

	<div class="install-panel" role="tabpanel" aria-live="polite">
		<div class="panel-copy">
			<span class="panel-kicker">
				<Icon name={method.icon} size={13} />
				{method.tab}
			</span>
			<h3>{method.title}</h3>
			<p>{method.description}</p>

			{#if method.note}
				<p class="panel-note">
					{method.note}
					{#if method.noteHref}
						<a href={method.noteHref} target="_blank" rel="noopener">
							{method.noteLabel} <Icon name="arrow-up-right" size={12} />
						</a>
					{/if}
				</p>
			{/if}

			<div class="panel-meta">
				<span class="chip"><Icon name="check" size={11} /> v{release.version}</span>
				<span class="chip">x64</span>
				<span class="chip">Windows 10 &amp; 11</span>
			</div>
		</div>

		<div class="panel-body">
			{#if method.code}
				<CodeBlock code={method.code} label="PowerShell" />
				{#if method.secondaryCode}
					<div class="secondary-code">
						<CodeBlock code={method.secondaryCode} label="Later" showHeader={false} />
					</div>
				{/if}
			{/if}

			{#if method.actions}
				<div class="action-list" class:single={method.actions.length === 1}>
					{#each method.actions as action (action.label)}
						<a
							class="button button-block"
							class:button-primary={action.variant === 'primary'}
							class:button-secondary={action.variant !== 'primary'}
							href={downloadHref(action.asset)}
							rel="noopener"
						>
							<Icon name={action.icon} size={16} />
							{action.label}
						</a>
					{/each}
				</div>
				<p class="hash-note">
					SHA-256 checksums are attached to every release.
					<a href="https://github.com/StarkDroid/kmp-winget/releases/latest" target="_blank" rel="noopener">
						Open release page
					</a>
				</p>
			{/if}
		</div>
	</div>
</div>

<style>
	.install-widget {
		display: grid;
		gap: 1rem;
	}

	.install-tabs {
		display: grid;
		grid-template-columns: repeat(4, minmax(0, 1fr));
		gap: 0.55rem;
	}

	.install-tab {
		position: relative;
		display: flex;
		align-items: center;
		gap: 0.55rem;
		padding: 0.6rem 0.7rem;
		border: 1px solid var(--border);
		border-radius: 12px;
		background: var(--surface);
		color: var(--text-muted);
		font-size: 0.8rem;
		font-weight: 500;
		text-align: left;
		transition:
			border-color 180ms var(--ease),
			background 180ms var(--ease),
			color 180ms var(--ease),
			transform 180ms var(--ease);
	}

	.install-tab:hover {
		border-color: var(--border-strong);
		color: var(--text);
		transform: translateY(-1px);
	}

	.install-tab.active {
		border-color: var(--accent-line);
		background: var(--accent-soft);
		color: var(--text);
		box-shadow: 0 0 0 1px var(--accent-line);
	}

	.tab-icon {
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

	.install-tab.active .tab-icon {
		border-color: var(--accent-line);
		background: var(--surface-solid);
	}

	.tab-label {
		min-width: 0;
	}

	.tab-flag {
		position: absolute;
		top: -7px;
		right: 8px;
		padding: 0.08rem 0.35rem;
		border: 1px solid var(--accent-line);
		border-radius: 999px;
		background: var(--accent);
		color: var(--accent-ink);
		font-family: var(--font-mono);
		font-size: 0.5rem;
		font-weight: 700;
		letter-spacing: 0.06em;
		text-transform: uppercase;
	}

	.install-panel {
		display: grid;
		grid-template-columns: minmax(0, 0.95fr) minmax(0, 1.05fr);
		gap: clamp(1.5rem, 4vw, 3rem);
		padding: clamp(1.2rem, 3vw, 2rem);
		border: 1px solid var(--border);
		border-radius: var(--radius);
		background:
			radial-gradient(600px 300px at 100% 0%, var(--accent-soft), transparent 70%),
			var(--surface);
		box-shadow: var(--shadow-soft);
		backdrop-filter: blur(14px);
	}

	.panel-copy {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: 0.7rem;
	}

	.panel-kicker {
		display: inline-flex;
		align-items: center;
		gap: 0.4rem;
		color: var(--accent-strong);
		font-family: var(--font-mono);
		font-size: 0.64rem;
		font-weight: 600;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.panel-copy h3 {
		color: var(--text);
		font-size: clamp(1.25rem, 2.4vw, 1.65rem);
	}

	.panel-copy > p {
		max-width: 46ch;
		color: var(--text-muted);
		font-size: 0.9rem;
	}

	.panel-note {
		padding: 0.65rem 0.8rem;
		border-left: 2px solid var(--accent-line);
		border-radius: 0 8px 8px 0;
		background: var(--accent-soft);
		color: var(--text-muted) !important;
		font-size: 0.78rem !important;
	}

	.panel-note a {
		display: inline-flex;
		align-items: center;
		gap: 0.2rem;
		color: var(--accent-strong);
		font-weight: 600;
	}

	.panel-meta {
		display: flex;
		flex-wrap: wrap;
		gap: 0.35rem;
		margin-top: auto;
		padding-top: 0.4rem;
	}

	.panel-body {
		display: flex;
		flex-direction: column;
		gap: 0.8rem;
		justify-content: center;
		min-width: 0;
	}

	.secondary-code {
		opacity: 0.9;
	}

	.action-list {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: 0.55rem;
	}

	.action-list.single {
		grid-template-columns: 1fr;
	}

	.hash-note {
		color: var(--text-faint);
		font-size: 0.72rem;
	}

	.hash-note a {
		color: var(--text-muted);
		text-decoration: underline;
		text-decoration-color: var(--border-strong);
		text-underline-offset: 0.2em;
	}

	.hash-note a:hover {
		color: var(--accent-strong);
	}

	@media (max-width: 860px) {
		.install-panel {
			grid-template-columns: 1fr;
		}
	}

	@media (max-width: 640px) {
		.install-tabs {
			grid-template-columns: repeat(2, minmax(0, 1fr));
		}

		.tab-flag {
			display: none;
		}

		.action-list {
			grid-template-columns: 1fr;
		}
	}
</style>
