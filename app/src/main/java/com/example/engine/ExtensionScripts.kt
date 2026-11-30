package com.example.engine

import com.example.data.BrowserExtensionEntity

object BuiltInExtensionsCatalog {
    const val ID_TRACKER_SHIELD = "ext_vulpis_tracker_shield"
    const val ID_DARK_READER = "ext_vulpis_dark_reader"
    const val ID_JSON_PRETTY = "ext_vulpis_json_pretty"
    const val ID_TECH_DETECTOR = "ext_vulpis_tech_detector"
    const val ID_ALLOW_COPY = "ext_vulpis_allow_copy"
    const val ID_PERF_HUD = "ext_vulpis_perf_hud"

    private const val DEFAULT_TRACKER_DOMAINS =
        "doubleclick.net,googlesyndication.com,google-analytics.com,googletagmanager.com," +
            "googleadservices.com,adservice.google.com,facebook.net,connect.facebook.net," +
            "scorecardresearch.com,taboola.com,outbrain.com,criteo.com,hotjar.com," +
            "mixpanel.com,segment.io,amplitude.com,adsrvr.org,pubmatic.com,rubiconproject.com"

    fun defaultExtensions(): List<BrowserExtensionEntity> = listOf(
        BrowserExtensionEntity(
            id = ID_TRACKER_SHIELD,
            name = "درع حجب المتتبعات والإعلانات",
            description = "يعترض ويحجب طلبات التتبع والتحليلات والإعلانات على مستوى الشبكة مع عداد مباشر في أدوات المطور.",
            version = "2.4.0",
            author = "Vulpis Core",
            category = "الخصوصية",
            iconKey = "shield",
            urlPattern = "*",
            blockedDomainsCsv = DEFAULT_TRACKER_DOMAINS,
            cssCode = "[id*='google_ads'], [class*='ad-banner'], .adsbygoogle, iframe[src*='doubleclick'] { display: none !important; }",
            isEnabled = true,
            isBuiltIn = true
        ),
        BrowserExtensionEntity(
            id = ID_DARK_READER,
            name = "القارئ الليلي الذكي (Dark Reader)",
            description = "يحول المواقع ذات الخلفية الفاتحة إلى وضع ليلي مريح للعين مع الحفاظ على ألوان الصور والفيديو.",
            version = "1.9.2",
            author = "Vulpis Labs",
            category = "المظهر",
            iconKey = "dark_mode",
            urlPattern = "*",
            cssCode = """
                html { filter: invert(90%) hue-rotate(180deg) !important; background: #11141f !important; }
                img, video, picture, canvas, svg, iframe { filter: invert(100%) hue-rotate(180deg) !important; }
            """.trimIndent(),
            isEnabled = false,
            isBuiltIn = true
        ),
        BrowserExtensionEntity(
            id = ID_JSON_PRETTY,
            name = "منسق استجابات JSON",
            description = "يكتشف صفحات API وملفات JSON الخام وينسقها تلقائياً مع تلوين صيغ المفاتيح والقيم.",
            version = "1.5.0",
            author = "Vulpis DevTools",
            category = "المطورين",
            iconKey = "data_object",
            urlPattern = "*",
            jsCode = """
                (function() {
                  try {
                    if (document.getElementById('__vulpis_json_view')) return;
                    var pre = document.body && document.body.children.length === 1 && document.body.children[0].tagName === 'PRE' ? document.body.children[0] : null;
                    var raw = pre ? pre.textContent.trim() : (document.contentType && document.contentType.indexOf('json') !== -1 ? document.body.innerText.trim() : '');
                    if (!raw || (raw[0] !== '{' && raw[0] !== '[')) return;
                    var parsed = JSON.parse(raw);
                    var formatted = JSON.stringify(parsed, null, 2);
                    var esc = formatted.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
                    var colored = esc.replace(/("(\\u[a-zA-Z0-9]{4}|\\[^u]|[^\\"])*"(\s*:)?|\b(true|false|null)\b|-?\d+(?:\.\d*)?(?:[eE][+\-]?\d+)?)/g, function(m) {
                      var cls = '#38BDF8';
                      if (/^"/.test(m)) cls = /:$/.test(m) ? '#FF8B5E' : '#4ADE80';
                      else if (/true|false/.test(m)) cls = '#C084FC';
                      else if (/null/.test(m)) cls = '#94A3B8';
                      return '<span style="color:' + cls + '">' + m + '</span>';
                    });
                    document.body.style.background = '#0C0E17';
                    document.body.style.color = '#E2E8F0';
                    document.body.style.margin = '0';
                    document.body.style.padding = '16px';
                    document.body.innerHTML = '<div id="__vulpis_json_view" style="font-family:monospace;font-size:13px;line-height:1.6;white-space:pre-wrap;word-break:break-word;">' +
                      '<div style="color:#00D4FF;font-weight:bold;margin-bottom:12px;border-bottom:1px solid #2F3756;padding-bottom:8px;">Vulpis JSON Prettifier (' + raw.length + ' bytes)</div>' +
                      colored + '</div>';
                  } catch(e) {}
                })();
            """.trimIndent(),
            isEnabled = true,
            isBuiltIn = true
        ),
        BrowserExtensionEntity(
            id = ID_TECH_DETECTOR,
            name = "كاشف تقنيات الموقع (Stack Sniffer)",
            description = "يحلل أطر العمل والمكتبات المستخدمة في الموقع (React, Next.js, Vue, Tailwind, WordPress) ويرسلها لتبويب الأداء.",
            version = "1.3.1",
            author = "Vulpis DevTools",
            category = "تحليل",
            iconKey = "radar",
            urlPattern = "*",
            jsCode = """
                (function() {
                  var stack = [];
                  if (window.__NEXT_DATA__) stack.push('Next.js');
                  if (window.React || document.querySelector('[data-reactroot],[data-reactid]')) stack.push('React');
                  if (window.__VUE__ || window.Vue) stack.push('Vue.js');
                  if (window.ng || document.querySelector('[ng-version]')) stack.push('Angular');
                  if (window.jQuery || window.$ && window.$.fn && window.$.fn.jquery) stack.push('jQuery');
                  if (document.querySelector('meta[name="generator"][content*="WordPress"]')) stack.push('WordPress');
                  if (document.querySelector('script[src*="cloudflare"], link[href*="cloudflare"]')) stack.push('Cloudflare');
                  if (document.querySelector('[class*="flex "][class*="bg-"], [class*="text-sm"]')) stack.push('Tailwind CSS');
                  if (document.querySelector('link[href*="bootstrap"], script[src*="bootstrap"]')) stack.push('Bootstrap');
                  if (stack.length === 0) stack.push('HTML5 / Vanilla JS');
                  window.__vulpisDetectedStack = stack;
                })();
            """.trimIndent(),
            isEnabled = true,
            isBuiltIn = true
        ),
        BrowserExtensionEntity(
            id = ID_ALLOW_COPY,
            name = "إلغاء قيود النسخ والتحديد",
            description = "يفك قفل تحديد النصوص والنقر بزر الفأرة الأيمن والنسخ على المواقع المقيدة.",
            version = "1.2.0",
            author = "Vulpis Community",
            category = "إنتاجية",
            iconKey = "content_copy",
            urlPattern = "*",
            cssCode = "* { user-select: text !important; -webkit-user-select: text !important; }",
            jsCode = """
                (function() {
                  ['copy','cut','selectstart','contextmenu'].forEach(function(ev) {
                    document.addEventListener(ev, function(e) { e.stopPropagation(); }, true);
                  });
                })();
            """.trimIndent(),
            isEnabled = false,
            isBuiltIn = true
        ),
        BrowserExtensionEntity(
            id = ID_PERF_HUD,
            name = "مؤشر الأداء العائم (Vitals HUD)",
            description = "يعرض شريطاً مصغراً فوق الصفحة بزمن الاستجابة TTFB وعدد عناصر DOM وزمن التحميل الكامل.",
            version = "1.1.0",
            author = "Vulpis DevTools",
            category = "المطورين",
            iconKey = "speed",
            urlPattern = "*",
            jsCode = """
                (function() {
                  try {
                    var old = document.getElementById('__vulpis_perf_hud');
                    if (old) old.remove();
                    var nav = performance.getEntriesByType && performance.getEntriesByType('navigation')[0];
                    var ttfb = nav ? Math.round(nav.responseStart - nav.requestStart) : 0;
                    var load = nav ? Math.round(nav.loadEventEnd - nav.startTime) : 0;
                    var nodes = document.getElementsByTagName('*').length;
                    var badge = document.createElement('div');
                    badge.id = '__vulpis_perf_hud';
                    badge.style.cssText = 'position:fixed;bottom:12px;left:12px;z-index:2147483647;background:rgba(12,14,23,0.9);color:#00D4FF;border:1px solid #FF6B35;border-radius:10px;padding:6px 10px;font:600 11px monospace;box-shadow:0 4px 16px rgba(0,0,0,0.45);direction:ltr;';
                    badge.textContent = 'TTFB ' + Math.max(0, ttfb) + 'ms | DOM ' + nodes + ' | Load ' + Math.max(0, load) + 'ms';
                    badge.onclick = function() { badge.remove(); };
                    document.body && document.body.appendChild(badge);
                  } catch(e) {}
                })();
            """.trimIndent(),
            isEnabled = false,
            isBuiltIn = true
        )
    )
}

