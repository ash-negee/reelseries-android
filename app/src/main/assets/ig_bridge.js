(function () {
  if (window.__ReelSeriesBridge && window.__ReelSeriesBridge.version === 1) {
    return;
  }

  const IG_APP_ID = "936619743392459";

  function getCsrfToken() {
    const m = document.cookie.match(/(?:^|;\s*)csrftoken=([^;]+)/);
    return m ? decodeURIComponent(m[1]) : "";
  }

  function igHeaders(isPost) {
    const h = {
      "X-IG-App-ID": IG_APP_ID,
      "X-Requested-With": "XMLHttpRequest",
      "Accept": "*/*"
    };
    const csrf = getCsrfToken();
    if (csrf) {
      h["X-CSRFToken"] = csrf;
    }
    if (isPost) {
      h["Content-Type"] = "application/x-www-form-urlencoded";
    }
    return h;
  }

  function cleanThumbUrl(raw) {
    if (!raw || typeof raw !== "string") return "";
    const url = raw.trim().replace(/&amp;/g, "&");
    if (!url || url.startsWith("data:") || !/^https?:\/\//i.test(url)) return "";
    return url;
  }

  function bestThumb(media) {
    try {
      const candidates = media?.image_versions2?.candidates;
      if (Array.isArray(candidates) && candidates.length > 0) {
        const sorted = candidates.slice().sort((a, b) => (a.width || 0) - (b.width || 0));
        const mid = sorted.find(c => (c.width || 0) >= 360) || sorted[sorted.length - 1];
        const u = cleanThumbUrl(mid?.url);
        if (u) return u;
      }
      const add = media?.image_versions2?.additional_candidates;
      const extraCandidates = [
        add?.first_frame?.url,
        add?.igtv_first_frame?.url,
        add?.smart_frame?.url,
        media?.cover_frame_url,
        media?.thumbnail_url,
        media?.thumbnail_src,
        media?.display_url,
        media?.display_src,
        media?.carousel_media?.[0]?.image_versions2?.candidates?.[0]?.url
      ];
      for (const c of extraCandidates) {
        const u = cleanThumbUrl(c);
        if (u) return u;
      }
      return "";
    } catch (_) {
      return "";
    }
  }

  function extractAudio(media) {
    try {
      const clips = media?.clips_metadata;
      if (clips?.original_sound_info) {
        return {
          audioId: String(clips.original_sound_info.audio_asset_id || ""),
          audioTitle: String(clips.original_sound_info.original_audio_title || "Original audio")
        };
      }
      if (clips?.music_info?.music_asset_info) {
        const info = clips.music_info.music_asset_info;
        return {
          audioId: String(info.audio_cluster_id || info.id || ""),
          audioTitle: String(info.title || "")
        };
      }
    } catch (_) {}
    return { audioId: "", audioTitle: "" };
  }

  function normalizeMedia(raw) {
    const m = raw?.media || raw;
    if (!m || (!m.code && !m.shortcode)) return null;
    const shortcode = String(m.code || m.shortcode);
    const user = m.user || m.owner || {};
    const audio = extractAudio(m);
    const captionText =
      (typeof m.caption === "string" ? m.caption : m.caption?.text) ||
      m.edge_media_to_caption?.edges?.[0]?.node?.text ||
      "";

    return {
      shortcode,
      mediaId: m.pk ? String(m.pk) : (m.id ? String(m.id).split("_")[0] : ""),
      username: String(user.username || ""),
      userId: user.pk ? String(user.pk) : (user.id ? String(user.id) : ""),
      timestamp: Number(m.taken_at || m.taken_at_timestamp || 0),
      caption: String(captionText),
      thumbnailUrl: bestThumb(m) || cleanThumbUrl(m.display_url || m.thumbnail_src || ""),
      audioId: audio.audioId,
      audioTitle: audio.audioTitle
    };
  }

  function isLoginRedirect(res, bodyText) {
    if (res.status === 401 || res.status === 403) return true;
    if (res.url && res.url.includes("/accounts/login")) return true;
    if (bodyText && (bodyText.includes('"login_required"') || bodyText.includes('"checkpoint_required"'))) {
      return true;
    }
    return false;
  }

  function sendResult(reqId, payload) {
    try {
      if (window.ReelSeriesAndroid && typeof window.ReelSeriesAndroid.onBridgeResult === "function") {
        window.ReelSeriesAndroid.onBridgeResult(reqId, JSON.stringify(payload));
      }
    } catch (err) {
      try {
        window.ReelSeriesAndroid.onBridgeResult(
          reqId,
          JSON.stringify({ ok: false, status: 0, error: String(err) })
        );
      } catch (_) {}
    }
  }

  async function fetchMediaInfo(reqId, mediaId) {
    try {
      const res = await fetch(`/api/v1/media/${encodeURIComponent(mediaId)}/info/`, {
        method: "GET",
        credentials: "include",
        headers: igHeaders(false)
      });
      const text = await res.text();
      if (isLoginRedirect(res, text)) {
        sendResult(reqId, { ok: false, status: res.status, loginRequired: true, error: "Instagram requested login" });
        return;
      }
      if (!res.ok) {
        sendResult(reqId, { ok: false, status: res.status, error: `HTTP ${res.status}` });
        return;
      }
      const data = JSON.parse(text);
      const rawItem = data?.items?.[0] || data?.graphql?.shortcode_media;
      const item = normalizeMedia(rawItem);
      if (!item) {
        sendResult(reqId, { ok: false, status: res.status, error: "Media item missing in response" });
        return;
      }
      sendResult(reqId, { ok: true, status: res.status, item });
    } catch (err) {
      sendResult(reqId, { ok: false, status: 0, error: String(err) });
    }
  }

  async function fetchProfileId(reqId, username) {
    try {
      const res = await fetch(
        `/api/v1/users/web_profile_info/?username=${encodeURIComponent(username)}`,
        {
          method: "GET",
          credentials: "include",
          headers: igHeaders(false)
        }
      );
      const text = await res.text();
      if (isLoginRedirect(res, text)) {
        sendResult(reqId, { ok: false, status: res.status, loginRequired: true, error: "Instagram requested login" });
        return;
      }
      if (!res.ok) {
        sendResult(reqId, { ok: false, status: res.status, error: `HTTP ${res.status}` });
        return;
      }
      const data = JSON.parse(text);
      const userId = data?.data?.user?.id || "";
      if (!userId) {
        sendResult(reqId, { ok: false, status: res.status, error: "User ID not found" });
        return;
      }
      sendResult(reqId, { ok: true, status: res.status, userId: String(userId) });
    } catch (err) {
      sendResult(reqId, { ok: false, status: 0, error: String(err) });
    }
  }

  async function fetchUserClips(reqId, userId, maxId, pageSize) {
    try {
      const params = new URLSearchParams();
      params.set("target_user_id", String(userId));
      params.set("page_size", String(pageSize || 18));
      params.set("include_feed_video", "true");
      if (maxId) {
        params.set("max_id", String(maxId));
      }

      const res = await fetch("/api/v1/clips/user/", {
        method: "POST",
        credentials: "include",
        headers: igHeaders(true),
        body: params.toString()
      });
      const text = await res.text();
      if (isLoginRedirect(res, text)) {
        sendResult(reqId, { ok: false, status: res.status, loginRequired: true, error: "Instagram requested login" });
        return;
      }
      if (!res.ok) {
        sendResult(reqId, { ok: false, status: res.status, error: `HTTP ${res.status}` });
        return;
      }
      const data = JSON.parse(text);
      const rawItems = Array.isArray(data?.items) ? data.items : [];
      const items = rawItems.map(normalizeMedia).filter(Boolean);
      const paging = data?.paging_info || {};
      const nextCursor = paging.max_id ? String(paging.max_id) : "";
      sendResult(reqId, {
        ok: true,
        status: res.status,
        items,
        nextCursor,
        hasMore: Boolean(items.length > 0 && nextCursor && paging.more_available !== false)
      });
    } catch (err) {
      sendResult(reqId, { ok: false, status: 0, error: String(err) });
    }
  }

  function extractReelMetaFromPage(reqId) {
    try {
      const ogTitle = document.querySelector('meta[property="og:title"]')?.getAttribute("content") || "";
      const ogDesc = document.querySelector('meta[property="og:description"]')?.getAttribute("content") || "";
      const ogImage = document.querySelector('meta[property="og:image"]')?.getAttribute("content") || "";
      const pathMatch = location.pathname.match(/^\/([A-Za-z0-9._]+)\/reels?\//i);
      let username = pathMatch ? pathMatch[1] : "";

      if (!username) {
        const titleMatch = ogTitle.match(/@([A-Za-z0-9._]+)/);
        if (titleMatch) username = titleMatch[1];
      }
      if (!username) {
        const descMatch = ogDesc.match(/-\s*([A-Za-z0-9._]+)\s+on\s+/i);
        if (descMatch) username = descMatch[1];
      }
      if (!username) {
        const headerLinks = Array.from(document.querySelectorAll("header a[href], main a[href]"));
        for (const a of headerLinks) {
          const href = a.getAttribute("href") || "";
          const m = href.match(/^\/([A-Za-z0-9._]{1,30})\/$/);
          if (m && !["reel", "reels", "explore", "p", "accounts", "stories"].includes(m[1].toLowerCase())) {
            username = m[1];
            break;
          }
        }
      }

      // Clean caption from og:description (often: '12K likes, 45 comments - user on Jan 1, 2026: "caption".')
      let caption = ogDesc;
      const quoteMatch = ogDesc.match(/:\s*["“]([\s\S]+)["”]\.?\s*$/);
      if (quoteMatch) caption = quoteMatch[1];

      sendResult(reqId, {
        ok: Boolean(username || caption || ogImage),
        status: 200,
        item: {
          username: username || "",
          caption: caption || "",
          thumbnailUrl: ogImage || ""
        }
      });
    } catch (err) {
      sendResult(reqId, { ok: false, status: 0, error: String(err) });
    }
  }

  function scrapeReelsDom(reqId, fallbackUsername) {
    try {
      const anchors = Array.from(document.querySelectorAll('a[href*="/reel/"], a[href*="/reels/"]'));
      const seen = new Set();
      const items = [];

      for (const a of anchors) {
        const href = a.getAttribute("href") || "";
        const m = href.match(/\/(?:([A-Za-z0-9._]+)\/)?reels?\/([A-Za-z0-9_-]{5,32})/i);
        if (!m) continue;
        const shortcode = m[2];
        if (seen.has(shortcode)) continue;
        seen.add(shortcode);

        const img = a.querySelector("img");
        const username = m[1] || fallbackUsername || "";
        let thumbUrl = cleanThumbUrl(img?.currentSrc) ||
          cleanThumbUrl(img?.getAttribute("src")) ||
          cleanThumbUrl(img?.getAttribute("data-src"));
        if (!thumbUrl && img) {
          const srcset = img.getAttribute("srcset") || "";
          if (srcset) {
            const first = srcset.split(",")[0]?.trim().split(/\s+/)[0] || "";
            thumbUrl = cleanThumbUrl(first);
          }
        }
        if (!thumbUrl) {
          const bgEl = a.matches('[style*="background-image"]') ? a : a.querySelector('[style*="background-image"]');
          if (bgEl) {
            const bg = bgEl.style?.backgroundImage || bgEl.getAttribute("style") || "";
            const urlMatch = bg.match(/url\(["']?(https?:\/\/[^"')]+)["']?\)/i);
            if (urlMatch) thumbUrl = cleanThumbUrl(urlMatch[1]);
          }
        }
        const altText = img?.getAttribute("alt") || a.getAttribute("aria-label") || "";
        items.push({
          shortcode,
          username,
          caption: altText,
          thumbnailUrl: thumbUrl,
          timestamp: 0
        });
      }

      sendResult(reqId, {
        ok: items.length > 0,
        status: 200,
        url: location.href,
        items
      });
    } catch (err) {
      sendResult(reqId, { ok: false, status: 0, error: String(err) });
    }
  }

  function scrollDownOnce() {
    window.scrollBy(0, Math.max(window.innerHeight * 1.4, 900));
  }

  window.__ReelSeriesBridge = {
    version: 1,
    fetchMediaInfo,
    fetchProfileId,
    fetchUserClips,
    extractReelMetaFromPage,
    scrapeReelsDom,
    scrollDownOnce
  };
})();
