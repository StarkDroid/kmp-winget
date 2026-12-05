<script>
	import Icon from './Icon.svelte';
	import { toggleTheme } from '#lib/stores/theme.svelte.js';
</script>

<button
	class="icon-button theme-toggle"
	type="button"
	onclick={toggleTheme}
	aria-label="Switch color theme"
	title="Switch color theme"
>
	<span class="theme-icon theme-sun"><Icon name="sun" size={17} /></span>
	<span class="theme-icon theme-moon"><Icon name="moon" size={17} /></span>
</button>

<style>
	.theme-toggle {
		position: relative;
		overflow: hidden;
	}

	.theme-icon {
		position: absolute;
		display: grid;
		place-items: center;
		transition:
			transform 420ms var(--ease-spring),
			opacity 300ms var(--ease);
	}

	:global(:root[data-theme='dark']) .theme-sun,
	:global(:root[data-theme='light']) .theme-moon {
		transform: translateY(18px) rotate(45deg);
		opacity: 0;
	}

	:global(:root[data-theme='dark']) .theme-moon,
	:global(:root[data-theme='light']) .theme-sun {
		transform: translateY(0) rotate(0);
		opacity: 1;
	}
</style>
