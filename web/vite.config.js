import adapter from '@sveltejs/adapter-static';
import { sveltekit } from '@sveltejs/kit/vite';
import { defineConfig } from 'vite';

/**
 * The site is published to a GitHub project page, so every generated link and
 * asset URL needs the repository base path. Keeping it in one place also makes
 * local previews predictable: http://localhost:5173/kmp-winget/
 */
const base = '/kmp-winget';

export default defineConfig({
	plugins: [
		sveltekit({
			compilerOptions: {
				runes: ({ filename }) =>
					filename.split(/[/\\]/).includes('node_modules') ? undefined : true
			},
			adapter: adapter({
				pages: 'build',
				assets: 'build',
				fallback: '404.html',
				strict: true
			}),
			paths: {
				base,
				relative: false
			},
			prerender: {
				entries: ['*'],
				handleHttpError: 'warn'
			}
		})
	]
});
