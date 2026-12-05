<script>
	import { asset } from '$app/paths';
	import Icon from './Icon.svelte';
	import { tilt } from '#lib/actions.js';
	import { release } from '#lib/stores/release.svelte.js';

	let light = $state(false);
</script>

<div class="hero-visual">
	<div class="glow" aria-hidden="true"></div>

	<div class="hero-window" use:tilt>
		<div class="window">
			<div class="titlebar">
				<div class="title-left">
					<img src={asset('assets/icon-32.png')} alt="" width="16" height="16" />
					<span>WinGet Package Manager</span>
				</div>
				<div class="window-controls" aria-hidden="true">
					<span class="wc-min"></span>
					<span class="wc-max"></span>
					<span class="wc-close"></span>
				</div>
			</div>

			<div class="screen">
				<img
					class="screen-img"
					class:active={!light}
					src={asset('assets/Darkmode.png')}
					alt={!light
						? 'KMP WinGet Package Manager showing installed packages and update actions in dark mode'
						: ''}
					width="960"
					height="521"
					fetchpriority="high"
				/>
				<img
					class="screen-img"
					class:active={light}
					src={asset('assets/Lightmode.png')}
					alt={light ? 'KMP WinGet Package Manager in light mode' : ''}
					width="960"
					height="521"
					loading="eager"
				/>
				<span class="screen-glare" aria-hidden="true"></span>
			</div>

			<div class="window-status">
				<span class="status-copy">
					<span class="status-dot" aria-hidden="true"></span>
					Live preview · v{release.version}
				</span>
				<div class="preview-toggle" role="group" aria-label="Preview color theme">
					<button type="button" class:active={!light} onclick={() => (light = false)}>
						<Icon name="moon" size={12} /> Dark
					</button>
					<button type="button" class:active={light} onclick={() => (light = true)}>
						<Icon name="sun" size={12} /> Light
					</button>
				</div>
			</div>
		</div>
	</div>

	<div class="floating-badge badge-left">
		<span class="badge-icon jade"><Icon name="refresh" size={15} /></span>
		<span class="badge-copy"><strong>3 updates queued</strong><small>App · Node · PowerToys</small></span>
	</div>

	<div class="floating-badge badge-right">
		<span class="badge-icon blue"><Icon name="chip" size={15} /></span>
		<span class="badge-copy"><strong>Drivers via WUA</strong><small>Windows Update Agent</small></span>
	</div>
</div>