object ExtensionScripts {

    /**
     * Injected into every loaded page to instrument fetch(), XMLHttpRequest, Performance timings,
     * Storage snapshots, and DOM inspection. Protected by a per-session random bridgeToken nonce.
     */
    /**
     * Ensures every opened website fits cleanly to the device screen width:
     * - Adds a responsive device-width viewport with viewport-fit=cover if missing.
     * - Fits legacy fixed-width pages (e.g. width=980 or overflowing scrollWidth) to the exact screen width.
     * - Applies non-destructive overflow-x: clip so pages never clip or jitter horizontally.
     */
    fun buildAutoFitScreenScript(viewportWidthDp: Int = 0): String {
        val safeVw = viewportWidthDp.coerceIn(0, 2560)
        return """
            (function() {
              try {
                if (window.__vulpisDesktopViewportObs) {
                  try { window.__vulpisDesktopViewportObs.disconnect(); } catch (e) {}
                  window.__vulpisDesktopViewportObs = null;
                }
                var head = document.head || document.getElementsByTagName('head')[0] || document.documentElement;
                if (!head) return;

                var screenW = ($safeVw > 0) ? $safeVw : Math.min(window.screen.width || 390, window.innerWidth || 390);
                if (!screenW || screenW < 240) screenW = 390;

                var metas = document.querySelectorAll('meta[name="viewport"], meta[name="Viewport"], meta[name="VIEWPORT"]');
                if (metas.length === 0) {
                  var meta = document.createElement('meta');
                  meta.setAttribute('name', 'viewport');
                  meta.setAttribute('content', 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes, viewport-fit=cover');
                  head.appendChild(meta);
                } else {
                  for (var i = 0; i < metas.length; i++) {
                    var content = (metas[i].getAttribute('content') || '').trim();
                    var widthMatch = content.match(/width\s*=\s*(\d+)/i);
                    if (widthMatch) {
                      var declaredW = parseInt(widthMatch[1], 10);
                      if (declaredW > screenW + 20) {
                        var fitScale = Math.max(0.25, Math.min(1.0, screenW / declaredW)).toFixed(3);
                        content = 'width=' + declaredW + ', initial-scale=' + fitScale + ', minimum-scale=' + fitScale + ', maximum-scale=5.0, user-scalable=yes, viewport-fit=cover';
                      }
                    } else if (content.indexOf('viewport-fit') === -1) {
                      content = content ? (content + ', viewport-fit=cover') : 'width=device-width, initial-scale=1.0, viewport-fit=cover';
                    }
                    if (metas[i].getAttribute('content') !== content) {
                      metas[i].setAttribute('content', content);
                    }
                  }
                }

                if (!document.getElementById('__vulpis_autofit_style')) {
                  var st = document.createElement('style');
                  st.id = '__vulpis_autofit_style';
                  st.textContent =
                    'html, body { max-width: 100% !important; overflow-x: clip !important; } ' +
                    'img, video, iframe, canvas { max-width: 100%; }';
                  head.appendChild(st);
                }

                document.documentElement.style.minWidth = '';

                function adjustIfStillOverflowing() {
                  try {
                    var docEl = document.documentElement;
                    if (!docEl) return;
                    var scrollW = Math.max(docEl.scrollWidth || 0, document.body ? (document.body.scrollWidth || 0) : 0);
                    if (scrollW > screenW + 24) {
                      var scale = Math.max(0.25, Math.min(1.0, screenW / scrollW)).toFixed(3);
                      var target = 'width=' + scrollW + ', initial-scale=' + scale + ', minimum-scale=' + scale + ', maximum-scale=5.0, user-scalable=yes, viewport-fit=cover';
                      var curMetas = document.querySelectorAll('meta[name="viewport"], meta[name="Viewport"], meta[name="VIEWPORT"]');
                      for (var j = 0; j < curMetas.length; j++) {
                        curMetas[j].setAttribute('content', target);
                      }
                    }
                    window.dispatchEvent(new Event('resize'));
                  } catch (e) {}
                }

                if (document.readyState === 'complete' || document.readyState === 'interactive') {
                  adjustIfStillOverflowing();
                } else {
                  document.addEventListener('DOMContentLoaded', adjustIfStillOverflowing, { once: true });
                }
              } catch (e) {}
            })();
        """.trimIndent()
    }

