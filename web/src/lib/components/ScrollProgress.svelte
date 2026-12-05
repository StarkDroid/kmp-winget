<script>
	import { onMount } from 'svelte';

	let bar;

	onMount(() => {
		let frame = 0;

		const update = () => {
			frame = 0;
			const max = document.documentElement.scrollHeight - window.innerHeight;
			const progress = max > 0 ? Math.min(window.scrollY / max, 1) : 0;
			if (bar) bar.style.transform = `scaleX(${progress})`;
		};

		const onScroll = () => {
			if (frame) return;
			frame = requestAnimationFrame(update);
		};

		update();
		window.addEventListener('scroll', onScroll, { passive: true });
		window.addEventListener('resize', onScroll);

		return () => {
			if (frame) cancelAnimationFrame(frame);
			window.removeEventListener('scroll', onScroll);
			window.removeEventListener('resize', onScroll);
		};
	});
</script>

<div class="scroll-progress" aria-hidden="true"><span bind:this={bar}></span></div>

<style>
	.scroll-progress {
		position: fixed;
		inset: 0 0 auto;
		z-index: 90;
		height: 2px;
		pointer-events: none;
	}

	span {
		display: block;
		height: 100%;
		transform: scaleX(0);
		transform-origin: 0 50%;
		background: linear-gradient(90deg, var(--accent-strong), var(--accent));
		box-shadow: 0 0 12px var(--accent-line);
	}
</style>
