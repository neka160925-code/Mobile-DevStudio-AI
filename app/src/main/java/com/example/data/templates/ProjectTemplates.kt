package com.example.data.templates

import com.example.data.local.ProjectType
import java.text.Normalizer

data class QuickTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: ProjectType,
    val defaultName: String,
    val defaultPackage: String = ""
)

object ProjectTemplates {

    val allTemplates: List<QuickTemplate> = listOf(
        QuickTemplate(
            id = "landing_negocio",
            title = "Landing Page Negocio",
            subtitle = "Hero, servicios, precios y formulario interactivo",
            type = ProjectType.WEB,
            defaultName = "Mi Negocio Pro"
        ),
        QuickTemplate(
            id = "catalogo_whatsapp",
            title = "Catálogo WhatsApp",
            subtitle = "Tienda móvil con carrito y pedido directo a WhatsApp",
            type = ProjectType.WEB,
            defaultName = "Tienda Express WA"
        ),
        QuickTemplate(
            id = "android_compose_room",
            title = "App Android Compose + Room",
            subtitle = "Kotlin + M3 + Room + GitHub Actions build-apk.yml",
            type = ProjectType.ANDROID,
            defaultName = "Notas Compose Room",
            defaultPackage = "com.neka.notasroom"
        )
    )

    fun buildFilesForTemplate(
        templateId: String,
        projectName: String,
        packageName: String = "com.neka.miapp"
    ): List<Pair<String, String>> {
        return when (templateId) {
            "landing_negocio" -> landingBusinessWebFiles(projectName)
            "catalogo_whatsapp" -> whatsappCatalogWebFiles(projectName)
            "android_compose_room" -> androidComposeRoomFiles(projectName, sanitizePackage(packageName))
            "blank_web" -> blankWebFiles(projectName)
            "blank_android" -> androidComposeRoomFiles(projectName, sanitizePackage(packageName))
            else -> landingBusinessWebFiles(projectName)
        }
    }

