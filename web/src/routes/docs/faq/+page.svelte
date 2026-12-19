<script>
	import { resolve } from '$app/paths';
	import Seo from '#lib/components/Seo.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import { FAQ } from '#lib/data/docs.js';
	import { SITE } from '#lib/data/site.js';

	const groups = [
		{
			id: 'general',
			title: 'General',
			items: [
				{
					q: 'Is KMP WinGet free?',
					a: 'Yes. It is open source under AGPL-3.0 with no paid tier, account or subscription. You can read the source, build it yourself and share it under the same licence.'
				},
				{
					q: 'Is this an app store?',
					a: 'No. It manages software that is already installed on your PC. To discover and install something new, use winget search or the WinGet CLI.'
				},
				{
					q: 'Does it replace WinGet?',
					a: 'No — it is a native front end for the real winget.exe. Every operation runs through the CLI with the non-interactive safety flags set for you.'
				},
				{
					q: 'Which Windows versions are supported?',
					a: 'Windows 10 version 1809 or newer and Windows 11, on x64. WinGet must be available on PATH.'
				}
			]
		},
		{
			id: 'installing',
			title: 'Installing and updating',
			items: [
				{
					q: 'Do I need Java?',
					a: 'No. The installer bundles a trimmed Java runtime and the native helper is compiled into the app.'
				},
				{
					q: 'Why does Windows show an unknown publisher?',
					a: 'Release builds are not code-signed yet, so SmartScreen may warn. Verify the SHA-256 against the release notes, then choose More info → Run anyway.'
				},
				{
					q: 'How do I update the app itself?',
					a: 'Open the in-app update dialog to check GitHub Releases, or update through the channel you installed with: scoop update kmpwinget or a fresh MSI.'
				}
			]
		},
		{
			id: 'packages',
			title: 'Packages',
			items: [
				{
					q: 'Why does a local app show an update?',
					a: 'The registry scanner found the installed version and the catalogue resolver matched it to a WinGet package with a strictly newer version. Check the matched identifier before updating.'
				},
				{
					q: 'Why is an update badge missing when a new version exists?',
					a: 'The badge only appears when VersionComparator confirms the available version is newer. If the vendor uses an unusual version format, the comparison may treat it as equal or older.'
				},
				{
					q: 'What happens to the output of an operation?',
					a: 'Every install, upgrade and uninstall streams stdout and stderr into a live log drawer. Nothing is hidden behind a spinner.'
				},
				{
					q: 'Can I update several packages at once?',
					a: 'Yes. Select rows and queue them; the background queue processes each package and reports its result.'
				}
			]
		},
		{
			id: 'drivers',
			title: 'Drivers',
			items: [
				{
					q: 'Why not use WinGet for drivers?',
					a: 'WinGet is an application package manager and has no driver catalogue. Installed drivers come from the Windows Driver Store, and updates come from the Windows Update Agent.'
				},
				{
					q: 'Why does installing a driver ask for UAC?',
					a: 'Driver installation changes the Driver Store and device configuration, which requires administrator rights. The app does not silently elevate.'
				},
				{
					q: 'Can I remove an old driver package?',
					a: 'Yes, from the Drivers tab. Be careful: deleting an active driver can break hardware until a compatible driver is installed again.'
				},
				{
					q: 'Why does temperature show N/A?',
					a: 'Temperature is best-effort through Intel IGCL. Unsupported GPUs return no reading, and the app shows N/A instead of a fabricated value.'
				}
			]
		},
		{
			id: 'cleanup',
			title: 'Cleanup',
			items: [
				{
					q: 'Will cleanup delete files permanently?',
					a: 'No. Confirmed file items are moved to the Recycle Bin, and registry entries are exported to a restorable .reg backup before removal. Protected paths, reparse points and system directories are skipped.'
				},
				{
					q: 'Is registry cleaning safe?',
					a: 'It only flags references whose executable or folder no longer exists (orphaned uninstall entries, dead startup commands, stale SharedDLLs/MuiCache/App Paths entries), backs every entry up to a .reg file first, and waits for your explicit selection. Machine-wide entries may require administrator rights; anything that cannot be backed up is left untouched.'
				},
				{
					q: 'What are leftover drivers?',
					a: 'Driver packages still in the Windows Driver Store after their app or device is gone, plus driver services pointing at missing .sys files. Microsoft/inbox drivers and packages bound to connected hardware are skipped. Removal goes through Windows PnP (device instance first, then the package), needs administrator rights, and cannot be undone from the Recycle Bin — reinstall the vendor driver if you reconnect the hardware.'
				},
				{
					q: 'What do the safety tags mean?',
					a: 'Safe means old and unused. Recently used means modified inside the category threshold. In use means a running process references a path inside the item.'
				},
				{
					q: 'Why did the scan find nothing?',
					a: 'The scanner is conservative. Try the other mode, a different drive, or accept that the machine may genuinely be tidy.'
				},
				{
					q: 'What if an app breaks after cleanup?',
					a: 'Restore the folder from the Recycle Bin before doing anything else. The safety score is a guide, not a guarantee.'
				}
			]
		},
		{
			id: 'privacy',
			title: 'Privacy',
			items: [
				{
					q: 'Does it collect telemetry?',
					a: 'No analytics, tracking or accounts. Network traffic comes from WinGet operations, Windows Update Agent driver calls and the GitHub release check you trigger.'
				},
				{
					q: 'Where are settings stored?',
					a: 'Locally for the current Windows user. Nothing is synced or uploaded.'
				},
				{
					q: 'Can I audit the code?',
					a: 'Yes. The Kotlin app, Rust helper and this website are all open source under AGPL-3.0.'
				}
			]
		}
	];
