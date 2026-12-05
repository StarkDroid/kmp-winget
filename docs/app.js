(() => {
  'use strict';

  const doc = document;
  const root = doc.documentElement;
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  /* Theme ------------------------------------------------------------------ */

  const themeToggle = doc.getElementById('themeToggle');
  const themeMeta = doc.querySelector('meta[name="theme-color"]');

  const applyTheme = (theme) => {
    root.dataset.theme = theme;
    if (themeMeta) {
      themeMeta.setAttribute('content', theme === 'light' ? '#f4faf8' : '#07100f');
    }
    if (themeToggle) {
      themeToggle.setAttribute('aria-label', theme === 'light' ? 'Switch to dark theme' : 'Switch to light theme');
      themeToggle.setAttribute('title', theme === 'light' ? 'Switch to dark theme' : 'Switch to light theme');
    }
  };

  applyTheme(root.dataset.theme === 'light' ? 'light' : 'dark');

  if (themeToggle) {
    themeToggle.addEventListener('click', () => {
      const next = root.dataset.theme === 'light' ? 'dark' : 'light';
      applyTheme(next);
      try {
        localStorage.setItem('kmp-theme', next);
      } catch (error) {
        /* Theme still applies for this session. */
      }
    });
  }

  /* Header state ----------------------------------------------------------- */

  const header = doc.getElementById('siteHeader');
  if (header) {
    const updateHeader = () => header.classList.toggle('is-scrolled', window.scrollY > 8);
    updateHeader();
    window.addEventListener('scroll', updateHeader, { passive: true });
  }

  /* Reveal on scroll ------------------------------------------------------- */

  const revealItems = Array.from(doc.querySelectorAll('.reveal'));
  if (reduceMotion || !('IntersectionObserver' in window)) {
    revealItems.forEach((item) => item.classList.add('is-visible'));
  } else {
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });

    revealItems.forEach((item, index) => {
      item.style.transitionDelay = `${Math.min(index % 6, 5) * 45}ms`;
      observer.observe(item);
    });
  }

  /* Screenshot gallery ----------------------------------------------------- */

  const galleryImage = doc.getElementById('galleryImage');
  const galleryCaption = doc.getElementById('galleryCaption');
  const galleryTabs = Array.from(doc.querySelectorAll('.gallery-tab'));
  const captions = {
    overview: 'Packages · dark mode',
    light: 'Packages · light mode',
    drivers: 'Device drivers · grouped by class',
    cleanup: 'Cleanup · safety-scored results',
    system: 'System · telemetry and storage',
    update: 'In-app updates · generated changelog'
  };

  galleryTabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      if (tab.classList.contains('is-active') || !galleryImage) return;

      galleryTabs.forEach((other) => {
        other.classList.remove('is-active');
        other.setAttribute('aria-selected', 'false');
      });
      tab.classList.add('is-active');
      tab.setAttribute('aria-selected', 'true');

      const nextSrc = tab.dataset.src;
      const nextAlt = tab.dataset.alt || '';
      const key = tab.dataset.shot;

      const swap = () => {
        galleryImage.src = nextSrc;
        galleryImage.alt = nextAlt;
        if (galleryCaption && captions[key]) galleryCaption.textContent = captions[key];
      };

      if (reduceMotion) {
        swap();
        return;
      }

      galleryImage.classList.add('is-fading');
      window.setTimeout(() => {
        swap();
        galleryImage.classList.remove('is-fading');
      }, 170);
    });
  });

  /* Copy buttons ----------------------------------------------------------- */

  const toast = doc.getElementById('toast');
  let toastTimer;

  const showToast = (message) => {
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add('is-visible');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => toast.classList.remove('is-visible'), 1800);
  };

  const copyText = async (text) => {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return;
    }

    const area = doc.createElement('textarea');
    area.value = text;
    area.setAttribute('readonly', '');
    area.style.position = 'fixed';
    area.style.opacity = '0';
    doc.body.appendChild(area);
    area.select();
    doc.execCommand('copy');
    doc.body.removeChild(area);
  };

  doc.querySelectorAll('[data-copy-target]').forEach((button) => {
    button.addEventListener('click', async () => {
      const target = doc.getElementById(button.dataset.copyTarget);
      if (!target) return;

      const text = target.innerText.trim();
      const original = button.textContent;

      try {
        await copyText(text);
        button.textContent = 'Copied';
        showToast('Copied to clipboard');
        window.setTimeout(() => { button.textContent = original; }, 1600);
      } catch (error) {
        showToast('Copy failed — select the command manually');
      }
    });
  });

  /* FAQ accordion ---------------------------------------------------------- */

  const faqItems = Array.from(doc.querySelectorAll('.faq-list details'));
  faqItems.forEach((item) => {
    item.addEventListener('toggle', () => {
      if (!item.open) return;
      faqItems.forEach((other) => {
        if (other !== item) other.open = false;
      });
    });
  });

  /* Footer year ------------------------------------------------------------ */

  const year = doc.getElementById('year');
  if (year) year.textContent = String(new Date().getFullYear());

  /* Latest release --------------------------------------------------------- */

  const releaseCacheKey = 'kmp-latest-release';
  const releaseApi = 'https://api.github.com/repos/StarkDroid/kmp-winget/releases/latest';
  const sixHours = 6 * 60 * 60 * 1000;

  const applyRelease = (release) => {
    const tag = String(release.tag || '').replace(/^v/i, '');
    if (!/^\d+\.\d+\.\d+$/.test(tag)) return;

    doc.querySelectorAll('[data-latest-version]').forEach((node) => {
      node.textContent = `v${tag}`;
    });

    const structured = doc.querySelector('script[type="application/ld+json"]');
    if (structured) {
      try {
        const data = JSON.parse(structured.textContent);
        data.softwareVersion = tag;
        structured.textContent = JSON.stringify(data, null, 2);
      } catch (error) {
        /* Keep the build-time structured data. */
      }
    }

    doc.querySelectorAll('[data-download]').forEach((link) => {
      const extension = `.${String(link.dataset.download).replace(/^\./, '').toLowerCase()}`;
      const asset = (release.assets || []).find((item) => item.name.toLowerCase().endsWith(extension));
      if (asset && asset.url) link.href = asset.url;
    });
  };

  const loadLatestRelease = async () => {
    let cached = null;
    try {
      cached = JSON.parse(localStorage.getItem(releaseCacheKey) || 'null');
    } catch (error) {
      cached = null;
    }

    if (cached && cached.savedAt && Date.now() - cached.savedAt < sixHours) {
      applyRelease(cached);
      return;
    }

    if (!('fetch' in window)) return;

    try {
      const controller = 'AbortController' in window ? new AbortController() : null;
      const timeout = controller ? window.setTimeout(() => controller.abort(), 6000) : null;
      const response = await fetch(releaseApi, {
        headers: { Accept: 'application/vnd.github+json' },
        signal: controller ? controller.signal : undefined
      });
      if (timeout) window.clearTimeout(timeout);
      if (!response.ok) return;

      const data = await response.json();
      const release = {
        savedAt: Date.now(),
        tag: data.tag_name,
        assets: (data.assets || []).map((asset) => ({
          name: asset.name,
          url: asset.browser_download_url
        }))
      };

      try {
        localStorage.setItem(releaseCacheKey, JSON.stringify(release));
      } catch (error) {
        /* Caching is optional. */
      }

      applyRelease(release);
    } catch (error) {
      /* Keep the release-page fallback links. */
    }
  };

  loadLatestRelease();
})();