<style>
	.hero-visual {
		position: relative;
		min-width: 0;
		padding-block: 1.4rem;
	}

	.glow {
		position: absolute;
		inset: 8% -8% 2%;
		border-radius: 40%;
		background:
			radial-gradient(60% 60% at 50% 40%, var(--accent-soft), transparent 70%),
			radial-gradient(50% 50% at 70% 65%, rgba(125, 211, 252, 0.08), transparent 70%);
		filter: blur(30px);
		pointer-events: none;
	}

	.hero-window {
		position: relative;
		transform: perspective(1500px) rotateX(var(--tilt-x, 0deg)) rotateY(var(--tilt-y, 0deg));
		transform-style: preserve-3d;
		transition: transform 700ms var(--ease);
		will-change: transform;
	}

	:global(.hero-window.is-tilting) {
		transition: transform 90ms linear;
	}

	.window {
		position: relative;
		overflow: hidden;
		border: 1px solid var(--border-strong);
		border-radius: 16px;
		background: var(--surface-solid);
		box-shadow:
			0 1px 0 rgba(255, 255, 255, 0.06) inset,
			0 40px 90px -30px rgba(0, 0, 0, 0.65),
			0 0 0 1px rgba(0, 0, 0, 0.2);
	}

	.window::before {
		content: '';
		position: absolute;
		inset: 0;
		z-index: 2;
		border-radius: inherit;
		background: radial-gradient(
			420px circle at var(--glow-x, 60%) var(--glow-y, 30%),
			rgba(255, 255, 255, 0.08),
			transparent 55%
		);
		opacity: 0;
		transition: opacity 300ms var(--ease);
		pointer-events: none;
	}

	:global(.hero-window.is-tilting) .window::before {
		opacity: 1;
	}

	.titlebar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.5rem 0.75rem;
		border-bottom: 1px solid var(--border);
		background: var(--surface-2);
	}

	.title-left {
		display: flex;
		align-items: center;
		gap: 0.5rem;
		color: var(--text-muted);
		font-size: 0.68rem;
	}

	.title-left img {
		border-radius: 3px;
	}

	.window-controls {
		display: flex;
		align-items: center;
		gap: 0.55rem;
	}

	.window-controls span {
		position: relative;
		width: 9px;
		height: 9px;
		border-radius: 999px;
		background: var(--surface-3);
	}

	.wc-close {
		background: #ff5f57 !important;
	}

	.wc-min {
		background: #febc2e !important;
	}

	.wc-max {
		background: #28c840 !important;
	}

	.screen {
		position: relative;
		aspect-ratio: 960 / 521;
		background: var(--surface-solid);
	}

	.screen-img {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		object-fit: cover;
		opacity: 0;
		transition: opacity 360ms var(--ease);
	}

	.screen-img.active {
		opacity: 1;
	}

	.screen-glare {
		position: absolute;
		inset: 0;
		background: linear-gradient(115deg, rgba(255, 255, 255, 0.08), transparent 35%);
		pointer-events: none;
	}

	.window-status {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 0.75rem;
		padding: 0.45rem 0.65rem;
		border-top: 1px solid var(--border);
		background: var(--surface-2);
	}

	.status-copy {
		display: inline-flex;
		align-items: center;
		gap: 0.4rem;
		color: var(--text-faint);
		font-family: var(--font-mono);
		font-size: 0.58rem;
		letter-spacing: 0.04em;
		text-transform: uppercase;
	}

	.status-dot {
		width: 5px;
		height: 5px;
		border-radius: 999px;
		background: var(--accent);
		box-shadow: 0 0 8px var(--accent);
	}

	.preview-toggle {
		display: flex;
		gap: 2px;
		padding: 2px;
		border: 1px solid var(--border);
		border-radius: 999px;
		background: var(--bg-soft);
	}

	.preview-toggle button {
		display: inline-flex;
		align-items: center;
		gap: 0.25rem;
		height: 24px;
		padding: 0 0.5rem;
		border: 0;
		border-radius: 999px;
		background: transparent;
		color: var(--text-faint);
		font-size: 0.62rem;
		font-weight: 600;
		transition:
			color 180ms var(--ease),
			background 180ms var(--ease);
	}

	.preview-toggle button.active {
		background: var(--surface-3);
		color: var(--text);
	}

	.floating-badge {
		position: absolute;
		z-index: 3;
		display: flex;
		align-items: center;
		gap: 0.55rem;
		padding: 0.55rem 0.7rem;
		border: 1px solid var(--border-strong);
		border-radius: 12px;
		background: color-mix(in srgb, var(--surface-solid) 82%, transparent);
		box-shadow: var(--shadow-soft);
		backdrop-filter: blur(14px);
		animation: float 7s ease-in-out infinite;
	}

	.badge-left {
		left: -2.4rem;
		top: 12%;
	}

	.badge-right {
		right: -2.2rem;
		bottom: 18%;
		animation-delay: -3.5s;
	}

	.badge-icon {
		display: grid;
		place-items: center;
		width: 30px;
		height: 30px;
		border-radius: 9px;
	}

	.badge-icon.jade {
		background: var(--accent-soft);
		color: var(--accent-strong);
	}

	.badge-icon.blue {
		background: rgba(125, 211, 252, 0.12);
		color: var(--blue);
	}

	.badge-copy {
		display: grid;
		gap: 0.05rem;
		line-height: 1.25;
	}

	.badge-copy strong {
		color: var(--text);
		font-size: 0.7rem;
		font-weight: 600;
	}

	.badge-copy small {
		color: var(--text-faint);
		font-size: 0.58rem;
	}

	@keyframes float {
		0%,
		100% {
			transform: translateY(0);
		}
		50% {
			transform: translateY(-7px);
		}
	}

	@media (max-width: 1180px) {
		.badge-left {
			left: -1rem;
		}

		.badge-right {
			right: -0.8rem;
		}
	}

	@media (max-width: 980px) {
		.floating-badge {
			display: none;
		}
	}
</style>
