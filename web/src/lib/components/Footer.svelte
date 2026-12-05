<script>
	import { asset, resolve } from '$app/paths';
	import Icon from './Icon.svelte';
	import { release } from '#lib/stores/release.svelte.js';

	const year = new Date().getFullYear();
</script>

<footer class="site-footer">
	<div class="container footer-grid">
		<div class="footer-brand">
			<a class="brand" href={resolve('/')}>
				<img src={asset('assets/icon-64.png')} alt="" width="30" height="30" />
				<span>KMP WinGet<span class="accent">.</span></span>
			</a>
			<p>A fast, native WinGet GUI for Windows. Built with Kotlin Multiplatform, Compose Desktop and a small Rust helper.</p>
			<p class="fine">Not affiliated with Microsoft. WinGet is a trademark of Microsoft Corporation.</p>
			<div class="footer-badges">
				<a class="chip" href="https://github.com/StarkDroid/kmp-winget/blob/main/LICENSE" target="_blank" rel="noopener">
					AGPL-3.0
				</a>
				<span class="chip">v{release.version}</span>
				<span class="chip">Open source</span>
			</div>
		</div>

		<div class="footer-col">
			<h3>Product</h3>
			<a href={resolve('/') + '#features'}>Features</a>
			<a href={resolve('/') + '#compare'}>Compare</a>
			<a href={resolve('/') + '#screenshots'}>Screenshots</a>
			<a href={resolve('/') + '#install'}>Install</a>
			<a href={resolve('/docs/installation/')}>Documentation</a>
		</div>

		<div class="footer-col">
			<h3>Channels</h3>
			<a href={resolve('/docs/installation/#winget')}>WinGet</a>
			<a href={resolve('/docs/installation/#scoop')}>Scoop</a>
			<a href="https://github.com/StarkDroid/kmp-winget/releases/latest" target="_blank" rel="noopener">
				Direct installer
			</a>
			<a href={resolve('/docs/installation/#portable')}>Portable ZIP</a>
		</div>

		<div class="footer-col">
			<h3>Project</h3>
			<a href="https://github.com/StarkDroid/kmp-winget" target="_blank" rel="noopener">GitHub</a>
			<a href="https://github.com/StarkDroid/kmp-winget/issues" target="_blank" rel="noopener">Issues</a>
			<a href="https://github.com/StarkDroid/kmp-winget/blob/main/PUBLISHING.md" target="_blank" rel="noopener">
				Launch playbook
			</a>
			<a href={resolve('/docs/building/')}>Build from source</a>
		</div>
	</div>

	<div class="container footer-bottom">
		<span>© {year} Trishiraj. Free and open source.</span>
		<span class="footer-status">
			<span class="status-dot" aria-hidden="true"></span>
			v{release.version} · Windows 10 &amp; 11 · x64
		</span>
	</div>

	<div class="container footer-signature" aria-hidden="true">
		<span class="signature-line"></span>
		<span class="mono">KOTLIN / COMPOSE / JNA / RUST</span>
		<span class="signature-line"></span>
	</div>
</footer>

<style>
	.site-footer {
		position: relative;
		padding-top: clamp(3rem, 6vw, 4.5rem);
		border-top: 1px solid var(--border);
		background: linear-gradient(180deg, transparent, var(--surface) 100%);
	}

	.footer-grid {
		display: grid;
		grid-template-columns: minmax(0, 1.7fr) repeat(3, minmax(0, 1fr));
		gap: 2rem;
		padding-bottom: 2.6rem;
	}

	.footer-brand {
		max-width: 340px;
	}

	.brand {
		display: inline-flex;
		align-items: center;
		gap: 0.55rem;
		margin-bottom: 0.9rem;
		font-family: var(--font-display);
		font-size: 1rem;
		font-weight: 700;
		letter-spacing: -0.03em;
	}

	.brand img {
		border-radius: 7px;
	}

	.accent {
		color: var(--accent);
	}

	.footer-brand p {
		color: var(--text-muted);
		font-size: 0.82rem;
		line-height: 1.7;
	}

	.fine {
		margin-top: 0.7rem;
		color: var(--text-faint) !important;
		font-size: 0.72rem !important;
	}

	.footer-badges {
		display: flex;
		flex-wrap: wrap;
		gap: 0.4rem;
		margin-top: 1rem;
	}

	.footer-col {
		display: grid;
		align-content: start;
		gap: 0.5rem;
	}

	.footer-col h3 {
		margin-bottom: 0.25rem;
		color: var(--text);
		font-family: var(--font-mono);
		font-size: 0.66rem;
		font-weight: 600;
		letter-spacing: 0.12em;
		text-transform: uppercase;
	}

	.footer-col a {
		width: fit-content;
		color: var(--text-muted);
		font-size: 0.82rem;
		transition: color 160ms var(--ease);
	}

	.footer-col a:hover {
		color: var(--accent-strong);
	}

	.footer-bottom {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding-block: 1.2rem;
		border-top: 1px solid var(--border);
		color: var(--text-faint);
		font-size: 0.74rem;
	}

	.footer-status {
		display: inline-flex;
		align-items: center;
		gap: 0.45rem;
	}

	.status-dot {
		width: 6px;
		height: 6px;
		border-radius: 999px;
		background: var(--ok);
		box-shadow: 0 0 0 3px color-mix(in srgb, var(--ok) 16%, transparent);
	}

	.footer-signature {
		display: flex;
		align-items: center;
		gap: 1rem;
		padding-bottom: 1.6rem;
		color: var(--text-faint);
		font-size: 0.6rem;
		letter-spacing: 0.16em;
		opacity: 0.6;
	}

	.signature-line {
		flex: 1;
		height: 1px;
		background: var(--border);
	}

	@media (max-width: 880px) {
		.footer-grid {
			grid-template-columns: minmax(0, 1fr) repeat(3, minmax(0, 1fr));
			gap: 1.5rem;
		}

		.footer-brand {
			grid-column: 1 / -1;
			max-width: 420px;
		}
	}

	@media (max-width: 620px) {
		.footer-grid {
			grid-template-columns: repeat(2, minmax(0, 1fr));
		}

		.footer-bottom {
			flex-direction: column;
			align-items: flex-start;
		}

		.footer-signature {
			display: none;
		}
	}
</style>
