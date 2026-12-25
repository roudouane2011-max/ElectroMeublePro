/* LibrairiePro - Shared layout (sidebar + topbar) */

const NAV_ITEMS = [
  { href: "/dashboard.html",  label: "لوحة التحكم", icon: "🏠" },
  { href: "/products.html",   label: "المنتجات والمشتريات", icon: "📚" },
  { href: "/pos.html",        label: "البيع (POS)",  icon: "🛒" },
  { href: "/sales.html",      label: "سجل المبيعات", icon: "🧾" },
  { href: "/purchases.html",  label: "المشتريات",    icon: "📥" },
  { href: "/returns.html",    label: "المرتجعات",    icon: "↩️" },
  { href: "/inventory.html",  label: "المخزون",      icon: "📦" },
  { href: "/customers.html",  label: "العملاء",      icon: "👥" },
  { href: "/suppliers.html",  label: "الموردون",     icon: "🚚" },
  { href: "/cash.html",       label: "الصندوق والخزينة", icon: "💰" },
  { href: "/expenses.html",   label: "المصروفات",    icon: "💸" },
  { href: "/accounting.html", label: "المحاسبة العامة", icon: "🏛️", adminOnly: true },
  { href: "/commercial-registers.html", label: "السجلات التجارية", icon: "🏢", adminOnly: true },
  { href: "/reports.html",    label: "التقارير",     icon: "📊" },
  { href: "/zakat.html",      label: "الزكاة",        icon: "🕌" },
  { href: "/audit.html",      label: "سجل النشاط",   icon: "📋", adminOnly: true },
  { href: "/settings.html",   label: "الإعدادات",    icon: "⚙️" }
];

/** Uniform accessor: API uses pageHref, NAV_ITEMS use href */
function itemHref(it) {
  return it.href || it.pageHref || "";
}

function renderLayout(pageTitle) {
  const current = window.location.pathname;
  const user = Auth.getUser();
  if (user && user.mustChangePassword) {
    window.location.href = "/login.html";
    return;
  }
  const userRoles = (user && user.roles) || [];
  const isAdmin = userRoles.includes("ROLE_ADMIN");

  const preserved = [];
  Array.from(document.body.children).forEach(function(el) {
    if (el.tagName !== "SCRIPT") {
      preserved.push(el);
      el.remove();
    }
  });

  const visibleItems = NAV_ITEMS.filter(function(item) {
    return !item.adminOnly || isAdmin;
  });

  const navHtml = visibleItems.map(function(item) {
    const href = itemHref(item);
    const active = current === href ? " active" : "";
    return '<a class="nav-item' + active + '" href="' + href + '">' +
             '<span style="display:inline-block;width:22px;">' + item.icon + '</span>' +
             item.label +
           '</a>';
  }).join("");

  const userName = user ? (user.fullName || user.username) : "";

  const sidebarFooter =
    '<div class="sidebar-footer">' +
      '<div style="font-weight:700; color:#e2e8f0; margin-bottom:4px;">EL GOLEA DEV</div>' +
      '<div>00213542562194</div>' +
      '<div>المنيعة، الجزائر</div>' +
    '</div>';

  const html =
    '<aside class="sidebar">' +
      '<div style="display:flex; align-items:center; gap:10px; margin-bottom:16px; padding:0 6px;">' +
        '<img src="/favicon.png" alt="Logo" style="width:34px; height:34px; border-radius:8px; box-shadow:0 0 10px rgba(0,212,255,0.35); flex-shrink:0;">' +
        '<h2 style="margin:0; font-size:20px; font-weight:800; background:linear-gradient(135deg, #00d4ff, #7b61ff); -webkit-background-clip:text; -webkit-text-fill-color:transparent; letter-spacing:0.5px;">LibrairiePro</h2>' +
      '</div>' +
      '<nav id="mainNav">' + navHtml + '</nav>' +
      sidebarFooter +
    '</aside>' +
    '<main class="main">' +
      '<div class="topbar">' +
        '<div><strong>' + pageTitle + '</strong></div>' +
        '<div style="display:flex; align-items:center; gap:12px;">' +
          '<span id="registerBadge" style="display:none; font-size:12px; padding:4px 10px; border-radius:12px; background:#eff6ff; color:#1d4ed8; font-weight:700; cursor:pointer;" title="السجل التجاري النشط - انقر للتبديل">🏢 ...</span>' +
          '<span id="licenseBadge" style="font-size:12px; padding:4px 10px; border-radius:12px; background:#e2e8f0; color:#475569;">...</span>' +
          '<a href="/profile.html" class="text-muted" style="font-size:13px; text-decoration:none;">' +
            'مرحبًا، <strong>' + userName + '</strong>' +
          '</a>' +
          '<button class="btn btn-outline" id="logoutBtn">خروج</button>' +
        '</div>' +
      '</div>' +
      '<div class="content" id="pageContent"></div>' +
    '</main>';

  document.body.innerHTML = '<div class="layout">' + html + '</div>';

  preserved.forEach(function(el) { document.body.appendChild(el); });

  const btn = document.getElementById("logoutBtn");
  if (btn) {
    btn.addEventListener("click", function() { Auth.logout(); });
  }

  updateNavFromServer(current, isAdmin);
  loadActiveRegisterBadge();
  loadLicenseBadge();
  checkLicenseBlock();
}

