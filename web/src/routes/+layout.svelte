<script>
	import '../app.css';
	import { onMount } from 'svelte';
	import Header from '#lib/components/Header.svelte';
	import Footer from '#lib/components/Footer.svelte';
	import CommandPalette from '#lib/components/CommandPalette.svelte';
	import ScrollProgress from '#lib/components/ScrollProgress.svelte';
	import Toast from '#lib/components/Toast.svelte';
	import { initTheme } from '#lib/stores/theme.svelte.js';

	let { children } = $props();

	onMount(() => {
		initTheme();
	});
</script>

<svelte:head>
	<meta name="theme-color" content="#050d0c" />
</svelte:head>

<a class="skip-link" href="#main">Skip to content</a>
<ScrollProgress />
<Header />
<main id="main">{@render children()}</main>
<Footer />
<CommandPalette />
<Toast />