    fun buildDesktopViewportScript(screenWidthDp: Int = 0): String {
        val safeScreenW = screenWidthDp.coerceIn(0, 2560)
        return """
        (function() {
          try {
            var oldAutoFit = document.getElementById('__vulpis_autofit_style');
            if (oldAutoFit) oldAutoFit.remove();
            var DESKTOP_WIDTH = 1280;
            var screenW = ($safeScreenW > 0) ? $safeScreenW : (window.screen && window.screen.width ? window.screen.width : 390);
            var fitScale = Math.max(0.20, Math.min(1.0, screenW / DESKTOP_WIDTH)).toFixed(3);
            var TARGET_CONTENT = 'width=' + DESKTOP_WIDTH + ', initial-scale=' + fitScale + ', minimum-scale=' + fitScale + ', maximum-scale=5.0, user-scalable=yes, viewport-fit=cover';
            function applyDesktopViewport() {
              var head = document.head || document.getElementsByTagName('head')[0] || document.documentElement;
              if (!head) return;
              var metas = document.querySelectorAll('meta[name="viewport"], meta[name="Viewport"], meta[name="VIEWPORT"]');
              if (metas.length === 0) {
                var meta = document.createElement('meta');
                meta.setAttribute('name', 'viewport');
                meta.setAttribute('content', TARGET_CONTENT);
                head.appendChild(meta);
              } else {
                for (var i = 0; i < metas.length; i++) {
                  if (metas[i].getAttribute('content') !== TARGET_CONTENT) {
                    metas[i].setAttribute('content', TARGET_CONTENT);
                  }
                }
              }
            }
            try {
              Object.defineProperty(navigator, 'platform', {
                get: function() { return 'Linux x86_64'; },
                configurable: true
              });
              Object.defineProperty(navigator, 'maxTouchPoints', {
                get: function() { return 0; },
                configurable: true
              });
            } catch (e) {}
            applyDesktopViewport();
            if (document.readyState === 'loading') {
              document.addEventListener('DOMContentLoaded', applyDesktopViewport, { once: true });
            }
            if (!window.__vulpisDesktopViewportObs && typeof MutationObserver === 'function') {
              window.__vulpisDesktopViewportObs = new MutationObserver(function() {
                applyDesktopViewport();
              });
              var root = document.head || document.documentElement;
              if (root) {
                window.__vulpisDesktopViewportObs.observe(root, {
                  childList: true,
                  subtree: true,
                  attributes: true,
                  attributeFilter: ['content']
                });
              }
            }
          } catch (e) {}
        })();
    """.trimIndent()
    }

