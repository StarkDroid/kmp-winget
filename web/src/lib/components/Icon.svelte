<script>
	import { icons } from './icons.js';

	let { name = 'info', size = 20, stroke = 1.7, class: className = '' } = $props();
	const icon = $derived(icons[name] ?? icons.info);
</script>

<svg
	class={className}
	width={size}
	height={size}
	viewBox="0 0 24 24"
	fill={icon.filled ? 'currentColor' : 'none'}
	stroke={icon.filled ? 'none' : 'currentColor'}
	stroke-width={stroke}
	stroke-linecap="round"
	stroke-linejoin="round"
	aria-hidden="true"
	focusable="false"
>
	{@html icon.body}
</svg>
