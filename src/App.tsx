import { Bell, Download, GitBranch, Home, LayoutGrid, Lock, Settings, SlidersHorizontal, Smartphone } from "lucide-react";

const DOWNLOADS = [
  { href: "./downloads/OneUI95-Glass-debug.apk", label: "Download APK", sub: "OneUI95-Glass-debug.apk · 85 KB · debug-signed", primary: true },
  { href: "./downloads/OneUI95-Glass-source.zip", label: "Source (android/ + workflow)", sub: "Gradle project, Java 21 build" },
  { href: "./downloads/native-launcher.patch", label: "Git patch for your repo", sub: "git am native-launcher.patch" },
];

const FEATURES = [
  { icon: LayoutGrid, title: "Real app drawer", text: "PackageManager scan: real names, real icons, exact launch components. Search, categories, favourites, recents. Broken apps are reported, never faked." },
  { icon: Home, title: "Selectable HOME app", text: "MAIN + HOME + DEFAULT intent filter, singleTask. Android 10 RoleManager request with a fallback to the Home-app settings screen." },
  { icon: Bell, title: "Working notification panel", text: "NotificationListenerService shows, opens, swipe-dismisses and clears notifications — once you grant Notification access." },
  { icon: SlidersHorizontal, title: "Quick Panel", text: "Real: Bluetooth, flashlight, volume, brightness*, auto-rotate*. Wi-Fi, mobile data, airplane open the official screen — no fake toggles." },
  { icon: Settings, title: "One UI-style Settings", text: "Connections, display, wallpaper & themes, sound, notifications, battery (live), apps, privacy, about phone." },
  { icon: Lock, title: "Samsung security untouched", text: "No device-admin, accessibility, root or hidden APIs. The secure lock screen and emergency calling are never touched." },
];

const STEPS = [
  "Get OneUI95-Glass-debug.apk onto the phone (download here, or from the GitHub Actions artifact / Release).",
  "Open it and allow “Install unknown apps” for your browser or file manager if Android asks.",
  "Open One UI 9.5 Glass and walk through setup — every permission is optional and skippable.",
  "Press Home → choose One UI 9.5 Glass → Always. (Or Settings → Apps → ⋮ → Default apps → Home screen.)",
  "To switch back: the same screen → One UI Home.",
];

const LIMITS = [
  "Samsung's notification shade cannot be blocked or disabled by any normal app on Android 10. The launcher has its own panel (swipe down on home); the optional “Hide status bar” setting makes the system shade harder to trigger by accident.",
  "Android 10 does not let apps switch Wi-Fi, mobile data or airplane mode — those tiles open the system screen.",
  "Brightness and auto-rotate need “Modify system settings”, which only you can grant.",
  "No system screenshot tile: Android offers no permission-free API for it (it would need MediaProjection or an accessibility service).",
  "Real background blur of the wallpaper isn't available to apps on Android 10, so “glass” is translucent gradients with highlight edges.",
  "The lock screen stays Samsung's. It can't be replaced or restyled without abusing admin/accessibility APIs, which this project refuses to do.",
  "Debug-signed build for personal use. Built and linted successfully, but not yet run on a physical J8 — please report anything odd.",
];

function Glass({ className = "", children }: { className?: string; children: React.ReactNode }) {
  return (
    <div className={`rounded-3xl border border-white/20 bg-white/10 shadow-[0_8px_40px_rgba(0,0,0,0.25)] backdrop-blur-2xl ${className}`}>
      {children}
    </div>
  );
}

