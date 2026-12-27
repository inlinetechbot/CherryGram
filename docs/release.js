"use strict";

let verifiedSha256 = "60d5f9115d0fe837b468379df783c512c554984aa5f32e378715781084c56bed";

async function showRelease() {
  const response = await fetch("updates/android.json", { cache: "no-cache" });
  if (!response.ok) return;

  const release = await response.json();
  const version = release.versionName;
  const base = "https://github.com/inlinetechbot/CherryGram/releases";
  if (
    release.packageName !== "com.unxsaid.cherrygram" ||
    typeof version !== "string" ||
    !/^\d+\.\d+\.\d+$/.test(version) ||
    !Number.isSafeInteger(release.versionCode) ||
    release.versionCode < 73479 ||
    typeof release.sha256 !== "string" ||
    !/^[a-f0-9]{64}$/.test(release.sha256) ||
    release.apkUrl !== `${base}/download/v${version}/CherryGram-v${version}.apk` ||
    release.releaseUrl !== `${base}/tag/v${version}`
  ) {
    return;
  }

  verifiedSha256 = release.sha256.toLowerCase();

  document.querySelectorAll("[data-release-version]").forEach((node) => {
    node.textContent = version;
  });
  document.querySelectorAll("[data-release-apk]").forEach((node) => {
    node.href = release.apkUrl;
  });

  const codeNode = document.querySelector("[data-release-code]");
  if (codeNode) {
    codeNode.textContent = String(release.versionCode);
  }

  const sdkNode = document.querySelector("[data-release-minsdk]");
  if (sdkNode && Number.isInteger(release.minSdk)) {
    sdkNode.textContent = release.minSdk === 23 ? "6.0+ (API 23)" : `API ${release.minSdk}+`;
  }

  const hashNode = document.querySelector("[data-release-hash]");
  if (hashNode) {
    hashNode.textContent = release.sha256;
  }

  const notesNode = document.querySelector("[data-release-notes]");
  if (notesNode) {
    notesNode.href = release.releaseUrl;
  }
}

function updateThemeMeta(mode) {
  const meta = document.querySelector('meta[name="theme-color"]');
  if (!meta) return;
  const prefersLight = window.matchMedia && window.matchMedia("(prefers-color-scheme: light)").matches;
  const isLight = mode === "light" || (mode === "auto" && prefersLight);
  meta.setAttribute("content", isLight ? "#f6f6f8" : "#09090b");
}

function setupThemeToggle() {
  const root = document.documentElement;
  const themeBtn = document.getElementById("themeToggle");
  const themeLabel = document.getElementById("themeLabel");
  if (!themeBtn || !themeLabel) return;

  const applyMode = (mode) => {
    const normalized = mode === "light" || mode === "dark" ? mode : "auto";
    themeLabel.textContent =
      normalized === "light" ? "Light" : normalized === "dark" ? "Dark" : "Auto";
    updateThemeMeta(normalized);
  };

  applyMode(root.dataset.theme || "auto");

  if (window.matchMedia) {
    const mq = window.matchMedia("(prefers-color-scheme: light)");
    if (typeof mq.addEventListener === "function") {
      mq.addEventListener("change", () => {
        if (!root.dataset.theme) updateThemeMeta("auto");
      });
    }
  }

  themeBtn.addEventListener("click", () => {
    const current = root.dataset.theme || "";
    const next = current === "" ? "dark" : current === "dark" ? "light" : "";
    if (next) root.dataset.theme = next;
    else delete root.dataset.theme;
    try {
      if (next) localStorage.setItem("cg-theme", next);
      else localStorage.removeItem("cg-theme");
    } catch (_) {}
    applyMode(next || "auto");
  });
}