</script>

<Seo title="FAQ — KMP WinGet Docs" description={FAQ.description} path="/docs/faq/" />

<p>
	Short answers to the questions that come up most often. If yours is not here, check
	<a href={resolve('/docs/troubleshooting/')}>Troubleshooting</a> or open an issue.
</p>

{#each groups as group (group.id)}
	<h2 id={group.id}>{group.title}</h2>
	<div class="faq">
		{#each group.items as item (item.q)}
			<details>
				<summary>
					<span>{item.q}</span>
					<span class="plus" aria-hidden="true"><Icon name="chevron-down" size={16} /></span>
				</summary>
				<p>{item.a}</p>
			</details>
		{/each}
	</div>
{/each}

<div class="callout">
	<Icon name="help" size={16} />
	<div>
		<strong>Still stuck?</strong>
		Open an issue on <a href={SITE.issues} target="_blank" rel="noopener">GitHub</a> with your
		Windows build, app version and the operation log.
	</div>
</div>

<style>
	.faq {
		display: grid;
		gap: 0.5rem;
		margin: 0.8rem 0 1.6rem;
	}

	details {
		border: 1px solid var(--border);
		border-radius: 10px;
		background: var(--surface);
		transition:
			border-color 180ms var(--ease),
			background 180ms var(--ease);
	}

	details[open] {
		border-color: var(--border-strong);
		background: var(--surface-2);
	}

	summary {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.8rem 0.95rem;
		color: var(--text);
		font-size: 0.86rem;
		font-weight: 500;
		cursor: pointer;
		list-style: none;
	}

	summary::-webkit-details-marker {
		display: none;
	}

	.plus {
		display: grid;
		place-items: center;
		width: 22px;
		height: 22px;
		flex: none;
		border: 1px solid var(--border);
		border-radius: 999px;
		color: var(--text-faint);
		transition:
			transform 200ms var(--ease),
			color 200ms var(--ease),
			border-color 200ms var(--ease);
	}

	details[open] .plus {
		transform: rotate(180deg);
		color: var(--accent-strong);
		border-color: var(--accent-line);
	}

	details p {
		padding: 0 0.95rem 0.9rem;
		color: var(--text-muted);
		font-size: 0.82rem;
	}
</style>
