import Combine
import SwiftUI

@main
struct ChristmasPlusApp: App {
    @StateObject private var store = CatalogStore()
    @StateObject private var prefs = Prefs()

    var body: some Scene {
        WindowGroup {
            RootView(store: store, prefs: prefs)
                .task { await store.load() }
                .preferredColorScheme(.dark)
        }
    }
}

/// State shared by every screen: the catalog, navigation and launch messages.
@MainActor
final class AppModel: ObservableObject {
    let store: CatalogStore
    let prefs: Prefs

    enum Tab: String, Hashable { case search, home, movies, shows, hallmark, free, myList, settings }

    @Published var tab: Tab = .home
    @Published var paths: [Tab: [Title]] = [:]
    @Published private var notices: [String: String] = [:]

    private var forwarding: [AnyCancellable] = []

    init(store: CatalogStore, prefs: Prefs) {
        self.store = store
        self.prefs = prefs
        // Screens that read visibleTitles update when the catalog or settings change.
        forwarding = [
            store.objectWillChange.sink { [weak self] _ in self?.objectWillChange.send() },
            prefs.objectWillChange.sink { [weak self] _ in self?.objectWillChange.send() },
        ]
    }

    var visibleTitles: [Title] { (store.catalog?.titles ?? []).filter(prefs.isVisible) }

    func path(_ tab: Tab) -> Binding<[Title]> {
        Binding(get: { self.paths[tab] ?? [] }, set: { self.paths[tab] = $0 })
    }

    func open(_ title: Title) {
        notices[title.id] = nil
        paths[tab, default: []].append(title)
    }

    func notice(for title: Title) -> String? { notices[title.id] }

    func bestSource(_ title: Title) -> Source? {
        title.sources.min { Services.order($0.service, mine: prefs.myServices) < Services.order($1.service, mine: prefs.myServices) }
    }

    /// Opens the title in its service. If we could only open the app (or not even that),
    /// show the title page with a note explaining what to do.
    func play(_ title: Title, _ source: Source) {
        Task {
            let result = await Launcher.launch(source)
            let message: String?
            switch result {
            case .deepLinked:
                message = nil
            case .openedApp(let s):
                message = "Opened \(s.name). If “\(title.title)” isn't showing, search for it there."
            case .notInstalled(let s):
                message = "Couldn't open \(s.name). Install it from the App Store on this Apple TV, then try again."
            }
            notices[title.id] = message
            if message != nil, paths[tab]?.last?.id != title.id {
                paths[tab, default: []].append(title)
            }
        }
    }
}

struct RootView: View {
    @ObservedObject var store: CatalogStore
    @ObservedObject var prefs: Prefs
    @StateObject private var model: AppModel

    init(store: CatalogStore, prefs: Prefs) {
        self.store = store
        self.prefs = prefs
        _model = StateObject(wrappedValue: AppModel(store: store, prefs: prefs))
    }

    var body: some View {
        ZStack {
            Holiday.ink.ignoresSafeArea()
            if store.catalog == nil {
                Wordmark(size: 150)
            } else {
                TabView(selection: $model.tab) {
                    tab(.search, "Search", systemImage: "magnifyingglass") { SearchView() }
                    tab(.home, "Home") { BrowseView(section: .home) }
                    tab(.movies, "Movies") { BrowseView(section: .movies) }
                    tab(.shows, "TV Shows") { BrowseView(section: .shows) }
                    tab(.hallmark, "Hallmark") { BrowseView(section: .hallmark) }
                    tab(.myList, "My List") { BrowseView(section: .myList) }
                    tab(.settings, "Settings", systemImage: "gearshape") { SettingsView() }
                }
            }
            if prefs.snowEnabled {
                Snowfall().ignoresSafeArea().allowsHitTesting(false)
            }
        }
        .environmentObject(model)
        .environmentObject(prefs)
        .onAppear(perform: applyScreenshotArguments)
        .onChange(of: store.catalog?.version) { _, _ in applyScreenshotArguments() }
    }

    @ViewBuilder
    private func tab<V: View>(_ tab: AppModel.Tab, _ label: String, systemImage: String? = nil,
                              @ViewBuilder content: () -> V) -> some View {
        NavigationStack(path: model.path(tab)) {
            content()
                .navigationDestination(for: Title.self) { DetailView(title: $0) }
        }
        .tabItem {
            // Icon-only for Search and Settings, as in Apple's own apps; their labels get cut off.
            if let systemImage { Image(systemName: systemImage).accessibilityLabel(label) } else { Text(label) }
        }
        .tag(tab)
    }

    // Apple TV's tab bar holds seven tabs; free titles have their own rows on Home.

    /// For CI screenshots: `-tab shows` picks a tab, `-detail <id>` opens a title page.
    private func applyScreenshotArguments() {
        let defaults = UserDefaults.standard
        if let t = defaults.string(forKey: "tab"), let tab = AppModel.Tab(rawValue: t) { model.tab = tab }
        if let id = defaults.string(forKey: "detail"), model.paths[model.tab]?.isEmpty ?? true,
           let title = store.catalog?.titles.first(where: { $0.id == id }) {
            model.open(title)
        }
    }
}