    /**
     * Emulates a specific CSS viewport width (e.g. 375px Mobile, 768px Tablet, 1280px Desktop)
     * scaled to fit the current screen width, or restores natural responsive device-width
     * when widthPx <= 0, firing a resize event so responsive media queries update immediately.
     */
    fun buildViewportPresetScript(widthPx: Int, screenWidthDp: Int = 0): String {
        val safeWidth = widthPx.coerceIn(0, 2560)
        val safeScreenW = screenWidthDp.coerceIn(0, 2560)
        return """
            (function() {
              try {
                if (window.__vulpisDesktopViewportObs && $safeWidth !== 1280) {
                  try { window.__vulpisDesktopViewportObs.disconnect(); } catch (e) {}
                  window.__vulpisDesktopViewportObs = null;
                }
                if ($safeWidth > 0) {
                  var oldFit = document.getElementById('__vulpis_autofit_style');
                  if (oldFit) oldFit.remove();
                }
                var head = document.head || document.getElementsByTagName('head')[0] || document.documentElement;
                if (!head) return;
                var screenW = ($safeScreenW > 0) ? $safeScreenW : (window.screen && window.screen.width ? window.screen.width : 390);
                var target = ($safeWidth > 0)
                  ? ('width=$safeWidth, initial-scale=' + Math.max(0.20, Math.min(1.0, screenW / $safeWidth)).toFixed(3) + ', minimum-scale=' + Math.max(0.20, Math.min(1.0, screenW / $safeWidth)).toFixed(3) + ', maximum-scale=5.0, user-scalable=yes, viewport-fit=cover')
                  : 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes, viewport-fit=cover';
                var metas = document.querySelectorAll('meta[name="viewport"], meta[name="Viewport"], meta[name="VIEWPORT"]');
                if (metas.length === 0) {
                  var meta = document.createElement('meta');
                  meta.setAttribute('name', 'viewport');
                  meta.setAttribute('content', target);
                  head.appendChild(meta);
                } else {
                  for (var i = 0; i < metas.length; i++) {
                    metas[i].setAttribute('content', target);
                  }
                }
                if ($safeWidth > 0) {
                  document.documentElement.style.minWidth = '${safeWidth}px';
                } else {
                  document.documentElement.style.minWidth = '';
                }
                window.dispatchEvent(new Event('resize'));
              } catch (e) {}
            })();
        """.trimIndent()
    }

