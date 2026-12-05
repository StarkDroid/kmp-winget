<script>
	import { SITE } from '#lib/data/site.js';

	let {
		title,
		description = SITE.description,
		path = '/',
		image = '/assets/Darkmode.png',
		type = 'website',
		noindex = false
	} = $props();

	const canonical = $derived(`${SITE.baseUrl}${path === '/' ? '/' : path}`);
	const socialImage = $derived(image.startsWith('http') ? image : `${SITE.baseUrl}${image}`);
</script>

<svelte:head>
	<title>{title}</title>
	<meta name="description" content={description} />
	<link rel="canonical" href={canonical} />
	{#if noindex}
		<meta name="robots" content="noindex, nofollow" />
	{/if}

	<meta property="og:type" content={type} />
	<meta property="og:site_name" content={SITE.name} />
	<meta property="og:title" content={title} />
	<meta property="og:description" content={description} />
	<meta property="og:url" content={canonical} />
	<meta property="og:image" content={socialImage} />
	<meta property="og:image:alt" content="KMP WinGet Package Manager" />

	<meta name="twitter:card" content="summary_large_image" />
	<meta name="twitter:title" content={title} />
	<meta name="twitter:description" content={description} />
	<meta name="twitter:image" content={socialImage} />
</svelte:head>
