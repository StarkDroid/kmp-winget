/**
 * Scroll reveal. The markup already carries `data-reveal`, and the inline head
 * script adds `html.js`, so content stays visible when JavaScript is unavailable.
 */
export function reveal(node) {
	const reduced =
		typeof window !== 'undefined' &&
		window.matchMedia('(prefers-reduced-motion: reduce)').matches;

	if (reduced || typeof IntersectionObserver === 'undefined') {
		node.classList.add('is-visible');
		return;
	}

	const observer = new IntersectionObserver(
		(entries) => {
			for (const entry of entries) {
				if (!entry.isIntersecting) continue;
				node.classList.add('is-visible');
				observer.unobserve(node);
			}
		},
		{ rootMargin: '0px 0px -8% 0px', threshold: 0.08 }
	);

	observer.observe(node);
	return {
		destroy() {
			observer.disconnect();
		}
	};
}

/** Pointer-follow spotlight used by cards and panels. */
export function spotlight(node) {
	let frame = 0;

	function update(event) {
		if (frame) return;
		frame = requestAnimationFrame(() => {
			frame = 0;
			const bounds = node.getBoundingClientRect();
			const x = ((event.clientX - bounds.left) / bounds.width) * 100;
			const y = ((event.clientY - bounds.top) / bounds.height) * 100;
			node.style.setProperty('--spot-x', `${x}%`);
			node.style.setProperty('--spot-y', `${y}%`);
		});
	}

	function enter() {
		node.classList.add('is-spotlit');
	}

	function leave() {
		node.classList.remove('is-spotlit');
		if (frame) {
			cancelAnimationFrame(frame);
			frame = 0;
		}
	}

	node.addEventListener('pointermove', update);
	node.addEventListener('pointerenter', enter);
	node.addEventListener('pointerleave', leave);

	return {
		destroy() {
			if (frame) cancelAnimationFrame(frame);
			node.removeEventListener('pointermove', update);
			node.removeEventListener('pointerenter', enter);
			node.removeEventListener('pointerleave', leave);
		}
	};
}

/** Subtle 3D tilt for the hero mockup. Disabled for touch and reduced motion. */
export function tilt(node) {
	if (typeof window === 'undefined') return;
	const finePointer = window.matchMedia('(pointer: fine)').matches;
	const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
	if (!finePointer || reduced) return;

	let frame = 0;
	let bounds;

	function measure() {
		bounds = node.getBoundingClientRect();
	}

	function update(event) {
		if (!bounds) measure();
		if (frame) return;
		frame = requestAnimationFrame(() => {
			frame = 0;
			const x = (event.clientX - bounds.left) / bounds.width;
			const y = (event.clientY - bounds.top) / bounds.height;
			node.style.setProperty('--tilt-y', `${(x - 0.5) * 7}deg`);
			node.style.setProperty('--tilt-x', `${(0.5 - y) * 7}deg`);
			node.style.setProperty('--glow-x', `${x * 100}%`);
			node.style.setProperty('--glow-y', `${y * 100}%`);
		});
	}

	function enter() {
		measure();
		node.classList.add('is-tilting');
	}

	function leave() {
		node.classList.remove('is-tilting');
		node.style.setProperty('--tilt-y', '0deg');
		node.style.setProperty('--tilt-x', '0deg');
	}

	node.addEventListener('pointerenter', enter);
	node.addEventListener('pointermove', update);
	node.addEventListener('pointerleave', leave);
	window.addEventListener('resize', measure);

	return {
		destroy() {
			if (frame) cancelAnimationFrame(frame);
			node.removeEventListener('pointerenter', enter);
			node.removeEventListener('pointermove', update);
			node.removeEventListener('pointerleave', leave);
			window.removeEventListener('resize', measure);
		}
	};
}