function setupCopyAndVerify() {
  const copyBtn = document.getElementById("copyHashBtn");
  const copyText = document.getElementById("copyHashText");
  const hashNode = document.querySelector("[data-release-hash]");
  const statusNode = document.getElementById("copyStatus");

  if (copyBtn && hashNode) {
    let resetTimer = null;
    const setFeedback = (label, copied) => {
      if (copyText) copyText.textContent = label;
      else copyBtn.textContent = label;
      copyBtn.classList.toggle("is-copied", Boolean(copied));
      if (statusNode) {
        statusNode.textContent = copied ? "SHA-256 checksum copied to clipboard." : "";
      }
      clearTimeout(resetTimer);
      resetTimer = setTimeout(() => {
        if (copyText) copyText.textContent = "Copy";
        else copyBtn.textContent = "Copy";
        copyBtn.classList.remove("is-copied");
      }, 1800);
    };

    copyBtn.addEventListener("click", async () => {
      const text = hashNode.textContent.trim();
      try {
        if (navigator.clipboard && window.isSecureContext) {
          await navigator.clipboard.writeText(text);
          setFeedback("Copied", true);
          return;
        }
      } catch (_) {}

      const range = document.createRange();
      range.selectNodeContents(hashNode);
      const sel = window.getSelection();
      sel.removeAllRanges();
      sel.addRange(range);
      try {
        const ok = document.execCommand("copy");
        sel.removeAllRanges();
        setFeedback(ok ? "Copied" : "Selected", ok);
      } catch (_) {
        setFeedback("Selected", false);
      }
    });
  }

  const verifyInput = document.getElementById("hashVerifyInput");
  const verifyResult = document.getElementById("hashVerifyResult");
  if (verifyInput && verifyResult) {
    verifyInput.addEventListener("input", () => {
      const raw = verifyInput.value.trim().toLowerCase();
      if (!raw) {
        verifyResult.textContent = "";
        verifyResult.className = "verify-msg";
        return;
      }
      const currentHash = (hashNode ? hashNode.textContent.trim() : verifiedSha256).toLowerCase();
      if (raw === currentHash) {
        verifyResult.textContent = "Match — authentic official CherryGram APK.";
        verifyResult.className = "verify-msg is-match";
      } else if (raw.length < 64) {
        verifyResult.textContent = `Checking (${raw.length}/64 hex characters)`;
        verifyResult.className = "verify-msg";
      } else {
        verifyResult.textContent = "Mismatch — hash does not match official release.";
        verifyResult.className = "verify-msg is-mismatch";
      }
    });
  }
}

