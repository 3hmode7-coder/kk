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
                        send('xhr_fetch', {
                          url: resp.url || reqUrl,
                          method: method,
                          status: resp.status,
                          statusText: resp.statusText || '',
                          durationMs: duration,
                          sizeBytes: 0,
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

              // Expose helper collectors
              window.__vulpisCollectPerf = function() {
                try {
                  var nav = performance.getEntriesByType && performance.getEntriesByType('navigation')[0];
                  var res = performance.getEntriesByType ? performance.getEntriesByType('resource') : [];
                  send('perf', {
                    dnsMs: nav ? Math.max(0, Math.round(nav.domainLookupEnd - nav.domainLookupStart)) : 0,
                    tcpMs: nav ? Math.max(0, Math.round(nav.connectEnd - nav.connectStart)) : 0,
                    ttfbMs: nav ? Math.max(0, Math.round(nav.responseStart - nav.requestStart)) : 0,
                    domReadyMs: nav ? Math.max(0, Math.round(nav.domContentLoadedEventEnd - nav.startTime)) : 0,
                    loadMs: nav ? Math.max(0, Math.round(nav.loadEventEnd - nav.startTime)) : 0,
                    resourceCount: res.length,
                    domNodes: document.getElementsByTagName('*').length,
                    stack: window.__vulpisDetectedStack || []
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
                    htmlPreview: html.slice(0, 12000)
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
        // Remove previously injected styles for extensions that were turned off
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

    fun buildCssSelectorQueryScript(bridgeToken: String, selector: String): String {
        val safeToken = bridgeToken.replace("'", "")
        val escapedSel = selector
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "")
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
}
