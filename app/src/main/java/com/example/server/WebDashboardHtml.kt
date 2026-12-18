package com.example.server

object WebDashboardHtml {
  fun build(port: Int, deviceModel: String, androidVersion: String): String {
    val safeModel = escapeHtml(deviceModel)
    val safeAndroid = escapeHtml(androidVersion)
    return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Homedroid — Local Home Server</title>
<style>
  :root {
    --bg: #0B1110;
    --surface: #121B18;
    --surface-2: #182521;
    --border: #233731;
    --text: #EAF4F0;
    --muted: #8FA89E;
    --accent: #2DD4A0;
    --accent-soft: rgba(45, 212, 160, 0.14);
    --warn: #F5B942;
    --err: #F06464;
  }
  body.theme-oled {
    --bg: #000000;
    --surface: #0D0F0E;
    --surface-2: #141917;
    --border: #222926;
  }
  body.theme-light {
    --bg: #F4F7F5;
    --surface: #FFFFFF;
    --surface-2: #EBF1EE;
    --border: #D2DFD9;
    --text: #10201B;
    --muted: #526B62;
    --accent: #0F7657;
    --accent-soft: rgba(15, 118, 87, 0.12);
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.5;
    min-height: 100vh;
  }
  .shell { max-width: 1120px; margin: 0 auto; padding: 20px; }
  header {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    align-items: center;
    gap: 14px;
    padding: 18px 22px;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 20px;
    margin-bottom: 18px;
  }
  .brand { display: flex; align-items: center; gap: 14px; }
  .logo {
    width: 44px; height: 44px; border-radius: 13px;
    background: var(--accent-soft);
    border: 1px solid rgba(45, 212, 160, 0.35);
    display: flex; align-items: center; justify-content: center;
    color: var(--accent); font-weight: 800; font-size: 20px;
  }
  .brand h1 { font-size: 20px; letter-spacing: -0.02em; }
  .brand p { font-size: 13px; color: var(--muted); }
  .actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
  .pill {
    display: inline-flex; align-items: center; gap: 8px;
    padding: 6px 12px; border-radius: 999px;
    background: var(--accent-soft); color: var(--accent);
    font-size: 12px; font-weight: 600;
  }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--accent); box-shadow: 0 0 8px var(--accent); }
  button, .btn {
    border: 1px solid var(--border);
    background: var(--surface-2);
    color: var(--text);
    padding: 8px 14px;
    border-radius: 11px;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    text-decoration: none;
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }
  button.primary, .btn.primary {
    background: var(--accent);
    color: #062118;
    border-color: transparent;
  }
  body.theme-light button.primary, body.theme-light .btn.primary { color: #FFFFFF; }
  button:hover, .btn:hover { opacity: 0.92; }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
    gap: 14px;
    margin-bottom: 18px;
  }
  .card {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 18px;
    padding: 18px;
  }
  .label { font-size: 12px; color: var(--muted); text-transform: uppercase; letter-spacing: 0.06em; font-weight: 600; }
  .value { font-size: 26px; font-weight: 700; margin-top: 4px; font-variant-numeric: tabular-nums; }
  .sub { font-size: 12px; color: var(--muted); margin-top: 4px; }
  .bar { height: 7px; border-radius: 99px; background: var(--surface-2); overflow: hidden; margin-top: 10px; }
  .bar > div { height: 100%; background: var(--accent); border-radius: 99px; transition: width 0.3s ease; }
  .layout-2 {
    display: grid;
    grid-template-columns: 1.45fr 1fr;
    gap: 16px;
    margin-bottom: 18px;
  }
  @media (max-width: 860px) { .layout-2 { grid-template-columns: 1fr; } }
  .card-head {
    display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 10px;
    margin-bottom: 14px;
  }
  .card-head h2 { font-size: 16px; }
  .file-row {
    display: flex; align-items: center; justify-content: space-between; gap: 10px;
    padding: 10px 12px; border-radius: 12px;
    background: var(--surface-2); margin-bottom: 8px;
    border: 1px solid transparent;
  }
  .file-row:hover { border-color: var(--border); }
  .file-name { font-size: 14px; font-weight: 600; word-break: break-word; }
  .file-meta { font-size: 12px; color: var(--muted); }
  .file-actions { display: flex; gap: 6px; flex-shrink: 0; }
  textarea, input[type="text"] {
    width: 100%;
    background: var(--surface-2);
    border: 1px solid var(--border);
    color: var(--text);
    border-radius: 12px;
    padding: 10px 12px;
    font-size: 13px;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  }
  textarea { min-height: 110px; resize: vertical; }
  .logs {
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 12px;
    max-height: 240px;
    overflow-y: auto;
    background: var(--surface-2);
    border-radius: 12px;
    padding: 12px;
  }
  .log-line { padding: 3px 0; border-bottom: 1px solid rgba(255,255,255,0.04); }
  .tag { font-weight: 700; margin-right: 6px; }
  .tag-HTTP { color: var(--accent); }
  .tag-SYS { color: #38BDF8; }
  .tag-WARN { color: var(--warn); }
  .tag-ERR { color: var(--err); }
  .crumb { font-size: 12px; color: var(--muted); margin-bottom: 10px; }
  .modules-wrap { display: flex; flex-wrap: wrap; gap: 8px; }
  .mod-chip {
    padding: 7px 12px; border-radius: 10px; font-size: 12px; font-weight: 600;
    background: var(--surface-2); border: 1px solid var(--border);
  }
  .mod-chip.on { border-color: rgba(45, 212, 160, 0.45); color: var(--accent); background: var(--accent-soft); }
  .toast { font-size: 12px; color: var(--accent); margin-left: 8px; }
</style>
</head>
<body>
<div class="shell">
  <header>
    <div class="brand">
      <div class="logo">H</div>
      <div>
        <h1>Homedroid Dashboard</h1>
        <p>$safeModel • Android $safeAndroid • Port $port</p>
      </div>
    </div>
    <div class="actions">
      <span class="pill"><span class="dot"></span><span id="statusText">Online</span></span>
      <a class="btn" href="/site" target="_blank">Web Host ↗</a>
      <button onclick="cycleTheme()">Theme</button>
    </div>
  </header>

  <section class="grid">
    <div class="card">
      <div class="label">RAM Usage</div>
      <div class="value" id="ramVal">--%</div>
      <div class="sub" id="ramSub">Reading memory…</div>
      <div class="bar"><div id="ramBar" style="width:0%"></div></div>
    </div>
    <div class="card">
      <div class="label">Internal Storage</div>
      <div class="value" id="diskVal">--%</div>
      <div class="sub" id="diskSub">Reading storage…</div>
      <div class="bar"><div id="diskBar" style="width:0%"></div></div>
    </div>
    <div class="card">
      <div class="label">Battery &amp; Temp</div>
      <div class="value" id="batVal">--%</div>
      <div class="sub" id="batSub">-- °C</div>
      <div class="bar"><div id="batBar" style="width:0%"></div></div>
    </div>
    <div class="card">
      <div class="label">Server Activity</div>
      <div class="value" id="reqVal">0</div>
      <div class="sub" id="uptimeSub">Uptime --</div>
    </div>
  </section>

  <section class="card" style="margin-bottom:18px">
    <div class="card-head" style="margin-bottom:10px">
      <h2>Active Modules</h2>
      <span class="sub" id="ipLabel">LAN: --</span>
    </div>
    <div class="modules-wrap" id="modulesList"></div>
  </section>

  <section class="layout-2">
    <div class="card">
      <div class="card-head">
        <h2>Home NAS Files</h2>
        <div class="actions">
          <button onclick="goParent()">↑ Up</button>
          <label class="btn primary">
            Upload
            <input type="file" id="uploadInput" style="display:none" onchange="uploadSelected(this)">
          </label>
        </div>
      </div>
      <div class="crumb" id="crumbPath">/shared</div>
      <div id="filesList"><div class="sub">Loading files…</div></div>
    </div>

    <div class="card">
      <div class="card-head">
        <h2>Clipboard Relay</h2>
        <span class="toast" id="clipStatus"></span>
      </div>
      <textarea id="clipBox" placeholder="Type notes or paste links to share with your phone…"></textarea>
      <div class="actions" style="margin-top:10px">
        <button class="primary" onclick="saveClip()">Send to Phone</button>
        <button onclick="loadClip()">Refresh</button>
      </div>
      <div style="margin-top:18px">
        <div class="label" style="margin-bottom:6px">Quick Endpoints</div>
        <div class="sub" style="font-family:monospace">
          GET /api/health<br>
          GET /api/vitals<br>
          GET /api/files<br>
          GET /site
        </div>
      </div>
    </div>
  </section>

  <section class="card">
    <div class="card-head">
      <h2>Live Server Logs</h2>
      <button onclick="loadLogs()">Refresh</button>
    </div>
    <div class="logs" id="logsBox"><div class="sub">Loading logs…</div></div>
  </section>
</div>

<script>
var currentPath = "";
var themes = ["", "theme-oled", "theme-light"];
var themeIdx = 0;

function cycleTheme() {
  themeIdx = (themeIdx + 1) % themes.length;
  document.body.className = themes[themeIdx];
}

function fmtBytes(b) {
  if (b < 1024) return b + " B";
  if (b < 1048576) return (b / 1024).toFixed(1) + " KB";
  if (b < 1073741824) return (b / 1048576).toFixed(1) + " MB";
  return (b / 1073741824).toFixed(2) + " GB";
}

function fmtUptime(sec) {
  var h = Math.floor(sec / 3600);
  var m = Math.floor((sec % 3600) / 60);
  var s = sec % 60;
  return h + "h " + m + "m " + s + "s";
}

function esc(s) {
  return String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;");
}

function loadVitals() {
  fetch("/api/vitals").then(function(r){ return r.json(); }).then(function(d){
    var ramPct = Math.round((d.ramUsedMb / Math.max(d.ramTotalMb, 1)) * 100);
    var diskPct = Math.round((d.storageUsedMb / Math.max(d.storageTotalMb, 1)) * 100);
    document.getElementById("ramVal").textContent = ramPct + "%";
    document.getElementById("ramSub").textContent = d.ramUsedMb + " / " + d.ramTotalMb + " MB";
    document.getElementById("ramBar").style.width = ramPct + "%";

    document.getElementById("diskVal").textContent = diskPct + "%";
    document.getElementById("diskSub").textContent = (d.storageUsedMb / 1024).toFixed(1) + " / " + (d.storageTotalMb / 1024).toFixed(1) + " GB";
    document.getElementById("diskBar").style.width = diskPct + "%";

    document.getElementById("batVal").textContent = d.batteryPercent + "%";
    document.getElementById("batSub").textContent = d.batteryTempC.toFixed(1) + " °C • " + (d.isCharging ? "Charging" : "Discharging");
    document.getElementById("batBar").style.width = d.batteryPercent + "%";

    document.getElementById("reqVal").textContent = d.requestCount;
    document.getElementById("uptimeSub").textContent = "Uptime " + fmtUptime(d.uptimeSeconds);
    document.getElementById("ipLabel").textContent = "LAN: " + d.ipAddress + " • " + d.networkLabel;
  }).catch(function(){});
}

function loadModules() {
  fetch("/api/modules").then(function(r){ return r.json(); }).then(function(d){
    var html = "";
    (d.modules || []).forEach(function(m){
      html += '<span class="mod-chip ' + (m.enabled ? "on" : "") + '">' + esc(m.name) + ' (' + (m.enabled ? "ON" : "OFF") + ')</span>';
    });
    document.getElementById("modulesList").innerHTML = html;
  }).catch(function(){});
}

function loadFiles(path) {
  currentPath = path || "";
  document.getElementById("crumbPath").textContent = "/shared" + (currentPath ? "/" + currentPath : "");
  fetch("/api/files?path=" + encodeURIComponent(currentPath)).then(function(r){
    if (!r.ok) throw new Error("Disabled");
    return r.json();
  }).then(function(d){
    var list = d.files || [];
    if (!list.length) {
      document.getElementById("filesList").innerHTML = '<div class="sub">This folder is empty.</div>';
      return;
    }
    var html = "";
    list.forEach(function(f){
      var full = f.relativePath;
      if (f.isDirectory) {
        html += '<div class="file-row"><div><div class="file-name">📁 ' + esc(f.name) + '</div><div class="file-meta">' + f.sizeBytes + ' items</div></div>'
          + '<div class="file-actions"><button onclick="loadFiles(\'' + esc(full).replace(/'/g,"\\'") + '\')">Open</button></div></div>';
      } else {
        html += '<div class="file-row"><div><div class="file-name">📄 ' + esc(f.name) + '</div><div class="file-meta">' + fmtBytes(f.sizeBytes) + '</div></div>'
          + '<div class="file-actions"><a class="btn" href="/files/' + encodeURI(full) + '" download>Download</a>'
          + '<button onclick="delFile(\'' + esc(full).replace(/'/g,"\\'") + '\')">✕</button></div></div>';
      }
    });
    document.getElementById("filesList").innerHTML = html;
  }).catch(function(){
    document.getElementById("filesList").innerHTML = '<div class="sub">File NAS module is turned off in the Homedroid app.</div>';
  });
}

function goParent() {
  if (!currentPath) return;
  var parts = currentPath.split("/");
  parts.pop();
  loadFiles(parts.join("/"));
}

function uploadSelected(input) {
  var file = input.files && input.files[0];
  if (!file) return;
  fetch("/api/upload?path=" + encodeURIComponent(currentPath) + "&name=" + encodeURIComponent(file.name), {
    method: "POST",
    body: file
  }).then(function(r){
    if (r.ok) { loadFiles(currentPath); }
    input.value = "";
  }).catch(function(){ input.value = ""; });
}

function delFile(rel) {
  if (!confirm("Delete " + rel + "?")) return;
  fetch("/api/files?path=" + encodeURIComponent(rel), { method: "DELETE" })
    .then(function(){ loadFiles(currentPath); });
}

function loadClip() {
  fetch("/api/clipboard").then(function(r){ return r.json(); }).then(function(d){
    document.getElementById("clipBox").value = d.text || "";
  }).catch(function(){});
}

function saveClip() {
  var txt = document.getElementById("clipBox").value;
  fetch("/api/clipboard", { method: "POST", body: txt }).then(function(r){
    var el = document.getElementById("clipStatus");
    el.textContent = r.ok ? "Saved!" : "Disabled";
    setTimeout(function(){ el.textContent = ""; }, 2000);
  });
}

function loadLogs() {
  fetch("/api/logs").then(function(r){ return r.json(); }).then(function(d){
    var html = "";
    (d.logs || []).forEach(function(l){
      html += '<div class="log-line"><span class="tag tag-' + esc(l.level) + '">[' + esc(l.level) + ']</span>'
        + '<span style="color:var(--muted)">' + esc(l.timestamp) + '</span> ' + esc(l.message) + '</div>';
    });
    document.getElementById("logsBox").innerHTML = html || '<div class="sub">No logs yet.</div>';
  }).catch(function(){});
}

loadVitals();
loadModules();
loadFiles("");
loadClip();
loadLogs();
setInterval(loadVitals, 3000);
setInterval(loadLogs, 5000);
</script>
</body>
</html>
    """.trimIndent()
  }

  private fun escapeHtml(input: String): String {
    return input
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
  }
}