    fun sanitizePackage(raw: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9.]"), "")
            .split(".")
            .filter { it.isNotBlank() && it.first().isLetter() }
            .joinToString(".")
        return if (cleaned.count { it == '.' } >= 2) cleaned else "com.neka.devapp"
    }

    fun sanitizeRepoName(name: String): String {
        val normalized = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        val slug = normalized.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .replace(Regex("-{2,}"), "-")
            .trim('-')
        return if (slug.isBlank()) "devstudio-project" else slug.take(48).trimEnd('-')
    }

    private fun blankWebFiles(projectName: String): List<Pair<String, String>> = listOf(
        "index.html" to """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$projectName</title>
  <link rel="stylesheet" href="styles.css" />
</head>
<body>
  <main class="hero">
    <span class="badge">Creado con Mobile DevStudio AI</span>
    <h1>$projectName</h1>
    <p>Pídele al Asistente IA que diseñe secciones, animaciones o interactividad para tu sitio.</p>
    <button id="actionBtn" class="btn">Probar interacción</button>
    <p id="status" class="status"></p>
  </main>
  <script src="app.js"></script>
</body>
</html>
        """.trimIndent(),
        "styles.css" to """
:root {
  --bg: #0A0F14;
  --card: #131B24;
  --accent: #00E676;
  --cyan: #00B0FF;
  --text: #ECF3F9;
}
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: system-ui, -apple-system, sans-serif;
  background: radial-gradient(circle at top, #132233, var(--bg) 65%);
  color: var(--text);
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
}
.hero {
  background: var(--card);
  border: 1px solid #233345;
  border-radius: 20px;
  padding: 36px 28px;
  max-width: 520px;
  text-align: center;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.45);
}
.badge {
  display: inline-block;
  padding: 6px 12px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--cyan);
  background: rgba(0, 176, 255, 0.12);
  margin-bottom: 16px;
}
h1 { font-size: 2rem; margin-bottom: 12px; }
p { color: #9BB0C5; line-height: 1.6; margin-bottom: 20px; }
.btn {
  background: var(--accent);
  color: #06130B;
  border: none;
  padding: 12px 24px;
  border-radius: 12px;
  font-weight: 700;
  cursor: pointer;
}
.status { margin-top: 14px; color: var(--accent); font-size: 14px; min-height: 20px; }
        """.trimIndent(),
        "app.js" to """
let clicks = 0;
document.getElementById('actionBtn').addEventListener('click', () => {
  clicks += 1;
  const status = document.getElementById('status');
  status.textContent = `¡Interacción activa! Pulsaciones: ${'$'}{clicks}`;
  console.log('[DevStudio] Botón presionado:', clicks);
});
        """.trimIndent()
    )

    private fun landingBusinessWebFiles(projectName: String): List<Pair<String, String>> = listOf(
        "index.html" to """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$projectName — Soluciones Digitales</title>
  <link rel="stylesheet" href="styles.css" />
</head>
<body>
  <header class="nav">
    <div class="logo">⚡ $projectName</div>
    <a href="#contacto" class="nav-cta">Cotizar</a>
  </header>

  <section class="hero">
    <span class="pill">Impulsa tu marca hoy</span>
    <h1>Lleva tu negocio al siguiente nivel con diseño de alto impacto</h1>
    <p>Estrategia, desarrollo web y automatización pensados para convertir visitantes en clientes reales desde el primer día.</p>
    <div class="hero-actions">
      <a href="#servicios" class="btn-primary">Explorar Servicios</a>
      <a href="#contacto" class="btn-outline">Agendar Llamada</a>
    </div>
    <div class="metrics">
      <div class="metric"><strong>+140</strong><span>Proyectos activos</span></div>
      <div class="metric"><strong>99.4%</strong><span>Satisfacción</span></div>
      <div class="metric"><strong>24h</strong><span>Soporte directo</span></div>
    </div>
  </section>

  <section id="servicios" class="section">
    <h2>Nuestros Servicios</h2>
    <div class="grid">
      <article class="card">
        <div class="icon">🚀</div>
        <h3>Sitios Ultra Rápidos</h3>
        <p>Páginas responsivas optimizadas para móvil y posicionamiento orgánico.</p>
      </article>
      <article class="card">
        <div class="icon">🤖</div>
        <h3>Automatización con IA</h3>
        <p>Flujos inteligentes de atención, cotizaciones y captación de prospectos.</p>
      </article>
      <article class="card">
        <div class="icon">📈</div>
        <h3>Analítica Clara</h3>
        <p>Paneles con métricas clave para medir cada peso invertido.</p>
      </article>
    </div>
  </section>

  <section id="contacto" class="section contact-box">
    <h2>Solicita tu propuesta</h2>
    <p>Déjanos tus datos y te respondemos hoy mismo.</p>
    <form id="leadForm" class="form">
      <input type="text" id="clientName" placeholder="Tu nombre" required />
      <input type="email" id="clientEmail" placeholder="tu@correo.com" required />
      <textarea id="clientMsg" rows="3" placeholder="Cuéntanos sobre tu proyecto..." required></textarea>
      <button type="submit" class="btn-primary full">Enviar Solicitud</button>
    </form>
    <p id="formFeedback" class="feedback"></p>
  </section>

  <footer>© 2026 $projectName · Creado con Mobile DevStudio AI</footer>
  <script src="app.js"></script>
</body>
</html>
        """.trimIndent(),
        "styles.css" to """
:root {
  --bg: #0A0F14;
  --surface: #131B24;
  --border: #233244;
  --green: #00E676;
  --cyan: #00B0FF;
  --text: #ECF3F9;
  --muted: #93A8BE;
}
* { box-sizing: border-box; margin: 0; padding: 0; }
html { scroll-behavior: smooth; }
body {
  font-family: system-ui, -apple-system, sans-serif;
  background: var(--bg);
  color: var(--text);
  line-height: 1.6;
}
.nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  background: rgba(10, 15, 20, 0.92);
  backdrop-filter: blur(10px);
  z-index: 20;
}
.logo { font-weight: 800; font-size: 1.05rem; letter-spacing: -0.3px; }
.nav-cta {
  background: rgba(0, 230, 118, 0.14);
  color: var(--green);
  text-decoration: none;
  padding: 8px 16px;
  border-radius: 10px;
  font-weight: 700;
  font-size: 0.9rem;
}
.hero {
  max-width: 920px;
  margin: 0 auto;
  padding: 56px 20px 40px;
  text-align: center;
}
.pill {
  display: inline-block;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(0, 176, 255, 0.14);
  color: var(--cyan);
  font-size: 0.82rem;
  font-weight: 700;
  margin-bottom: 18px;
}
.hero h1 {
  font-size: clamp(1.85rem, 5vw, 3.1rem);
  line-height: 1.15;
  margin-bottom: 16px;
}
.hero p { color: var(--muted); max-width: 600px; margin: 0 auto 28px; }
.hero-actions { display: flex; gap: 12px; justify-content: center; flex-wrap: wrap; }
.btn-primary {
  background: var(--green);
  color: #06130B;
  text-decoration: none;
  border: none;
  padding: 13px 22px;
  border-radius: 12px;
  font-weight: 800;
  cursor: pointer;
}
.btn-outline {
  border: 1px solid var(--border);
  color: var(--text);
  text-decoration: none;
  padding: 13px 22px;
  border-radius: 12px;
  font-weight: 600;
}
.metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 38px;
}
.metric {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 14px;
  padding: 16px 10px;
}
.metric strong { display: block; font-size: 1.35rem; color: var(--green); }
.metric span { font-size: 0.78rem; color: var(--muted); }
.section { max-width: 920px; margin: 0 auto; padding: 40px 20px; }
.section h2 { font-size: 1.55rem; margin-bottom: 20px; text-align: center; }
.grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 16px; }
.card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
  padding: 22px;
}
.icon { font-size: 1.7rem; margin-bottom: 10px; }
.card h3 { margin-bottom: 8px; font-size: 1.08rem; }
.card p { color: var(--muted); font-size: 0.92rem; }
.contact-box {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 20px;
  margin: 20px auto 40px;
  max-width: 640px;
}
.contact-box > p { text-align: center; color: var(--muted); margin-bottom: 20px; }
.form { display: flex; flex-direction: column; gap: 12px; }
.form input, .form textarea {
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 13px 14px;
  color: var(--text);
  font: inherit;
}
.full { width: 100%; }
.feedback { text-align: center; color: var(--green); margin-top: 12px; font-weight: 600; min-height: 22px; }
footer { text-align: center; color: var(--muted); font-size: 0.8rem; padding: 24px; border-top: 1px solid var(--border); }
        """.trimIndent(),
        "app.js" to """
document.getElementById('leadForm').addEventListener('submit', function(e) {
  e.preventDefault();
  const name = document.getElementById('clientName').value.trim();
  const feedback = document.getElementById('formFeedback');
  feedback.textContent = `¡Gracias ${'$'}{name}! Recibimos tu solicitud y te contactaremos muy pronto.`;
  console.log('[Landing] Nuevo prospecto registrado:', name);
  this.reset();
});
        """.trimIndent()
    )

    private fun whatsappCatalogWebFiles(projectName: String): List<Pair<String, String>> = listOf(
        "index.html" to """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$projectName — Catálogo WhatsApp</title>
  <link rel="stylesheet" href="styles.css" />
</head>
<body>
  <header class="topbar">
    <div>
      <h1>$projectName</h1>
      <span class="subtitle">Pedido rápido directo por WhatsApp</span>
    </div>
    <button id="cartToggle" class="cart-pill">🛒 <span id="cartCount">0</span></button>
  </header>

  <nav class="chips" id="categoryChips">
    <button class="chip active" data-cat="todos">Todos</button>
    <button class="chip" data-cat="destacados">Destacados</button>
    <button class="chip" data-cat="ofertas">Ofertas</button>
  </nav>

  <main id="productGrid" class="grid"></main>

  <aside id="cartDrawer" class="drawer hidden">
    <div class="drawer-header">
      <h2>Tu Pedido</h2>
      <button id="closeCart" class="close-btn">✕</button>
    </div>
    <div id="cartItems" class="cart-items"></div>
    <div class="drawer-footer">
      <div class="total-row">
        <span>Total estimado</span>
        <strong id="cartTotal">$0.00</strong>
      </div>
      <button id="sendWhatsapp" class="wa-btn">📲 Enviar pedido por WhatsApp</button>
    </div>
  </aside>

  <script src="app.js"></script>
</body>
</html>
        """.trimIndent(),
        "styles.css" to """
:root {
  --bg: #0A0F14;
  --card: #131B24;
  --border: #233344;
  --green: #00E676;
  --cyan: #00B0FF;
  --text: #ECF3F9;
  --muted: #93A8BE;
}
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: system-ui, -apple-system, sans-serif;
  background: var(--bg);
  color: var(--text);
  padding-bottom: 40px;
}
.topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px 16px;
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  background: rgba(10, 15, 20, 0.94);
  z-index: 10;
}
.topbar h1 { font-size: 1.2rem; }
.subtitle { font-size: 0.78rem; color: var(--muted); }
.cart-pill {
  background: var(--green);
  color: #06130B;
  border: none;
  border-radius: 999px;
  padding: 9px 16px;
  font-weight: 800;
  cursor: pointer;
}
.chips {
  display: flex;
  gap: 8px;
  padding: 14px 16px;
  overflow-x: auto;
}
.chip {
  background: var(--card);
  color: var(--muted);
  border: 1px solid var(--border);
  padding: 8px 14px;
  border-radius: 999px;
  cursor: pointer;
  font-weight: 600;
}
.chip.active { background: rgba(0, 176, 255, 0.16); color: var(--cyan); border-color: var(--cyan); }
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(165px, 1fr));
  gap: 14px;
  padding: 6px 16px;
}
.product {
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: 16px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.thumb {
  height: 92px;
  border-radius: 12px;
  background: linear-gradient(135deg, #162636, #0E1823);
  display: grid;
  place-items: center;
  font-size: 2.3rem;
}
.price { color: var(--green); font-weight: 800; font-size: 1.05rem; }
.desc { color: var(--muted); font-size: 0.8rem; flex: 1; }
.add-btn {
  background: rgba(0, 230, 118, 0.14);
  color: var(--green);
  border: 1px solid rgba(0, 230, 118, 0.4);
  border-radius: 10px;
  padding: 9px;
  font-weight: 700;
  cursor: pointer;
}
.drawer {
  position: fixed;
  inset: 0;
  background: rgba(10, 15, 20, 0.96);
  display: flex;
  flex-direction: column;
  padding: 20px;
  z-index: 30;
}
.drawer.hidden { display: none; }
.drawer-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.close-btn { background: var(--card); color: var(--text); border: 1px solid var(--border); border-radius: 10px; width: 38px; height: 38px; cursor: pointer; }
.cart-items { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 10px; }
.cart-row {
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.total-row { display: flex; justify-content: space-between; margin: 16px 0; font-size: 1.1rem; }
.wa-btn {
  width: 100%;
  background: var(--green);
  color: #06130B;
  border: none;
  border-radius: 14px;
  padding: 15px;
  font-weight: 800;
  font-size: 1rem;
  cursor: pointer;
}
        """.trimIndent(),
        "app.js" to """
const WHATSAPP_PHONE = '5215555555555'; // Cambia por tu número con código de país
const PRODUCTS = [
  { id: 1, name: 'Combo Ejecutivo', price: 249, cat: 'destacados', emoji: '🍱', desc: 'Incluye plato fuerte, bebida y postre artesanal.' },
  { id: 2, name: 'Café Cold Brew', price: 75, cat: 'destacados', emoji: '🧊', desc: 'Extracción lenta en frío 18 horas, 350 ml.' },
  { id: 3, name: 'Pack Familiar x4', price: 590, cat: 'ofertas', emoji: '📦', desc: 'Ideal para compartir con 20% de descuento.' },
  { id: 4, name: 'Box Dulce Premium', price: 185, cat: 'ofertas', emoji: '🥐', desc: 'Selección horneada del día con empaque regalo.' }
];

let activeCategory = 'todos';
const cart = new Map();

function renderProducts() {
  const grid = document.getElementById('productGrid');
  const list = activeCategory === 'todos' ? PRODUCTS : PRODUCTS.filter(p => p.cat === activeCategory);
  grid.innerHTML = list.map(p => `
    <article class="product">
      <div class="thumb">${'$'}{p.emoji}</div>
      <h3>${'$'}{p.name}</h3>
      <p class="desc">${'$'}{p.desc}</p>
      <div class="price">$${'$'}{p.price.toFixed(2)}</div>
      <button class="add-btn" onclick="addToCart(${'$'}{p.id})">+ Agregar</button>
    </article>
  `).join('');
}

function addToCart(id) {
  cart.set(id, (cart.get(id) || 0) + 1);
  updateCartUI();
}

function updateCartUI() {
  let count = 0;
  let total = 0;
  const rows = [];
  cart.forEach((qty, id) => {
    const p = PRODUCTS.find(x => x.id === id);
    if (!p) return;
    count += qty;
    total += p.price * qty;
    rows.push(`<div class="cart-row"><span>${'$'}{p.emoji} ${'$'}{p.name} x${'$'}{qty}</span><strong>$${'$'}{(p.price * qty).toFixed(2)}</strong></div>`);
  });
  document.getElementById('cartCount').textContent = count;
  document.getElementById('cartTotal').textContent = `$${'$'}{total.toFixed(2)}`;
  document.getElementById('cartItems').innerHTML = rows.length ? rows.join('') : '<p style="color:#93A8BE">Tu carrito está vacío.</p>';
}

document.querySelectorAll('.chip').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.chip').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    activeCategory = btn.dataset.cat;
    renderProducts();
  });
});

document.getElementById('cartToggle').addEventListener('click', () => {
  document.getElementById('cartDrawer').classList.remove('hidden');
});
document.getElementById('closeCart').addEventListener('click', () => {
  document.getElementById('cartDrawer').classList.add('hidden');
});
document.getElementById('sendWhatsapp').addEventListener('click', () => {
  if (cart.size === 0) return;
  let lines = ['Hola, quiero hacer este pedido:'];
  let total = 0;
  cart.forEach((qty, id) => {
    const p = PRODUCTS.find(x => x.id === id);
    if (!p) return;
    total += p.price * qty;
    lines.push(`• ${'$'}{p.name} x${'$'}{qty} ($${'$'}{(p.price * qty).toFixed(2)})`);
  });
  lines.push(`Total: $${'$'}{total.toFixed(2)}`);
  const url = `https://wa.me/${'$'}{WHATSAPP_PHONE}?text=${'$'}{encodeURIComponent(lines.join('\n'))}`;
  window.open(url, '_blank');
});

renderProducts();
updateCartUI();
        """.trimIndent()
    )

    private fun androidComposeRoomFiles(
        projectName: String,
        packageName: String
    ): List<Pair<String, String>> {
        val packagePath = packageName.replace(".", "/")
        val repoSlug = sanitizeRepoName(projectName)
        return listOf(
            "settings.gradle.kts" to """
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "$projectName"
include(":app")
            """.trimIndent(),
            "gradle.properties" to """
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
            """.trimIndent(),
            "build.gradle.kts" to """
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}
            """.trimIndent(),
            "app/build.gradle.kts" to """
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "$packageName"
    compileSdk = 35

    defaultConfig {
        applicationId = "$packageName"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.01.00"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
}
            """.trimIndent(),
            "app/src/main/AndroidManifest.xml" to """
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@android:style/Theme.Material.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
            """.trimIndent(),
            "app/src/main/res/values/strings.xml" to """
<resources>
    <string name="app_name">$projectName</string>
</resources>
            """.trimIndent(),
            "app/src/main/java/$packagePath/data/NoteDatabase.kt" to """
package $packageName.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [NoteEntity::class], version = 1, exportSchema = false)
abstract class NoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile private var instance: NoteDatabase? = null
        fun get(context: Context): NoteDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                NoteDatabase::class.java,
                "$repoSlug.db"
            ).build().also { instance = it }
        }
    }
}
            """.trimIndent(),
            "app/src/main/java/$packagePath/updater/ReleaseUpdateChecker.kt" to """
package $packageName.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseCheckResult(
    val latestTag: String,
    val releaseUrl: String,
    val hasUpdate: Boolean
)

object ReleaseUpdateChecker {
    suspend fun checkLatestRelease(
        ownerRepo: String,
        currentVersion: String
    ): Result<ReleaseCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://api.github.com/repos/${'$'}ownerRepo/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 8000
                readTimeout = 8000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", currentVersion)
            val htmlUrl = json.optString("html_url", "https://github.com/${'$'}ownerRepo/releases")
            ReleaseCheckResult(
                latestTag = tag,
                releaseUrl = htmlUrl,
                hasUpdate = tag.removePrefix("v") != currentVersion.removePrefix("v")
            )
        }
    }

    fun openReleaseInBrowser(context: Context, releaseUrl: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl))
        context.startActivity(intent)
    }
}
            """.trimIndent(),
            "app/src/main/java/$packagePath/MainActivity.kt" to """
package $packageName

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import $packageName.data.NoteDatabase
import $packageName.data.NoteEntity
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dao = NoteDatabase.get(this).noteDao()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF00E676),
                    secondary = Color(0xFF00B0FF),
                    background = Color(0xFF0A0F14),
                    surface = Color(0xFF131B24)
                )
            ) {
                NotesHomeScreen(dao)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesHomeScreen(dao: $packageName.data.NoteDao) {
    val notes by dao.observeNotes().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("$projectName") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Contenido") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        scope.launch {
                            dao.insert(NoteEntity(title = title.trim(), body = body.trim()))
                            title = ""
                            body = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Guardar en Room")
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(notes, key = { it.id }) { note ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium)
                                if (note.body.isNotBlank()) {
                                    Text(note.body, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { scope.launch { dao.deleteById(note.id) } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }
}
            """.trimIndent(),
            ".github/workflows/build-apk.yml" to """
name: Compilar APK Android

on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout del repositorio
        uses: actions/checkout@v4

      - name: Configurar JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Configurar Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.11.1'

      - name: Decodificar Keystore (si existe KEYSTORE_BASE64)
        if: ${'$'}{{ secrets.KEYSTORE_BASE64 != '' }}
        run: |
          mkdir -p ~/.android
          echo "${'$'}{{ secrets.KEYSTORE_BASE64 }}" | base64 --decode > ~/.android/debug.keystore

      - name: Compilar APK Debug
        run: gradle assembleDebug

      - name: Subir Artefacto APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug-apk
          path: app/build/outputs/apk/debug/*.apk

      - name: Publicar en GitHub Releases
        uses: softprops/action-gh-release@v2
        with:
          tag_name: v1.0.${'$'}{{ github.run_number }}
          name: Build #${'$'}{{ github.run_number }}
          body: "APK compilado automáticamente desde Mobile DevStudio AI."
          files: app/build/outputs/apk/debug/*.apk
            """.trimIndent(),
            "preview/mockup.html" to """
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$projectName — Simulador Android</title>
  <script src="https://cdn.tailwindcss.com"></script>
  <style>
    :root {
      --bg: #0A0F14;
      --surface: #131B24;
      --surface-hi: #1A2532;
      --border: #243447;
      --primary: #00E676;
      --secondary: #00B0FF;
      --text: #ECF3F9;
      --muted: #93A8BE;
    }
    * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
    body {
      margin: 0;
      background: var(--bg);
      color: var(--text);
      font-family: system-ui, -apple-system, Roboto, sans-serif;
      min-height: 100vh;
      display: flex;
      flex-direction: column;
    }
    .appbar {
      padding: 14px 16px;
      background: var(--surface);
      border-bottom: 1px solid var(--border);
      display: flex;
      align-items: center;
      justify-content: space-between;
      position: sticky;
      top: 0;
      z-index: 10;
    }
    .badge {
      font-size: 11px;
      padding: 3px 8px;
      border-radius: 999px;
      background: rgba(0, 230, 118, 0.14);
      color: var(--primary);
      border: 1px solid rgba(0, 230, 118, 0.35);
      font-weight: 700;
    }
    .content { flex: 1; padding: 14px; display: flex; flex-direction: column; gap: 12px; padding-bottom: 84px; }
    .card {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 16px;
      padding: 14px;
    }
    .input {
      width: 100%;
      background: var(--bg);
      border: 1px solid var(--border);
      color: var(--text);
      border-radius: 12px;
      padding: 11px 12px;
      font-size: 14px;
      margin-bottom: 8px;
      outline: none;
    }
    .input:focus { border-color: var(--primary); }
    .btn-primary {
      width: 100%;
      background: var(--primary);
      color: #07130B;
      border: none;
      border-radius: 12px;
      padding: 12px;
      font-weight: 800;
      font-size: 14px;
      cursor: pointer;
    }
    .btn-primary:active { transform: scale(0.98); }
    .note-row {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 10px;
    }
    .del-btn {
      background: rgba(255, 82, 82, 0.14);
      color: #FF5252;
      border: 1px solid rgba(255, 82, 82, 0.35);
      border-radius: 10px;
      padding: 6px 10px;
      font-size: 12px;
      cursor: pointer;
    }
    .bottom-nav {
      position: fixed;
      bottom: 0;
      left: 0;
      right: 0;
      background: var(--surface);
      border-top: 1px solid var(--border);
      display: grid;
      grid-template-columns: 1fr 1fr;
      padding: 8px 12px;
      gap: 8px;
    }
    .nav-btn {
      background: transparent;
      border: none;
      color: var(--muted);
      padding: 8px;
      border-radius: 12px;
      font-weight: 700;
      font-size: 12px;
      cursor: pointer;
    }
    .nav-btn.active {
      background: rgba(0, 230, 118, 0.16);
      color: var(--primary);
    }
    .hidden { display: none; }
  </style>
</head>
<body>
  <header class="appbar">
    <div>
      <div style="font-weight:800;font-size:16px;">$projectName</div>
      <div style="font-size:11px;color:var(--secondary);">$packageName</div>
    </div>
    <span class="badge" id="roomCount">Room: 2</span>
  </header>

  <main id="tabNotes" class="content">
    <section class="card">
      <div style="font-weight:700;font-size:13px;margin-bottom:8px;color:var(--secondary);">Nueva nota (Compose + Room)</div>
      <input id="noteTitle" class="input" placeholder="Título de la nota" />
      <input id="noteBody" class="input" placeholder="Contenido o detalles…" />
      <button id="saveBtn" class="btn-primary">+ Guardar en Room</button>
    </section>
    <div id="notesList" style="display:flex;flex-direction:column;gap:10px;"></div>
  </main>

  <main id="tabInfo" class="content hidden">
    <section class="card">
      <div style="font-weight:800;font-size:15px;margin-bottom:6px;">Simulador Compose Interactivo</div>
      <p style="font-size:13px;color:var(--muted);line-height:1.5;margin:0 0 12px;">
        Esta vista simula en tiempo real tu app Android <strong>$projectName</strong> (Material 3 + Room). Pídele cambios al Asistente IA y se actualizarán tanto el código Kotlin como este simulador.
      </p>
      <div style="font-size:12px;color:var(--primary);">✓ Paquete: $packageName</div>
      <div style="font-size:12px;color:var(--secondary);margin-top:4px;">✓ Listo para compilar APK en GitHub Actions</div>
    </section>
  </main>

  <nav class="bottom-nav">
    <button class="nav-btn active" id="navNotes">📝 Notas</button>
    <button class="nav-btn" id="navInfo">⚙️ Info App</button>
  </nav>

  <script>
    const notes = [
      { id: 1, title: 'Arquitectura Compose + Room', body: 'Base de datos reactiva lista para compilar con JDK 17.' },
      { id: 2, title: 'Iterar con Gemini', body: 'Pide nuevas pantallas o colores en la pestaña Asistente IA.' }
    ];
    let nextId = 3;

    function render() {
      document.getElementById('roomCount').textContent = 'Room: ' + notes.length;
      const list = document.getElementById('notesList');
      if (!notes.length) {
        list.innerHTML = '<div class="card" style="text-align:center;color:var(--muted);font-size:13px;">No hay notas guardadas todavía.</div>';
        return;
      }
      list.innerHTML = notes.map(n => `
        <article class="card note-row">
          <div>
            <div style="font-weight:700;font-size:14px;">${'$'}{n.title}</div>
            <div style="font-size:12px;color:var(--muted);margin-top:4px;">${'$'}{n.body}</div>
          </div>
          <button class="del-btn" onclick="deleteNote(${'$'}{n.id})">Eliminar</button>
        </article>
      `).join('');
    }

    function deleteNote(id) {
      const idx = notes.findIndex(n => n.id === id);
      if (idx !== -1) {
        notes.splice(idx, 1);
        console.log('[Simulador Android] Nota eliminada:', id);
        render();
      }
    }

    document.getElementById('saveBtn').addEventListener('click', () => {
      const titleEl = document.getElementById('noteTitle');
      const bodyEl = document.getElementById('noteBody');
      const title = titleEl.value.trim();
      if (!title) return;
      notes.unshift({ id: nextId++, title, body: bodyEl.value.trim() || 'Sin descripción' });
      titleEl.value = '';
      bodyEl.value = '';
      console.log('[Simulador Android] Nota guardada en Room:', title);
      render();
    });

    document.getElementById('navNotes').addEventListener('click', () => {
      document.getElementById('tabNotes').classList.remove('hidden');
      document.getElementById('tabInfo').classList.add('hidden');
      document.getElementById('navNotes').classList.add('active');
      document.getElementById('navInfo').classList.remove('active');
    });

    document.getElementById('navInfo').addEventListener('click', () => {
      document.getElementById('tabInfo').classList.remove('hidden');
      document.getElementById('tabNotes').classList.add('hidden');
      document.getElementById('navInfo').classList.add('active');
      document.getElementById('navNotes').classList.remove('active');
    });

    render();
  </script>
</body>
</html>
            """.trimIndent()
        )
    }
}