    fun buildTelemetryBootstrapScript(bridgeToken: String): String {
        val safeToken = bridgeToken.replace("'", "")
        return """
            (function() {
              var TOKEN = '$safeToken';
              if (window.__vulpisBridgeReady) return;
              window.__vulpisBridgeReady = true;

              function send(type, payload) {
                try {
                  if (window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry) {
                    window.VulpisDevBridge.onTelemetry(TOKEN, type, JSON.stringify(payload));
                  }
                } catch (e) {}
              }

              // Wrap fetch()
              if (window.fetch) {
                var origFetch = window.fetch;
                window.fetch = function(input, init) {
                  var started = Date.now();
                  var reqUrl = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
                  var method = (init && init.method) ? init.method.toUpperCase() : ((input && input.method) ? input.method.toUpperCase() : 'GET');
                  var reqBody = (init && typeof init.body === 'string') ? init.body.slice(0, 1500) : '';
                  var reqHeaders = {};
                  try {
                    if (init && init.headers) {
                      if (init.headers.forEach) init.headers.forEach(function(v, k){ reqHeaders[k] = v; });
                      else Object.assign(reqHeaders, init.headers);
                    }
                  } catch(e) {}

                  return origFetch.apply(this, arguments).then(function(resp) {
                    var duration = Date.now() - started;
                    var respHeaders = {};
                    try { resp.headers.forEach(function(v, k){ respHeaders[k] = v; }); } catch(e) {}
                    var mime = respHeaders['content-type'] || '';
                    try {
                      resp.clone().text().then(function(txt) {
                        send('xhr_fetch', {
                          url: resp.url || reqUrl,
                          method: method,
                          status: resp.status,
                          statusText: resp.statusText || '',
                          durationMs: duration,
                          sizeBytes: txt ? txt.length : 0,
                          mimeType: mime,
                          requestHeaders: reqHeaders,
                          responseHeaders: respHeaders,
                          requestBody: reqBody,
                          responseBody: txt ? txt.slice(0, 3000) : ''
                        });
                      }).catch(function() {
                        var cl = parseInt(respHeaders['content-length'] || '0', 10) || 0;
                        send('xhr_fetch', {
                          url: resp.url || reqUrl,
                          method: method,
                          status: resp.status,
                          statusText: resp.statusText || '',
                          durationMs: duration,
                          sizeBytes: cl,
                          mimeType: mime,
                          requestHeaders: reqHeaders,
                          responseHeaders: respHeaders,
                          requestBody: reqBody,
                          responseBody: ''
                        });
                      });
                    } catch(e) {}
                    return resp;
                  }).catch(function(err) {
                    send('xhr_fetch', {
                      url: reqUrl,
                      method: method,
                      status: 0,
                      statusText: String(err),
                      durationMs: Date.now() - started,
                      sizeBytes: 0,
                      mimeType: '',
                      requestHeaders: reqHeaders,
                      responseHeaders: {},
                      requestBody: reqBody,
                      responseBody: ''
                    });
                    throw err;
                  });
                };
              }

              // Wrap XMLHttpRequest
              if (window.XMLHttpRequest) {
                var origOpen = XMLHttpRequest.prototype.open;
                var origSend = XMLHttpRequest.prototype.send;
                var origSetHeader = XMLHttpRequest.prototype.setRequestHeader;
                XMLHttpRequest.prototype.open = function(method, url) {
                  this.__vMethod = (method || 'GET').toUpperCase();
                  this.__vUrl = url || '';
                  this.__vHeaders = {};
                  return origOpen.apply(this, arguments);
                };
                XMLHttpRequest.prototype.setRequestHeader = function(k, v) {
                  if (this.__vHeaders) this.__vHeaders[k] = v;
                  return origSetHeader.apply(this, arguments);
                };
                XMLHttpRequest.prototype.send = function(body) {
                  var xhr = this;
                  var started = Date.now();
                  var reqBody = (typeof body === 'string') ? body.slice(0, 1500) : '';
                  xhr.addEventListener('loadend', function() {
                    var respHeaders = {};
                    try {
                      var raw = xhr.getAllResponseHeaders() || '';
                      raw.trim().split(/[\r\n]+/).forEach(function(line) {
                        var idx = line.indexOf(':');
                        if (idx > 0) respHeaders[line.slice(0, idx).trim()] = line.slice(idx + 1).trim();
                      });
                    } catch(e) {}
                    var text = '';
                    try { text = (xhr.responseType === '' || xhr.responseType === 'text') ? (xhr.responseText || '') : ''; } catch(e) {}
                    send('xhr_fetch', {
                      url: xhr.responseURL || xhr.__vUrl,
                      method: xhr.__vMethod || 'GET',
                      status: xhr.status || 0,
                      statusText: xhr.statusText || '',
                      durationMs: Date.now() - started,
                      sizeBytes: text.length,
                      mimeType: respHeaders['content-type'] || '',
                      requestHeaders: xhr.__vHeaders || {},
                      responseHeaders: respHeaders,
                      requestBody: reqBody,
                      responseBody: text.slice(0, 3000)
                    });
                  });
                  return origSend.apply(this, arguments);
                };
              }

              // Capture unhandled errors & promise rejections with Stack Traces
              window.addEventListener('error', function(ev) {
                try {
                  var stack = (ev.error && ev.error.stack) ? String(ev.error.stack).slice(0, 2000) : '';
                  send('console_stack', {
                    severity: 'ERROR',
                    message: ev.message || 'Uncaught Error',
                    source: ev.filename || location.href,
                    lineNumber: ev.lineno || 0,
                    stackTrace: stack
                  });
                } catch(e) {}
              });
              window.addEventListener('unhandledrejection', function(ev) {
                try {
                  var reason = ev.reason;
                  var msg = (reason && reason.message) ? reason.message : String(reason || 'Unhandled Promise Rejection');
                  var stack = (reason && reason.stack) ? String(reason.stack).slice(0, 2000) : '';
                  send('console_stack', {
                    severity: 'ERROR',
                    message: 'UnhandledRejection: ' + msg,
                    source: location.href,
                    lineNumber: 0,
                    stackTrace: stack
                  });
                } catch(e) {}
              });
              if (window.console && !window.__vulpisConsoleHooked) {
                window.__vulpisConsoleHooked = true;
                var formatArg = function(a) {
                  if (a === null) return 'null';
                  if (a === undefined) return 'undefined';
                  if (typeof a === 'string') return a;
                  if (a instanceof Error) return a.name + ': ' + a.message;
                  if (typeof a === 'object') {
                    try {
                      var seen = [];
                      return JSON.stringify(a, function(k, v) {
                        if (typeof v === 'object' && v !== null) {
                          if (seen.indexOf(v) !== -1) return '[Circular]';
                          seen.push(v);
                        }
                        return v;
                      });
                    } catch(e) { return String(a); }
                  }
                  return String(a);
                };
                var wrapConsole = function(methodName, severityName, includeStack) {
                  var orig = console[methodName];
                  if (typeof orig !== 'function') return;
                  console[methodName] = function() {
                    try {
                      var args = Array.prototype.slice.call(arguments);
                      var msg = args.map(formatArg).join(' ');
                      var stack = '';
                      if (includeStack) {
                        var errObj = args.find(function(a) { return a && a.stack; });
                        stack = errObj ? String(errObj.stack).slice(0, 1500) : (new Error().stack || '').split('\n').slice(2, 8).join('\n');
                      }
                      send('console_stack', {
                        severity: severityName,
                        message: msg.slice(0, 1500),
                        source: location.href,
                        lineNumber: 0,
                        stackTrace: stack
                      });
                    } catch(e) {}
                    return orig.apply(console, arguments);
                  };
                };
                wrapConsole('log', 'LOG', false);
                wrapConsole('debug', 'LOG', false);
                wrapConsole('info', 'INFO', false);
                wrapConsole('table', 'INFO', false);
                wrapConsole('warn', 'WARN', true);
                wrapConsole('error', 'ERROR', true);
                if (typeof console.assert === 'function') {
                  var origAssert = console.assert;
                  console.assert = function(cond) {
                    if (!cond) {
                      try {
                        var rest = Array.prototype.slice.call(arguments, 1);
                        var msg = 'Assertion failed' + (rest.length ? ': ' + rest.map(formatArg).join(' ') : '');
                        send('console_stack', {
                          severity: 'ERROR',
                          message: msg.slice(0, 1500),
                          source: location.href,
                          lineNumber: 0,
                          stackTrace: (new Error().stack || '').split('\n').slice(2, 8).join('\n')
                        });
                      } catch(e) {}
                    }
                    return origAssert.apply(console, arguments);
                  };
                }
              }

              // Real-time Resource Timing observer for incoming asset byte volume
              if (!window.__vulpisResObsHooked && typeof PerformanceObserver === 'function') {
                window.__vulpisResObsHooked = true;
                try {
                  var resObs = new PerformanceObserver(function(list) {
                    var entries = list.getEntries ? list.getEntries() : [];
                    for (var i = 0; i < entries.length; i++) {
                      var r = entries[i];
                      var initType = String(r.initiatorType || 'other').toLowerCase();
                      if (initType === 'fetch' || initType === 'xmlhttprequest') continue;
                      var bytes = Math.max(0, Math.round(r.transferSize || r.encodedBodySize || r.decodedBodySize || 0));
                      if (bytes <= 0 || !r.name) continue;
                      send('resource_timing', {
                        url: String(r.name).slice(0, 500),
                        initiatorType: initType,
                        durationMs: Math.max(0, Math.round(r.duration || 0)),
                        sizeBytes: bytes
                      });
                    }
                  });
                  resObs.observe({ type: 'resource', buffered: true });
                } catch(e) {}
              }

              // Expose helper collectors
              window.__vulpisCollectPerf = function() {
                try {
                  var nav = performance.getEntriesByType && performance.getEntriesByType('navigation')[0];
                  var res = performance.getEntriesByType ? performance.getEntriesByType('resource') : [];
                  var topRes = [];
                  for (var i = 0; i < Math.min(res.length, 25); i++) {
                    var r = res[i];
                    topRes.push({
                      name: String(r.name || '').slice(0, 180),
                      initiatorType: String(r.initiatorType || 'other'),
                      durationMs: Math.max(0, Math.round(r.duration || 0)),
                      transferSize: Math.max(0, Math.round(r.transferSize || r.encodedBodySize || 0))
                    });
                  }
                  send('perf', {
                    dnsMs: nav ? Math.max(0, Math.round(nav.domainLookupEnd - nav.domainLookupStart)) : 0,
                    tcpMs: nav ? Math.max(0, Math.round(nav.connectEnd - nav.connectStart)) : 0,
                    ttfbMs: nav ? Math.max(0, Math.round(nav.responseStart - nav.requestStart)) : 0,
                    domReadyMs: nav ? Math.max(0, Math.round(nav.domContentLoadedEventEnd - nav.startTime)) : 0,
                    loadMs: nav ? Math.max(0, Math.round(nav.loadEventEnd - nav.startTime)) : 0,
                    resourceCount: res.length,
                    domNodes: document.getElementsByTagName('*').length,
                    stack: window.__vulpisDetectedStack || [],
                    resources: topRes
                  });
                } catch(e) {}
              };

              window.__vulpisCollectDom = function() {
                try {
                  var html = document.documentElement ? document.documentElement.outerHTML : '';
                  send('dom', {
                    title: document.title || '',
                    metaCount: document.querySelectorAll('meta').length,
                    linkCount: document.querySelectorAll('a').length,
                    scriptCount: document.querySelectorAll('script').length,
                    imageCount: document.querySelectorAll('img').length,
                    formCount: document.querySelectorAll('form').length,
                    htmlPreview: html.slice(0, 14000)
                  });
                } catch(e) {}
              };

              window.__vulpisCollectSources = function() {
                try {
                  var html = document.documentElement ? document.documentElement.outerHTML.slice(0, 24000) : '';
                  var cssParts = [];
                  document.querySelectorAll('style').forEach(function(st, idx) {
                    if (!st.getAttribute('data-vulpis-ext')) {
                      cssParts.push('/* <style #' + (idx + 1) + '> */\n' + (st.textContent || '').trim());
                    }
                  });
                  document.querySelectorAll('link[rel="stylesheet"]').forEach(function(lk) {
                    cssParts.push('/* External stylesheet: ' + (lk.href || lk.getAttribute('href') || '') + ' */');
                  });
                  try {
                    for (var s = 0; s < document.styleSheets.length; s++) {
                      var sheet = document.styleSheets[s];
                      if (sheet.href && sheet.cssRules) {
                        var rulesText = [];
                        for (var r = 0; r < Math.min(sheet.cssRules.length, 40); r++) {
                          rulesText.push(sheet.cssRules[r].cssText);
                        }
                        if (rulesText.length) cssParts.push('/* Rules from ' + sheet.href + ' */\n' + rulesText.join('\n'));
                      }
                    }
                  } catch(e) {}

                  var jsParts = [];
                  document.querySelectorAll('script').forEach(function(sc, idx) {
                    if (sc.src) {
                      jsParts.push('// External script #' + (idx + 1) + ': ' + sc.src);
                    } else if (sc.textContent && sc.textContent.trim()) {
                      jsParts.push('// Inline <script #' + (idx + 1) + '>\n' + sc.textContent.trim().slice(0, 3000));
                    }
                  });

                  var jsonParts = [];
                  document.querySelectorAll('script[type*="json"]').forEach(function(sc, idx) {
                    if (sc.textContent && sc.textContent.trim()) {
                      jsonParts.push(sc.textContent.trim());
                    }
                  });
                  if (jsonParts.length === 0 && document.body) {
                    var bodyTxt = (document.body.innerText || '').trim();
                    if ((bodyTxt.startsWith('{') || bodyTxt.startsWith('[')) && bodyTxt.length < 24000) {
                      jsonParts.push(bodyTxt);
                    }
                  }

                  send('sources', {
                    url: location.href,
                    html: html,
                    css: cssParts.join('\n\n').slice(0, 20000),
                    javascript: jsParts.join('\n\n').slice(0, 20000),
                    json: jsonParts.join('\n\n').slice(0, 20000)
                  });
                } catch(e) {}
              };

              window.__vulpisScanSecurity = function() {
                try {
                  var isHttps = location.protocol === 'https:';
                  var mixed = [];
                  if (isHttps) {
                    var attrs = [
                      ['img[src^="http://"]', 'src'],
                      ['script[src^="http://"]', 'src'],
                      ['link[href^="http://"]', 'href'],
                      ['iframe[src^="http://"]', 'src'],
                      ['audio[src^="http://"], video[src^="http://"]', 'src']
                    ];
                    attrs.forEach(function(pair) {
                      document.querySelectorAll(pair[0]).forEach(function(el) {
                        var u = el.getAttribute(pair[1]);
                        if (u && mixed.indexOf(u) === -1 && mixed.length < 30) mixed.push(u);
                      });
                    });
                  }
                  var insecureForms = 0;
                  document.querySelectorAll('form[action^="http://"]').forEach(function() { insecureForms++; });
                  var metaCspEl = document.querySelector('meta[http-equiv="Content-Security-Policy" i]');
                  var metaCsp = metaCspEl ? (metaCspEl.getAttribute('content') || '') : '';
                  send('security_scan', {
                    url: location.href,
                    isHttps: isHttps,
                    mixedContentUrls: mixed,
                    insecureFormCount: insecureForms,
                    metaCsp: metaCsp.slice(0, 1000)
                  });
                } catch(e) {}
              };

              window.__vulpisCollectStorage = function() {
                try {
                  var ls = [];
                  for (var i = 0; i < Math.min(localStorage.length, 40); i++) {
                    var k = localStorage.key(i);
                    ls.push([k, (localStorage.getItem(k) || '').slice(0, 400)]);
                  }
                  var ss = [];
                  for (var j = 0; j < Math.min(sessionStorage.length, 40); j++) {
                    var sk = sessionStorage.key(j);
                    ss.push([sk, (sessionStorage.getItem(sk) || '').slice(0, 400)]);
                  }
                  send('storage', { localStorage: ls, sessionStorage: ss });
                } catch(e) {
                  send('storage', { localStorage: [], sessionStorage: [] });
                }
              };
            })();
        """.trimIndent()
    }