function setupWorkbench() {
  const tabs = Array.from(document.querySelectorAll("[data-wb-tab]"));
  const views = Array.from(document.querySelectorAll("[data-wb-view]"));

  tabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      const target = tab.dataset.wbTab;
      tabs.forEach((t) => {
        const active = t === tab;
        t.classList.toggle("is-active", active);
        t.setAttribute("aria-selected", String(active));
      });
      views.forEach((view) => {
        const match = view.dataset.wbView === target;
        view.classList.toggle("is-active", match);
        view.hidden = !match;
      });
    });
  });

  const state = {
    ghost: true,
    reply: true,
    deleted: true,
    voice: true,
    preset: "Studio Warm",
  };

  const statusText = document.getElementById("wbStatusText");
  const subLine = document.getElementById("simSubLine");
  const deletedBubble = document.getElementById("simDeletedBubble");
  const deletedFlag = document.getElementById("simDeletedFlag");
  const deletedText = document.getElementById("simDeletedText");
  const outgoingText = document.getElementById("simOutgoingText");
  const ticks = document.getElementById("simTicks");
  const callTitle = document.getElementById("simCallTitle");
  const callSub = document.getElementById("simCallSub");
  const waveform = document.getElementById("simWaveform");

  const render = () => {
    if (statusText && subLine) {
      if (state.ghost) {
        statusText.textContent = "GHOST MODE ACTIVE";
        subLine.textContent = "last seen recently · Ghost stealth armed";
      } else if (state.reply) {
        statusText.textContent = "SEEN ON REPLY";
        subLine.textContent = "last seen recently · Read held until reply";
      } else {
        statusText.textContent = "STANDARD MODE";
        subLine.textContent = "online · Standard read receipts";
      }
    }

    if (deletedBubble && deletedFlag && deletedText) {
      deletedBubble.classList.toggle("is-purged", !state.deleted);
      deletedFlag.textContent = state.deleted
        ? "DELETED BY SENDER · SAVED LOCALLY"
        : "DELETED BY SENDER";
      deletedText.textContent = state.deleted
        ? "Signing key verification passed — local archive intact."
        : "Message removed from local history.";
    }

    if (outgoingText && ticks) {
      if (state.ghost) {
        outgoingText.textContent = "Reading invisibly — zero blue ticks sent.";
        ticks.textContent = "✓";
        ticks.classList.remove("is-read");
      } else if (state.reply) {
        outgoingText.textContent = "Read state stays hidden until you reply.";
        ticks.textContent = "✓";
        ticks.classList.remove("is-read");
      } else {
        outgoingText.textContent = "Standard Telegram read receipts active.";
        ticks.textContent = "✓✓";
        ticks.classList.add("is-read");
      }
    }

    if (callTitle && callSub && waveform) {
      waveform.classList.toggle("is-paused", !state.voice);
      callTitle.textContent = state.voice ? `${state.preset} Preset` : "Voice FX Off";
      callSub.textContent = state.voice
        ? "Real-time Voice FX active · Mic blink hidden"
        : "Default call audio · Mic indicator active";
    }
  };

  document.querySelectorAll("button.switch[data-sim-toggle]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const key = btn.dataset.simToggle;
      const isOn = btn.classList.toggle("on");
      btn.setAttribute("aria-checked", String(isOn));
      if (key && key in state) {
        state[key] = isOn;
        render();
      }
    });
  });

  const fxBtns = Array.from(document.querySelectorAll("[data-fx-preset]"));
  fxBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      state.preset = btn.dataset.fxPreset || "Studio Warm";
      fxBtns.forEach((b) => b.classList.toggle("is-active", b === btn));
      render();
    });
  });

  // 100 Slots Matrix
  const slotRange = document.getElementById("slotRange");
  const slotNum = document.getElementById("simSlotNum");
  const slotDesc = document.getElementById("simSlotDesc");
  const slotMiniGrid = document.getElementById("slotMiniGrid");
  const jumpBtns = Array.from(document.querySelectorAll("[data-slot-jump]"));

  if (slotMiniGrid) {
    for (let i = 0; i < 100; i += 1) {
      const cell = document.createElement("span");
      cell.className = "slot-cell" + (i === 0 ? " is-active" : "");
      slotMiniGrid.appendChild(cell);
    }
  }

  const updateSlot = (val) => {
    const num = Math.max(0, Math.min(99, Number(val) || 0));
    const padded = String(num).padStart(2, "0");
    if (slotRange) slotRange.value = String(num);
    if (slotNum) slotNum.textContent = `Slot ${padded} / 99`;
    if (slotDesc) {
      slotDesc.textContent = `Account slot ${padded} active with isolated session storage and notification channel.`;
    }
    jumpBtns.forEach((b) => b.classList.toggle("is-active", Number(b.dataset.slotJump) === num));
    if (slotMiniGrid) {
      const prev = slotMiniGrid.querySelector(".slot-cell.is-active");
      if (prev) prev.classList.remove("is-active");
      const next = slotMiniGrid.children[num];
      if (next) next.classList.add("is-active");
    }
  };

  if (slotRange) {
    slotRange.addEventListener("input", (e) => updateSlot(e.target.value));
  }
  jumpBtns.forEach((btn) => {
    btn.addEventListener("click", () => updateSlot(btn.dataset.slotJump));
  });

  render();
}

setupThemeToggle();
setupCopyAndVerify();
setupWorkbench();
showRelease().catch(() => {});
