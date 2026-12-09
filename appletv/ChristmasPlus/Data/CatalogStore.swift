import Foundation

/// Loads the catalog bundled with the app, then checks GitHub for a newer one
/// (the same file the Fire TV app reads), caching it for next time.
@MainActor
final class CatalogStore: ObservableObject {
    @Published private(set) var catalog: Catalog?

    static let remoteURL = URL(string: "https://raw.githubusercontent.com/jjmeier51/Christmas-plus/main/app/src/main/assets/catalog.json")!

    private var cacheURL: URL {
        FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("catalog.json")
    }

    func load() async {
        let bundled = Bundle.main.url(forResource: "catalog", withExtension: "json").flatMap(Self.read)
        let cached = Self.read(cacheURL)
        catalog = [bundled, cached].compactMap { $0 }.max { $0.version < $1.version } ?? Catalog()

        // Refresh in the background; keep what we have if offline.
        var request = URLRequest(url: Self.remoteURL, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 15)
        request.setValue("ChristmasPlus-tvOS", forHTTPHeaderField: "User-Agent")
        guard let response = try? await URLSession.shared.data(for: request) else { return }
        let data = response.0
        guard let remote = try? JSONDecoder().decode(Catalog.self, from: data),
              remote.version > (catalog?.version ?? 0), !remote.titles.isEmpty else { return }
        try? data.write(to: cacheURL)
        catalog = remote
    }

    private static func read(_ url: URL) -> Catalog? {
        guard let data = try? Data(contentsOf: url) else { return nil }
        return try? JSONDecoder().decode(Catalog.self, from: data)
    }
}
