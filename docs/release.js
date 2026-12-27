"use strict";

async function showRelease() {
  const response = await fetch("updates/android.json", { cache: "no-cache" });
  if (!response.ok) return;

  const release = await response.json();
  const version = release.versionName;
  const base = "https://github.com/inlinetechbot/CherryGram/releases";
  if (release.packageName !== "com.unxsaid.cherrygram"
      || typeof version !== "string" || !/^\d+\.\d+\.\d+$/.test(version)
      || !Number.isSafeInteger(release.versionCode) || release.versionCode < 73479
      || typeof release.sha256 !== "string" || !/^[a-f0-9]{64}$/.test(release.sha256)
      || release.apkUrl !== `${base}/download/v${version}/CherryGram-v${version}.apk`
      || release.releaseUrl !== `${base}/tag/v${version}`) return;

  document.querySelectorAll("[data-release-version]").forEach(node => {
    node.textContent = version;
  });
  document.querySelectorAll("[data-release-apk]").forEach(node => {
    node.href = release.apkUrl;
  });
  document.querySelector("[data-release-hash]").textContent = release.sha256;
  document.querySelector("[data-release-notes]").href = release.releaseUrl;
}

function setupControls() {
  const root = document.documentElement;
  const themeBtn = document.getElementById("themeToggle");
  const themeLabel = document.getElementById("themeLabel");
  if (themeBtn && themeLabel) {
    const applyLabel = mode => {
      themeLabel.textContent = mode === "light" ? "Light" : mode === "dark" ? "Dark" : "Auto";
    };
    applyLabel(root.dataset.theme || "auto");
    themeBtn.addEventListener("click", () => {
      const current = root.dataset.theme;
      const next = current === "dark" ? "light" : current === "light" ? "" : "dark";
      if (next) root.dataset.theme = next;
      else delete root.dataset.theme;
      applyLabel(next || "auto");
    });
  }

  const copyBtn = document.getElementById("copyHashBtn");
  const hashNode = document.querySelector("[data-release-hash]");
  if (copyBtn && hashNode) {
    copyBtn.addEventListener("click", async () => {
      const text = hashNode.textContent.trim();
      try {
        await navigator.clipboard.writeText(text);
        copyBtn.textContent = "Copied!";
        setTimeout(() => { copyBtn.textContent = "Copy"; }, 1800);
      } catch (_) {
        copyBtn.textContent = "Select & copy";
        setTimeout(() => { copyBtn.textContent = "Copy"; }, 1800);
      }
    });
  }
}

setupControls();
showRelease().catch(() => {
  // Keep the verified links embedded in the page if the manifest is unavailable.
});
