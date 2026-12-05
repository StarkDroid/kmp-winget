<script>
	import { resolve } from '$app/paths';
	import { page } from '$app/state';
	import Icon from '#lib/components/Icon.svelte';
	import Seo from '#lib/components/Seo.svelte';

	const status = $derived(page.status ?? 404);
	const base = import.meta.env.BASE_URL.replace(/\/$/, '');
	const canonicalPath = $derived(
		page.url.pathname.startsWith(base) ? page.url.pathname.slice(base.length) || '/' : page.url.pathname
	);
	const message = $derived(
		status === 404
			? 'That page does not exist. It may have moved when the docs were rebuilt.'
			: page.error?.message || 'Something went wrong while rendering this page.'
	);
</script>

<Seo
	title={`${status} — KMP WinGet`}
	description="The requested page could not be found."
	path={canonicalPath}
	noindex
/>

<section class="error-shell">
	<div class="container error-inner">
		<span class="error-code mono">{status}</span>
		<h1>{status === 404 ? 'Nothing here.' : 'That did not work.'}</h1>
		<p>{message}</p>
		<div class="error-actions">
			<a class="button button-primary" href={resolve('/')}>
				<Icon name="arrow-left" size={16} />
				Back to the homepage
			</a>
			<a class="button button-secondary" href={resolve('/docs/')}>
				<Icon name="book" size={16} />
				Browse the docs
			</a>
		</div>
		<p class="error-hint">
			Looking for something specific? Press <kbd>Ctrl</kbd> + <kbd>K</kbd> to search the docs
			and actions.
		</p>
	</div>
</section>

<style>
	.error-shell {
		display: grid;
		place-items: center;
		min-height: 62vh;
		padding-block: clamp(3rem, 10vw, 7rem);
	}

	.error-inner {
		max-width: 640px;
		text-align: center;
	}

	.error-code {
		display: inline-block;
		margin-bottom: 0.8rem;
		padding: 0.2rem 0.6rem;
		border: 1px solid var(--border);
		border-radius: 999px;
		color: var(--accent-strong);
		font-size: 0.7rem;
		letter-spacing: 0.12em;
	}

	h1 {
		font-size: clamp(2.2rem, 6vw, 3.4rem);
	}

	p {
		max-width: 48ch;
		margin: 0.9rem auto 0;
		color: var(--text-muted);
		font-size: 0.95rem;
	}

	.error-actions {
		display: flex;
		flex-wrap: wrap;
		justify-content: center;
		gap: 0.6rem;
		margin-top: 1.8rem;
	}

	.error-hint {
		margin-top: 1.6rem;
		color: var(--text-faint);
		font-size: 0.78rem;
	}

	kbd {
		padding: 0.1rem 0.3rem;
		border: 1px solid var(--border);
		border-radius: 4px;
		background: var(--surface-2);
		font-family: var(--font-mono);
		font-size: 0.68rem;
	}
</style>
