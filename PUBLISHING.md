# Publishing & Launch Playbook

A practical operating manual for shipping **KMP WinGet Package Manager** — where to publish, when to publish, and exactly what to say.

---

## 0. The 30-second pitch

| | |
| :--- | :--- |
| **Product** | KMP WinGet Package Manager |
| **What it is** | A fast, native GUI for the Windows Package Manager (WinGet) with app updates, Windows Update driver updates, cleanup, complete uninstall and live system telemetry. |
| **Who it is for** | Windows 10/11 users who like the idea of WinGet but not the terminal; developers and power users who want a cleaner maintenance workflow; Kotlin/Compose developers curious about a serious desktop app. |
| **Why it is different** | It is not a skin over `winget list`. It adds registry-based discovery for non-WinGet apps, Windows Update driver resolution, safety-scored cleanup, app-data removal and force-remove — in one native window. |
| **Proof** | 17+ GitHub stars, 100% local processing, AGPL-3.0 source, signed installers, WinGet + Scoop manifests. |
| **Links** | [Landing page](https://starkdroid.github.io/kmp-winget/) · [GitHub](https://github.com/StarkDroid/kmp-winget) · [Releases](https://github.com/StarkDroid/kmp-winget/releases) |

---

## 1. Fixed facts (use these everywhere)

- **Name:** KMP WinGet Package Manager
- **Short name / moniker:** `kmpwinget`
- **Current version:** `2.3.0`
- **License:** AGPL-3.0
- **Platform:** Windows 10 (1809+) and Windows 11, x64
- **Price:** Free, no account, no telemetry
- **WinGet ID:** `Trishiraj.KMPWinGet`
- **Scoop package:** `kmpwinget` from the `starkdroid` bucket
- **Repo description (≤160 chars):** `A fast, native WinGet GUI for Windows 10/11 — app and driver updates, cleanup, complete uninstall and system telemetry. Built with Kotlin Multiplatform.`
- **Topics:** `winget`, `windows`, `package-manager`, `kotlin`, `kotlin-multiplatform`, `compose-multiplatform`, `desktop-app`, `gui`, `drivers`, `cleanup`

### Taglines

Pick one per channel; do not reuse the same line everywhere on the same day.

| Use | Copy |
| :--- | :--- |
| **Primary** | WinGet, finally worth looking at. |
| **Product Hunt (≤60 chars)** | A fast, native WinGet GUI for Windows |
| **Show HN** | Show HN: KMP WinGet – A native GUI for Windows Package Manager |
| **Reddit** | I built a native GUI for WinGet that also handles driver updates and leftover app data |
| **One-liner** | The Windows package manager, minus the terminal. |
| **Benefit-led** | Install, update, clean and inspect your PC without opening PowerShell. |
| **Developer-led** | A serious Compose Multiplatform desktop app, built around Win32 and WinGet. |

---

## 2. Copy bank

### X / Bluesky / Mastodon thread

> WinGet finally has a face.
>
> Meet KMP WinGet — a native Windows package manager GUI built with Kotlin + Compose.
>
> • Apps and updates, including local EXE/MSI installs
> • Driver updates straight from Windows Update
> • Safe cleanup and complete uninstalls
> • Live CPU, RAM, GPU and storage
>
> Free, open source, no telemetry.
> https://starkdroid.github.io/kmp-winget/

Follow-up post:

> The part I care about most: when an app's own uninstaller is broken, KMP WinGet can still remove it — with an explicit opt-in, protected-path checks, and the install folder moved to the Recycle Bin instead of being deleted outright.

### LinkedIn

> I kept bouncing between WinGet, Add/Remove Programs, Windows Update and three different cleanup tools to do one simple job: keep a Windows machine tidy.
>
> So I built KMP WinGet Package Manager — a native desktop GUI for WinGet using Kotlin Multiplatform and Compose.
>
> It handles app discovery, updates, Windows Update driver packages, safety-scored cleanup, complete uninstalls and live system telemetry in one window. Everything runs locally. No account, no analytics, no cloud.
>
> The 2.3.0 release is available as a signed MSI, on WinGet, and through Scoop.
>
> Landing page: https://starkdroid.github.io/kmp-winget/
> Source: https://github.com/StarkDroid/kmp-winget
>
> #Windows #Kotlin #ComposeMultiplatform #OpenSource #WinGet

### Show HN

> **Title:** Show HN: KMP WinGet – A native GUI for Windows Package Manager
>
> **Body:**
> I use WinGet constantly, but the CLI is not a great place to review what is installed, compare versions, or clean up afterwards. KMP WinGet is a native Compose Desktop front end for it, written in Kotlin.
>
> A few things it does beyond wrapping `winget list`:
> - Scans the Windows registry for EXE/MSI installs, matches them to WinGet IDs, and compares versions semantically.
> - Enumerates the Windows Driver Store and resolves available driver packages through the Windows Update Agent, then installs them in-app with UAC.
> - Finds leftover app-data folders and empty folder chains, scores them Safe / Recently Used / In Use, and moves confirmed items to the Recycle Bin.
> - Runs the vendor uninstaller first, falls back to WinGet, and offers an opt-in force-remove for packages that refuse to uninstall.
> - Live CPU/RAM/GPU/network telemetry and disk breakdown.
>
> No account, no telemetry; the only network calls are WinGet operations and the GitHub update check. AGPL-3.0.
>
> https://starkdroid.github.io/kmp-winget/
>
> Happy to answer questions about the Win32/JNA interop, the Rust helper, or packaging a Compose app for Windows.

### Reddit (r/windows)

> **Title:** I built a native GUI for WinGet that also handles driver updates and leftover app data
>
> **Body:**
> I got tired of jumping between WinGet, Windows Update and Disk Cleanup, so I built KMP WinGet Package Manager — a desktop GUI for WinGet written in Kotlin with Compose.
>
> What it does:
> - Lists WinGet, MS Store and local EXE/MSI apps in one list, with update detection.
> - Finds driver updates through the Windows Update Agent and installs them inside the app.
> - Scans for leftover app-data folders and empty folders, scores them by safety, and sends confirmed items to the Recycle Bin.
> - Uninstalls with the vendor uninstaller first, WinGet second, and an opt-in force-remove if both fail.
> - Shows live CPU/RAM/GPU/storage stats.
>
> It is free and open source (AGPL-3.0). No account and no telemetry.
>
> Download: https://github.com/StarkDroid/kmp-winget/releases/latest
> Site: https://starkdroid.github.io/kmp-winget/
>
> I would genuinely appreciate feedback on the uninstall and cleanup flows — those are the parts where being conservative matters most.

### dev.to / Hashnode / personal blog

**Title options:**

- *Building a native WinGet GUI with Kotlin Multiplatform and Compose*
- *What WinGet does not do (and what I built to fix it)*
- *Shipping a Compose Desktop app: MSI, WinGet, Scoop and a landing page*

**Outline:**

1. Why a GUI for WinGet, and why not Electron.
2. Architecture: Clean Architecture + MVI, `WinGetExecutor`, JNA registry scanner.
3. The hard part: matching local EXE/MSI installs to WinGet IDs and comparing versions.
4. Driver updates: why WinGet has no driver catalogue and how WUA fills the gap.
5. Cleanup safety: running-process checks, modification time, protected paths, Recycle Bin.
6. Uninstall completeness: vendor uninstaller → WinGet → opt-in force remove.
7. Packaging: jpackage MSI, Rust sidecar, WinGet manifest, Scoop portable ZIP.
8. What I would do differently.

End with a clear link and a call for feedback, not a hard sell.

### Press email

> **Subject:** A native WinGet GUI for Windows (free, open source, no telemetry)
>
> Hi [Name],
>
> I am the developer of KMP WinGet Package Manager, a native Windows desktop front end for WinGet built with Kotlin Multiplatform and Compose.
>
> It is not another package list wrapper: it discovers local EXE/MSI installs and matches them to WinGet, resolves driver updates through the Windows Update Agent, scores leftover app-data and empty folders before sending them to the Recycle Bin, and offers a guarded force-remove for apps whose uninstallers fail.
>
> The 2.3.0 release is a signed MSI, a portable ZIP and a WinGet/Scoop package. No account, no analytics, AGPL-3.0.
>
> Landing page: https://starkdroid.github.io/kmp-winget/
> Press assets: `static/` in the repository
>
> If it is useful for a story or a roundup, I can provide a short demo video or answer technical questions. Happy to send a review copy.
>
> Thanks,
> Trishiraj

---

## 3. Where to publish

| Channel | Why it matters | Format | Best time | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **GitHub Releases** | Source of truth, checksums, changelog | Release + assets | Immediately | Always the canonical download link. |
| **WinGet** | Reach users already using the package manager | Manifest PR to `microsoft/winget-pkgs` | Submit before launch | Review usually takes 1–5 business days. Use `Trishiraj.KMPWinGet`. |
| **Scoop** | Portable install, developer audience | Manifest in your bucket | Immediately | You own the bucket, so it is live as soon as you push. |
| **Landing page** | Converts curiosity into installs | GitHub Pages | Before launch | https://starkdroid.github.io/kmp-winget/ |
| **Product Hunt** | Consumer + maker attention | Launch post | Tue–Thu, 12:01 AM PT | Prepare gallery, tagline, first comment, and 5–10 supporters who will genuinely try it. |
| **Hacker News** | Technical credibility, long tail | `Show HN` | Tue–Thu, 6:00–9:00 AM PT | Plain text, no marketing language, answer every technical question. |
| **r/windows** | Core audience | Screenshot + story | Tue–Thu, 8:00–11:00 AM ET | Read the self-promotion rules first; participate before posting. |
| **r/Windows11** | Same, newer OS | Screenshot + short post | Tue–Thu, 9:00 AM ET | Do not post the same day as r/windows. |
| **r/software** | Tool discovery | Short post | Wed–Thu | Follow the 9:1 self-promotion guidance. |
| **r/kotlin / r/JetBrains** | Developer audience | Technical post | Wed–Fri | Lead with architecture, not downloads. |
| **r/opensource / r/coolgithubprojects** | Open-source discovery | Repo link | Weekday morning | Low effort, low risk; space it out. |
| **AlternativeTo** | Long-tail search traffic | App listing | Any time | Add screenshots, features, license, and alternatives. |
| **Lobsters** | Technical audience | Link + short note | Weekday morning | Invite-only; keep it factual. |
| **dev.to / Hashnode / Medium** | SEO and developer reach | Article | 2–3 days before launch | Canonical link back to the landing page. |
| **X / Bluesky / Mastodon** | Fast feedback loop | Thread + demo GIF | 8:00–10:00 AM ET | Pin the thread; reply with details. |
| **LinkedIn** | Professional reach | Story post | Tue–Thu, 8:00–10:00 AM ET | Tag Kotlin/Compose communities, not influencers. |
| **Kotlin Weekly / JetBrains** | Highly targeted | Submission form | By Sunday for Wednesday | Mention KMP + Compose Desktop. |
| **Windows press** (Neowin, Windows Central, Ghacks, BetaNews, MajorGeeks) | Mainstream reach | Email pitch | Tue–Thu, 7:00–9:00 AM ET | One follow-up after 5 business days, then stop. |
| **Discord / Telegram** | Real-time feedback | Demo + link | Whenever active | Ask mods first; never drop links unsolicited. |
| **YouTube / Shorts** | Visual proof | 30–60s demo | With launch | Show one full task: find update → install → clean. |
| **Awesome lists** | Durable discovery | PR | After launch | `awesome-winget`, `awesome-kotlin`, `awesome-compose-desktop`. |

### Subreddit rules that matter

- **r/windows** and **r/Windows11** remove drive-by self-promotion. Comment on other posts for at least a week before posting your own.
- **r/software** requires the tool to be free of bundled offers and clearly described; link the source.
- **r/kotlin** prefers technical content. A post titled "I made a thing" with no architecture detail will underperform.
- **r/opensource** and **r/coolgithubprojects** are lower-traffic but tolerant of repo links.

---

## 4. Launch calendar

### Option A — ship now (December 2026)

December is quieter, but a focused launch still works. Avoid the week of 21 December–1 January.

| Date | Action |
| :--- | :--- |
| **Sat 5 Dec** | Push the Scoop manifest, open the WinGet manifest PR, deploy the landing page. |
| **Sun 6 Dec** | Record a 30–45s demo. Prepare Product Hunt gallery (3 images + 1 GIF). Draft the first comment. |
| **Mon 7 Dec** | Publish the dev.to article. Submit to Kotlin Weekly and one newsletter. Send 5 press emails. |
| **Tue 8 Dec, 12:01 AM PT** | Product Hunt launch. Post the first comment immediately. Share the X thread at 8:00 AM PT. |
| **Wed 9 Dec, 7:30 AM PT** | Show HN. Post r/windows at 9:00 AM ET. Respond to everything for 6 hours. |
| **Thu 10 Dec** | r/kotlin and r/JetBrains technical post. Add AlternativeTo and Lobsters. |
| **Fri 11 Dec** | Recap post, thank-you thread, collect feedback into issues. |
| **Week of 15 Dec** | Patch release for launch feedback. One "lessons learned" post. |

### Option B — bigger January push (recommended if you can wait)

The first full week of January is crowded with "new year" posts. Mid-January is calmer and budgets are back.

| Date | Action |
| :--- | :--- |
| **Now** | Ship 2.3.0, get WinGet and Scoop live, fix early issues quietly. |
| **Week of 4 Jan 2027** | Publish the technical article, collect 10–20 early users, gather testimonials. |
| **Tue 12 Jan 2027, 12:01 AM PT** | Product Hunt. |
| **Wed 13 Jan 2027, 7:30 AM PT** | Show HN. |
| **Thu 14 Jan 2027** | Reddit + LinkedIn + press follow-ups. |
| **Feb 2027** | Second feature release with the best feedback from launch. |

### Recurring timing rules

| Platform | Best window | Avoid |
| :--- | :--- | :--- |
| Product Hunt | Tuesday–Thursday, 12:01 AM PT | Weekends, US holidays |
| Hacker News | Tuesday–Thursday, 6:00–9:00 AM PT | Friday afternoon, weekends |
| Reddit | Monday–Thursday, 8:00–11:00 AM ET | Friday–Sunday, same-day cross-posts |
| X / Bluesky | 8:00–10:00 AM ET, Tue–Thu | Late nights, obvious auto-posting |
| LinkedIn | Tue–Thu, 8:00–10:00 AM ET | Weekends |
| Newsletters | Submit by Sunday for a Wednesday issue | Missing the weekly cutoff |
| Press email | Tue–Thu, 7:00–9:00 AM ET | Friday, holidays, mass BCC |
| GitHub release | Any time | Friday if you cannot respond to issues |

Times are US-centric because most of the English-language Windows audience and the main aggregators are. For India-focused communities, add an evening IST post; for Europe, a 9:00 AM CET post the next day.

---

## 5. Launch-day checklist

### 48 hours before

- [ ] CI is green on `main`; the release workflow produced `.msi`, `.exe` and `-portable.zip`.
- [ ] WinGet manifest validates with `winget validate --manifest …`.
- [ ] Scoop manifest installs cleanly in a fresh bucket (`scoop install kmpwinget`).
- [ ] Landing page deployed and checked on mobile + desktop.
- [ ] README has install commands, screenshots, license and a link to the landing page.
- [ ] All six screenshots are current (960×521) and show the shipped UI.
- [ ] Release notes are public and contain SHA-256 checksums.
- [ ] Issue templates and a short contributing note exist.
- [ ] A 30–45 second demo video/GIF exists.
- [ ] Product Hunt gallery: icon, 3 screenshots, one GIF, 240-character description.

### Launch day

- [ ] Post at the planned time, not "sometime today".
- [ ] First comment explains the why and asks for specific feedback.
- [ ] Reply to every comment within 2 hours for the first 6 hours.
- [ ] Do not ask for upvotes, do not buy votes, do not use alt accounts.
- [ ] Share the direct download and the WinGet/Scoop commands in every reply where relevant.
- [ ] Log every bug and feature request as a GitHub issue the same day.

### 48 hours after

- [ ] Thank-you post with the best feedback and what is next.
- [ ] Ship a patch release if there is a reproducible bug.
- [ ] Update the landing page FAQ with the top three questions.
- [ ] Write a short "what I learned" post for dev.to.

---

## 6. WinGet submission

Status: the first manifest set (`2.3.0`, schema 1.28.0) is submitted in
[microsoft/winget-pkgs#497623](https://github.com/microsoft/winget-pkgs/pull/497623).
When the Microsoft CLA bot comments, sign the CLA from that comment or the PR
will stay blocked.

The manifests live in [`packaging/winget/Trishiraj/KMPWinGet/2.3.0`](packaging/winget/Trishiraj/KMPWinGet/2.3.0) and can be regenerated for future releases:

```bash
python scripts/generate_package_manifests.py --version 2.3.0 \
  --product-code "{855E50DE-D40A-3D76-A26B-5DC0E1C35621}"
winget validate --manifest packaging/winget/Trishiraj/KMPWinGet/2.3.0
```

The package ships the MSI only. The `.exe` is a jpackage/WiX wrapper of the same
payload, and listing both installers in one manifest creates ambiguous upgrade
and uninstall detection. The `.exe` stays available as a direct download.

### Automated updates after the first package is accepted

`.github/workflows/release.yml` calls `.github/workflows/publish-packages.yml`
after every release. The reusable workflow:

- submits a WinGet update with `vedantmgoyal9/winget-releaser` (komac) on
  `windows-latest`, matching `kmpwinget-*.msi`;
- regenerates the Scoop manifest and pushes it to the bucket.

Required repository secrets:

| Secret | Scope | Purpose |
| :--- | :--- | :--- |
| `WINGET_TOKEN` | classic PAT with `public_repo` and `workflow` | fork and PR updates in `microsoft/winget-pkgs` |
| `SCOOP_TOKEN` | fine-grained PAT with contents: write on `StarkDroid/scoop-bucket` | commit the updated manifest |

Manual backfill: run **Actions → Publish Package Manifests → Run workflow** with
the release tag. The workflow also listens for `release: published` for releases
created outside the release workflow.

> Until the first WinGet pull request is merged, the workflow detects that
> `Trishiraj.KMPWinGet` is not in `microsoft/winget-pkgs` and skips the WinGet
> update, so releases stay green. Merge #497623 and the next release updates
> automatically.

> If the `StarkDroid/winget-pkgs` fork needs to be synced, `gh repo sync` requires
> the `workflow` scope. Run `gh auth refresh -s workflow` first.

Useful local checks:

```powershell
winget validate --manifest packaging/winget/Trishiraj/KMPWinGet/2.3.0
# Local manifest files are disabled by policy on some machines; test the MSI itself:
msiexec /i .\kmpwinget-2.3.0.msi /qn /norestart
winget list kmpwinget
msiexec /x "{855E50DE-D40A-3D76-A26B-5DC0E1C35621}" /qn /norestart
```

---

## 7. Scoop bucket

Status: `kmpwinget` 2.3.0 is live in [`StarkDroid/scoop-bucket`](https://github.com/StarkDroid/scoop-bucket),
next to Bento.

```powershell
scoop bucket add starkdroid https://github.com/StarkDroid/scoop-bucket
scoop install kmpwinget
```

The manifest lives in [`packaging/scoop/kmpwinget.json`](packaging/scoop/kmpwinget.json).
It installs the portable ZIP from the release, exposes `kmpwinget.exe` on the
PATH and adds a Start Menu shortcut.

For a new version, the publish workflow updates `bucket/kmpwinget.json`
automatically when `SCOOP_TOKEN` is configured. To do it by hand:

```powershell
python scripts/generate_package_manifests.py --version <version> --scoop-bucket-dir ..\scoop-bucket
cd ..\scoop-bucket
git add bucket/kmpwinget.json
git commit -S -m "Update kmpwinget to <version>"
git push
```

Verify before announcing:

```powershell
scoop install kmpwinget
scoop uninstall kmpwinget
```

---

## 8. Post-launch cadence

| Cadence | Action |
| :--- | :--- |
| **Every release** | Update the changelog, publish `.msi`/`.exe`/portable ZIP, run the manifest workflow, update the landing page version. |
| **Weekly** | Triage issues, merge dependency updates, post one short tip or screenshot. |
| **Monthly** | Write a short "what changed" note; pitch one newsletter or community. |
| **Quarterly** | Review download/star trends, prune stale roadmap items, publish a roadmap. |
| **Within 24h** | Reply to every new issue; label `bug`, `enhancement`, `good first issue`. |

### What to measure

- GitHub release asset downloads (`.msi` vs `.exe` vs portable ZIP).
- GitHub stars, forks and unique cloners (Insights → Traffic).
- WinGet and Scoop install counts where visible; otherwise use issue/feedback volume as a proxy.
- Landing page visits if you add a privacy-friendly counter (Plausible, GoatCounter).
- Activation: how many users open the Drivers and Cleanup tabs (only if you add opt-in analytics — the app currently has none, which is a selling point).

---

## 9. Rules of the road

- **Disclose affiliation** in every post and comment: "I built this."
- **No vote brigading, paid upvotes or alt accounts.** It gets accounts and products banned.
- **Read the rules of each community** before posting. When in doubt, ask a moderator.
- **Do not post the same text to five subreddits on the same day.** Adapt the angle.
- **Do not DM strangers a download link.** Offer help, not spam.
- **One follow-up maximum** to press. If there is no reply, move on.
- **Never claim what the app does not do.** Driver updates come from Windows Update, not WinGet; cleanup goes to the Recycle Bin; force remove is opt-in.
- **Keep the app free of telemetry.** It is part of the pitch and should stay true.

---

## 10. Asset checklist

| Asset | Location |
| :--- | :--- |
| Banner | [`static/kmp-winget-git-banner.png`](static/kmp-winget-git-banner.png) |
| Dark screenshot | [`static/Darkmode.png`](static/Darkmode.png) |
| Light screenshot | [`static/Lightmode.png`](static/Lightmode.png) |
| Drivers | [`static/Drivers.png`](static/Drivers.png) |
| Cleanup | [`static/Cleanup.png`](static/Cleanup.png) |
| System | [`static/System.png`](static/System.png) |
| Update dialog | [`static/Update.png`](static/Update.png) |
| App icon | `composeApp/kmp-winget.ico` |
| Landing assets | `docs/assets/` |
| Installers | GitHub Releases (`kmpwinget-*.msi`, `kmpwinget-*.exe`, `kmpwinget-*-portable.zip`) |

Generated by [`scripts/generate_package_manifests.py`](scripts/generate_package_manifests.py). Keep this file in sync with the release workflow and the landing page.