export default function App() {
  return (
    <div className="min-h-screen bg-[#0b1020] bg-[radial-gradient(ellipse_at_top_left,#1d4ed8_0%,transparent_55%),radial-gradient(ellipse_at_bottom_right,#0ea5e9_0%,transparent_50%)] text-white">
      <div className="mx-auto max-w-5xl px-5 py-10 sm:py-16">
        <header className="mb-10 text-center">
          <div className="mx-auto mb-5 flex h-16 w-16 items-center justify-center rounded-[22px] bg-[#0A84FF] shadow-lg shadow-blue-500/40">
            <Smartphone className="h-8 w-8" />
          </div>
          <h1 className="text-4xl font-light tracking-tight sm:text-5xl">One UI 9.5 <span className="font-semibold">Glass</span></h1>
          <p className="mx-auto mt-4 max-w-2xl text-base text-white/75 sm:text-lg">
            A native Android HOME launcher for the Samsung Galaxy J8 (Android 10). Pure Java — no WebView, no website pretending to be a phone.
          </p>
        </header>

        <div className="grid gap-3 sm:grid-cols-3">
          {DOWNLOADS.map((d) => (
            <a
              key={d.href}
              href={d.href}
              download
              className={`group rounded-3xl border p-5 transition hover:-translate-y-0.5 ${
                d.primary ? "border-white/30 bg-[#0A84FF] shadow-lg shadow-blue-500/30" : "border-white/20 bg-white/10 backdrop-blur-2xl"
              }`}
            >
              <Download className="mb-3 h-5 w-5" />
              <div className="font-semibold">{d.label}</div>
              <div className="mt-1 text-xs text-white/70">{d.sub}</div>
            </a>
          ))}
        </div>

        <Glass className="mt-6 p-5 text-sm text-white/80">
          <div className="mb-2 flex items-center gap-2 font-semibold text-white"><GitBranch className="h-4 w-4" /> Build status</div>
          <ul className="space-y-1">
            <li>✓ <code>./gradlew assembleDebug</code> — BUILD SUCCESSFUL (JDK 21, Gradle 8.5, AGP 8.3.2, compileSdk 34)</li>
            <li>✓ <code>./gradlew lintDebug</code> — 0 errors</li>
            <li>✓ Built again from a fresh clone of the committed tree · APK signature verified (v2)</li>
            <li>✓ Manifest checked: MAIN/HOME/DEFAULT filter, minSdk 26, targetSdk 29, only normal/special-access permissions</li>
            <li>• GitHub Actions workflow included: uploads the APK artifact on every push, attaches it to a Release on <code>v*</code> tags</li>
          </ul>
        </Glass>

        <h2 className="mb-4 mt-12 text-2xl font-semibold">What's inside</h2>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {FEATURES.map(({ icon: Icon, title, text }) => (
            <Glass key={title} className="p-5">
              <Icon className="mb-3 h-6 w-6 text-sky-300" />
              <div className="font-semibold">{title}</div>
              <p className="mt-1 text-sm leading-relaxed text-white/70">{text}</p>
            </Glass>
          ))}
        </div>
        <p className="mt-2 text-xs text-white/50">* needs you to allow “Modify system settings”.</p>

        <div className="mt-12 grid gap-6 lg:grid-cols-2">
          <div>
            <h2 className="mb-4 text-2xl font-semibold">Install on the J8</h2>
            <Glass className="p-5">
              <ol className="space-y-3 text-sm text-white/80">
                {STEPS.map((s, i) => (
                  <li key={i} className="flex gap-3">
                    <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#0A84FF] text-xs font-semibold">{i + 1}</span>
                    <span>{s}</span>
                  </li>
                ))}
              </ol>
            </Glass>
            <h3 className="mb-2 mt-6 font-semibold">Put it on your GitHub repo</h3>
            <Glass className="p-5 text-sm text-white/80">
              <pre className="overflow-x-auto whitespace-pre-wrap text-xs text-sky-200">{`git clone https://github.com/raghav4069/samsung-one-ui-9.5
cd samsung-one-ui-9.5
git am /path/to/native-launcher.patch
git push origin HEAD:main
# → Actions builds the APK artifact
git tag v2.0 && git push origin v2.0
# → APK is attached to a GitHub Release`}</pre>
            </Glass>
          </div>

          <div>
            <h2 className="mb-4 text-2xl font-semibold">Known Android limitations</h2>
            <Glass className="p-5">
              <ul className="space-y-3 text-sm text-white/75">
                {LIMITS.map((l, i) => (
                  <li key={i} className="flex gap-3"><span className="text-sky-300">•</span><span>{l}</span></li>
                ))}
              </ul>
            </Glass>
          </div>
        </div>

        <footer className="mt-12 text-center text-xs text-white/40">
          Gestures on the phone: swipe up = app drawer · swipe down = Quick Panel + notifications · long-press an app = pin / info / uninstall
        </footer>
      </div>
    </div>
  );
}