    fun buildExtensionInjectionScript(extensions: List<BrowserExtensionEntity>, pageUrl: String): String {
        val sb = StringBuilder()
        sb.append("(function() {\n")
        sb.append("document.querySelectorAll('style[data-vulpis-ext]').forEach(function(el){ el.remove(); });\n")

        extensions.filter { it.isEnabled && UrlUtils.matchesExtensionPattern(pageUrl, it.urlPattern) }
            .forEach { ext ->
                if (ext.cssCode.isNotBlank()) {
                    val escapedCss = ext.cssCode
                        .replace("\\", "\\\\")
                        .replace("`", "\\`")
                        .replace("\$", "\\\$")
                    val safeId = ext.id.replace("'", "")
                    sb.append(
                        """
                        try {
                          var st = document.createElement('style');
                          st.setAttribute('data-vulpis-ext', '$safeId');
                          st.textContent = `$escapedCss`;
                          (document.head || document.documentElement).appendChild(st);
                        } catch(e) {}
                        """.trimIndent()
                    ).append("\n")
                }
                if (ext.jsCode.isNotBlank()) {
                    sb.append("try {\n").append(ext.jsCode).append("\n} catch(e) { console.warn('[Vulpis Ext]', e); }\n")
                }
            }

        sb.append("if (window.__vulpisCollectPerf) setTimeout(window.__vulpisCollectPerf, 350);\n")
        sb.append("})();")
        return sb.toString()
    }