async function updateNavFromServer(current, isAdmin) {
  try {
    const items = await Api.get("/api/menu/my");
    if (!Array.isArray(items) || !items.length) return;

    // ACCESS GUARD — defensive version
    const defaultPage = NAV_ITEMS.find(function(it) { return itemHref(it) === current; });

    // Skip guard if page not in NAV_ITEMS (login, activation, etc.)
    if (defaultPage) {
      // Admin can always access admin-only pages
      const isAdminPage = defaultPage.adminOnly && isAdmin;

      // Find current page in user's menu
      const inMenu = items.find(function(it) { return itemHref(it) === current; });

      // Block only if: page is hidden in menu AND not admin-only-with-admin
      if (!isAdminPage && inMenu && inMenu.visible === false) {
        showAccessDenied();
        return;
      }
    }

    const visible = items.filter(function(it) {
      if (it.visible === false) return false;
      return !it.adminOnly || isAdmin;
    });

    const navHtml = visible.map(function(item) {
      const href = itemHref(item);
      if (!href) return "";
      const active = current === href ? " active" : "";
      return '<a class="nav-item' + active + '" href="' + href + '">' +
               '<span style="display:inline-block;width:22px;">' + (item.icon || "") + '</span>' +
               (item.label || "") +
             '</a>';
    }).join("");

    const nav = document.getElementById("mainNav");
    if (nav) nav.innerHTML = navHtml;
  } catch (e) { /* ignore */ }
}

function showAccessDenied() {
  document.body.innerHTML =
    '<div style="display:flex;align-items:center;justify-content:center;min-height:100vh;background:#f8fafc;font-family:Tajawal,Segoe UI,sans-serif;padding:24px;direction:rtl;">' +
      '<div style="background:white;border-radius:16px;padding:48px;max-width:480px;text-align:center;box-shadow:0 10px 30px rgba(0,0,0,0.1);">' +
        '<div style="font-size:64px;margin-bottom:16px;">🚫</div>' +
        '<h2 style="color:#991b1b;margin-bottom:12px;">الوصول مرفوض</h2>' +
        '<p style="color:#64748b;line-height:1.7;margin-bottom:24px;">ليس لديك صلاحية الوصول إلى هذه الصفحة. تواصل مع المدير إذا كنت تعتقد أن هذا خطأ.</p>' +
        '<a href="/dashboard.html" class="btn btn-primary" style="padding:12px 32px;text-decoration:none;display:inline-block;">العودة للرئيسية</a>' +
      '</div>' +
    '</div>';
}

async function loadLicenseBadge() {
  const badge = document.getElementById("licenseBadge");
  if (!badge) return;
  try {
    const s = await Api.get("/api/license/status");
    if (!s) { badge.textContent = "—"; return; }

    let text, bg, color;
    if (s.remoteDisabled) {
      text = "معطّل"; bg = "#fee2e2"; color = "#991b1b";
    } else if (s.expired) {
      text = "منتهي"; bg = "#fee2e2"; color = "#991b1b";
    } else if (s.effectivePlan === "PRO") {
      text = "PRO"; bg = "#d1fae5"; color = "#065f46";
    } else if (s.effectivePlan === "TRIAL") {
      text = "تجريبي"; bg = "#fef3c7"; color = "#92400e";
    } else {
      text = "محدود"; bg = "#e2e8f0"; color = "#475569";
    }
    badge.textContent = text;
    badge.style.background = bg;
    badge.style.color = color;
    badge.style.cursor = "pointer";
    badge.title = "حالة الترخيص: " + text;
    badge.addEventListener("click", function() {
      window.location.href = "/settings.html";
    });
  } catch (e) {
    badge.textContent = "—";
  }
}

async function checkLicenseBlock() {
  try {
    const s = await Api.get("/api/license/status");
    if (!s || !s.remoteDisabled) return;
    if (document.getElementById("licenseBlockModal")) return;

    const modal = document.createElement("div");
    modal.id = "licenseBlockModal";
    modal.style.cssText = "position: fixed; inset: 0; background: rgba(15,23,42,0.95); z-index: 99999; display: flex; align-items: center; justify-content: center; padding: 24px; font-family: inherit;";
    modal.innerHTML =
      '<div style="background: white; border-radius: 16px; padding: 40px; max-width: 520px; width: 100%; text-align: center; box-shadow: 0 25px 50px rgba(0,0,0,0.5);">' +
        '<div style="font-size: 64px; margin-bottom: 20px;">⛔</div>' +
        '<h2 style="color: #991b1b; margin-bottom: 12px; font-size: 24px;">تم تعطيل الترخيص</h2>' +
        '<p style="color: #64748b; margin-bottom: 24px; line-height: 1.7;">' +
          (s.disableReason || "تواصل مع الدعم الفني: 00213542562194") +
        '</p>' +
        '<button class="btn btn-outline" onclick="Auth.logout()" style="padding: 12px 32px; font-size: 16px;">تسجيل الخروج</button>' +
      '</div>';
    document.body.appendChild(modal);
  } catch (e) { /* ignore */ }
}

async function loadActiveRegisterBadge() {
  const badge = document.getElementById("registerBadge");
  if (!badge) return;
  try {
    let regName = localStorage.getItem("librairiepro_active_register_name");
    let regId = localStorage.getItem("librairiepro_active_register_id");

    if (!regName || !regId) {
      const activeReg = await Api.get("/api/commercial-registers/active");
      if (activeReg && activeReg.tradeName) {
        regName = activeReg.tradeName;
        regId = activeReg.id;
        localStorage.setItem("librairiepro_active_register_id", regId);
        localStorage.setItem("librairiepro_active_register_name", regName);
      }
    }

    if (regName) {
      badge.textContent = "🏢 " + regName;
      badge.style.display = "inline-block";
      badge.onclick = function() {
        window.location.href = "/commercial-registers.html";
      };
    }
  } catch (e) {
    // ignore
  }
}

