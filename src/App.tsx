const DOWNLOADS = [
  {
    href: "./downloads/OneUI95-Glass-debug.apk",
    label: "Download APK",
    sub: "OneUI95-Glass-debug.apk · debug-signed · built and linted OK",
    primary: true,
  },
  {
    href: "./downloads/OneUI95-Glass-source.zip",
    label: "Download source",
    sub: "android/ project + .github/workflows/build-apk.yml (includes gradle-wrapper.jar)",
  },
];

const CHANGES = [
  {
    title: "Apple navigation is the default",
    text: "A glass home indicator sits at the bottom. Swipe up on it to go home or open the app library, and swipe right from the left edge to go back. The Android buttons are hidden on home. Settings → Navigation & panel switches back to Classic.",
  },
  {
    title: "Samsung quick panel swapped for the glass panel",
    text: "When the Samsung shade is pulled down over the home screen, the launcher closes it and opens the One UI 9.5 glass panel. It can be turned off in Settings → Navigation & panel.",
  },
  {
    title: "Long-press glass menu",
    text: "Long-press any app, on home, dock or drawer, for a frosted glass sheet: Open, Pin to home, Lock app, App info, Uninstall.",
  },
  {
    title: "App lock",
    text: "“Lock app” asks you to create a 4-digit PIN once, using a glass keypad. Locked apps show a padlock badge and ask for the PIN when opened from the launcher. Their notifications are hidden in the panel. Manage it under Privacy & permissions.",
  },
];

const LIMITS = [
  "Android can't switch the system notification shade off for a normal app. The launcher closes it and shows its own panel. This works on Android 10 (Galaxy J8), and newer Android versions may block it.",
  "App lock covers opening apps from this launcher and from its notification panel. It can't stop an app from being opened from Samsung's own launcher, Recents, or the system notification shade. For that you would need an accessibility-service lock.",
  "The PIN is stored only as a salted hash. If you forget it, clear this app's data in Android settings.",
];

export default function App() {
  return (
    <div className="min-h-screen bg-gradient-to-br from-indigo-950 via-slate-900 to-sky-900 px-5 py-12 text-white">
      <div className="mx-auto max-w-2xl space-y-8">
        <header className="space-y-3">
          <span className="inline-block rounded-full border border-white/20 bg-white/10 px-3 py-1 text-xs tracking-wide text-sky-100 backdrop-blur">
            One UI 9.5 Glass · launcher update
          </span>
          <h1 className="text-4xl font-semibold tracking-tight">Apple navigation, glass menus, app lock</h1>
          <p className="text-slate-300">
            Updated native Android launcher. The code is in the source zip and is already compiled into the APK.
          </p>
        </header>

        <section className="space-y-3">
          {DOWNLOADS.map((d) => (
            <a
              key={d.href}
              href={d.href}
              download
              className={`block rounded-3xl border px-5 py-4 backdrop-blur-xl transition active:scale-[0.99] ${
                d.primary
                  ? "border-sky-300/40 bg-sky-400/25 hover:bg-sky-400/35"
                  : "border-white/15 bg-white/10 hover:bg-white/15"
              }`}
            >
              <div className="text-lg font-medium">{d.label}</div>
              <div className="text-sm text-slate-300">{d.sub}</div>
            </a>
          ))}
        </section>

        <section className="space-y-3">
          <h2 className="text-xl font-medium">What changed</h2>
          {CHANGES.map((c) => (
            <div key={c.title} className="rounded-3xl border border-white/15 bg-white/10 p-5 backdrop-blur-xl">
              <h3 className="font-medium">{c.title}</h3>
              <p className="mt-1 text-sm leading-relaxed text-slate-300">{c.text}</p>
            </div>
          ))}
        </section>

        <section className="space-y-3">
          <h2 className="text-xl font-medium">Honest limits</h2>
          <ul className="space-y-2 rounded-3xl border border-white/15 bg-white/5 p-5 text-sm leading-relaxed text-slate-300 backdrop-blur-xl">
            {LIMITS.map((l) => (
              <li key={l}>• {l}</li>
            ))}
          </ul>
        </section>

        <section className="space-y-2 rounded-3xl border border-white/15 bg-white/10 p-5 text-sm text-slate-300 backdrop-blur-xl">
          <h2 className="text-base font-medium text-white">Put it in your repo</h2>
          <p>
            Unzip the source over your repo. It replaces <code className="text-sky-200">android/</code> and{" "}
            <code className="text-sky-200">.github/workflows/build-apk.yml</code>. Then commit and push, including{" "}
            <code className="text-sky-200">android/gradle/wrapper/gradle-wrapper.jar</code>. That file was missing before and
            caused the <em>GradleWrapperMain</em> error.
          </p>
        </section>
      </div>
    </div>
  );
}