    private fun escapeJsSingleQuoted(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\r", "")
            .replace("\n", "\\n")

    fun buildCssSelectorQueryScript(bridgeToken: String, selector: String): String {
        val safeToken = bridgeToken.replace("'", "")
        val escapedSel = escapeJsSingleQuoted(selector)
        return """
            (function() {
              try {
                var nodes = document.querySelectorAll('$escapedSel');
                var out = [];
                for (var i = 0; i < Math.min(nodes.length, 30); i++) {
                  var el = nodes[i];
                  var tag = el.tagName.toLowerCase();
                  var idPart = el.id ? '#' + el.id : '';
                  var clsPart = (el.className && typeof el.className === 'string' && el.className.trim()) ? '.' + el.className.trim().split(/\s+/).slice(0,2).join('.') : '';
                  var text = (el.innerText || el.getAttribute('content') || el.getAttribute('href') || el.getAttribute('src') || '').trim().slice(0, 90);
                  out.push('<' + tag + idPart + clsPart + '> ' + text);
                }
                if (window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry) {
                  window.VulpisDevBridge.onTelemetry('$safeToken', 'css_query', JSON.stringify({
                    selector: '$escapedSel',
                    total: nodes.length,
                    items: out
                  }));
                }
              } catch(e) {
                if (window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry) {
                  window.VulpisDevBridge.onTelemetry('$safeToken', 'css_query', JSON.stringify({
                    selector: '$escapedSel',
                    total: 0,
                    items: ['خطأ في محدد CSS: ' + e.message]
                  }));
                }
              }
            })();
        """.trimIndent()
    }

    fun buildInspectElementScript(bridgeToken: String, selector: String): String {
        val safeToken = bridgeToken.replace("'", "")
        val escapedSel = escapeJsSingleQuoted(selector)
        return """
            (function() {
              try {
                var el = document.querySelector('$escapedSel');
                if (!el) {
                  window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                    selector: '$escapedSel', tagName: '', textPreview: '', attributes: [], computedStyles: [], statusMessage: 'لم يتم العثور على عنصر مطابق'
                  }));
                  return;
                }
                var attrs = [];
                for (var i = 0; i < Math.min(el.attributes.length, 25); i++) {
                  var a = el.attributes[i];
                  attrs.push([a.name, (a.value || '').slice(0, 200)]);
                }
                var cs = window.getComputedStyle(el);
                var props = ['display','position','width','height','color','background-color','font-family','font-size','font-weight','margin','padding','border-radius','z-index','opacity'];
                var styles = props.map(function(p) { return [p, cs.getPropertyValue(p) || '']; });
                window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                  selector: '$escapedSel',
                  tagName: el.tagName.toLowerCase(),
                  textPreview: (el.textContent || '').trim().slice(0, 300),
                  attributes: attrs,
                  computedStyles: styles,
                  statusMessage: 'تم فحص العنصر بنجاح'
                }));
              } catch(e) {
                window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                  selector: '$escapedSel', tagName: '', textPreview: '', attributes: [], computedStyles: [], statusMessage: 'خطأ: ' + e.message
                }));
              }
            })();
        """.trimIndent()
    }

    fun buildEditDomScript(
        bridgeToken: String,
        selector: String,
        action: String,
        property: String,
        value: String
    ): String {
        val safeToken = bridgeToken.replace("'", "")
        val escapedSel = escapeJsSingleQuoted(selector)
        val escapedAction = escapeJsSingleQuoted(action)
        val escapedProp = escapeJsSingleQuoted(property)
        val escapedVal = escapeJsSingleQuoted(value)
        return """
            (function() {
              try {
                var el = document.querySelector('$escapedSel');
                if (!el) {
                  window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                    selector: '$escapedSel', tagName: '', textPreview: '', attributes: [], computedStyles: [], statusMessage: 'لا يوجد عنصر مطابق للتعديل'
                  }));
                  return;
                }
                var act = '$escapedAction';
                if (act === 'setText') {
                  el.textContent = '$escapedVal';
                } else if (act === 'setAttr' && '$escapedProp') {
                  el.setAttribute('$escapedProp', '$escapedVal');
                } else if (act === 'removeAttr' && '$escapedProp') {
                  el.removeAttribute('$escapedProp');
                } else if (act === 'setStyle' && '$escapedProp') {
                  el.style.setProperty('$escapedProp', '$escapedVal');
                } else if (act === 'removeElement') {
                  el.remove();
                  window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                    selector: '$escapedSel', tagName: '', textPreview: '', attributes: [], computedStyles: [], statusMessage: 'تم إزالة العنصر محلياً من DOM'
                  }));
                  if (window.__vulpisCollectDom) window.__vulpisCollectDom();
                  return;
                }
                if (window.__vulpisCollectDom) window.__vulpisCollectDom();
                var attrs = [];
                for (var i = 0; i < Math.min(el.attributes.length, 25); i++) {
                  attrs.push([el.attributes[i].name, (el.attributes[i].value || '').slice(0, 200)]);
                }
                var cs = window.getComputedStyle(el);
                var props = ['display','position','width','height','color','background-color','font-family','font-size','font-weight','margin','padding','border-radius','z-index','opacity'];
                var styles = props.map(function(p) { return [p, cs.getPropertyValue(p) || '']; });
                window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                  selector: '$escapedSel',
                  tagName: el.tagName.toLowerCase(),
                  textPreview: (el.textContent || '').trim().slice(0, 300),
                  attributes: attrs,
                  computedStyles: styles,
                  statusMessage: 'تم تطبيق التعديل المحلي على DOM بنجاح'
                }));
              } catch(e) {
                window.VulpisDevBridge && window.VulpisDevBridge.onTelemetry('$safeToken', 'dom_inspect', JSON.stringify({
                  selector: '$escapedSel', tagName: '', textPreview: '', attributes: [], computedStyles: [], statusMessage: 'تعذر التعديل: ' + e.message
                }));
              }
            })();
        """.trimIndent()
    }

    fun buildDeleteStorageScript(storageType: String, key: String): String {
        val escapedKey = escapeJsSingleQuoted(key)
        val storeExpr = if (storageType == "session") "sessionStorage" else "localStorage"
        return """
            (function() {
              try {
                $storeExpr.removeItem('$escapedKey');
                if (window.__vulpisCollectStorage) window.__vulpisCollectStorage();
              } catch(e) {}
            })();
        """.trimIndent()
    }

    fun buildClearStorageScript(storageType: String): String {
        val storeExpr = if (storageType == "session") "sessionStorage" else "localStorage"
        return """
            (function() {
              try {
                $storeExpr.clear();
                if (window.__vulpisCollectStorage) window.__vulpisCollectStorage();
              } catch(e) {}
            })();
        """.trimIndent()
    }
}
