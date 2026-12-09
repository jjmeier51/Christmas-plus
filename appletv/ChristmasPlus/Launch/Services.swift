import SwiftUI
import UIKit

/// A streaming service the app can hand off to.
/// - schemes: URL schemes the service's Apple TV app is known to answer to, tried in order
///   when its web link doesn't open the app directly.
struct StreamingService: Identifiable, Hashable {
    let key: String
    let name: String
    let color: Color
    let schemes: [String]
    var free = false

    var id: String { key }
}

enum Services {
    static let all: [StreamingService] = [
        StreamingService(key: "netflix", name: "Netflix", color: Color(hex: 0xE50914), schemes: ["nflx"]),
        StreamingService(key: "prime", name: "Prime Video", color: Color(hex: 0x1A98FF), schemes: ["aiv"]),
        StreamingService(key: "disney", name: "Disney+", color: Color(hex: 0x113CCF), schemes: ["disneyplus"]),
        StreamingService(key: "hulu", name: "Hulu", color: Color(hex: 0x1CE783), schemes: ["hulu"]),
        StreamingService(key: "max", name: "HBO Max", color: Color(hex: 0x5822B4), schemes: ["hbomax", "max"]),
        StreamingService(key: "peacock", name: "Peacock", color: Color(hex: 0xF5C518), schemes: ["peacock", "peacocktv"]),
        StreamingService(key: "paramount", name: "Paramount+", color: Color(hex: 0x0064FF), schemes: ["paramountplus", "cbsaa"]),
        StreamingService(key: "appletv", name: "Apple TV", color: Color(hex: 0xB0B0B0), schemes: ["com.apple.tv", "videos"]),
        StreamingService(key: "youtube", name: "YouTube", color: Color(hex: 0xFF0033), schemes: ["youtube"], free: true),
        StreamingService(key: "tubi", name: "Tubi", color: Color(hex: 0xFF5E1A), schemes: ["tubitv", "tubi"], free: true),
        StreamingService(key: "pluto", name: "Pluto TV", color: Color(hex: 0xFFE01A), schemes: ["plutotv"], free: true),
        StreamingService(key: "hallmark", name: "Hallmark+", color: Color(hex: 0xB08D57), schemes: ["hallmarkplus"]),
        StreamingService(key: "roku", name: "The Roku Channel", color: Color(hex: 0x6C3C97), schemes: ["rokuchannel"], free: true),
        StreamingService(key: "plex", name: "Plex", color: Color(hex: 0xE5A00D), schemes: ["plex"], free: true),
    ]

    private static let byKey = Dictionary(uniqueKeysWithValues: all.map { ($0.key, $0) })

    static subscript(key: String) -> StreamingService {
        byKey[key] ?? StreamingService(key: key, name: key.capitalized, color: .gray, schemes: [])
    }

    /// Display order: the user's services first, then free ones, then the rest.
    static func order(_ key: String, mine: Set<String>) -> Int {
        let idx = all.firstIndex { $0.key == key } ?? 99
        if mine.contains(key) { return idx }
        if byKey[key]?.free == true { return 100 + idx }
        return 200 + idx
    }
}

enum LaunchResult {
    case deepLinked
    case openedApp(StreamingService)
    case notInstalled(StreamingService)
}

/// Opens a title in its service's app: the title's own page if possible, otherwise the app itself.
enum Launcher {
    @MainActor
    static func launch(_ source: Source) async -> LaunchResult {
        let service = Services[source.service]
        let app = UIApplication.shared

        // 1. The web link, if the service's app has claimed it (universal link).
        if let url = URL(string: source.url), await app.open(url, options: [.universalLinksOnly: true]) {
            return .deepLinked
        }
        // 2. A title link in the app's own URL scheme, where we know the format.
        for url in deepLinks(source) {
            if await app.open(url) { return .deepLinked }
        }
        // 3. Just open the app.
        for scheme in service.schemes {
            if let url = URL(string: "\(scheme)://"), await app.open(url) { return .openedApp(service) }
        }
        return .notInstalled(service)
    }

    private static func deepLinks(_ source: Source) -> [URL] {
        var links: [String] = []
        switch source.service {
        case "netflix":
            if let id = firstMatch(#"netflix\.com/(?:title|watch)/(\d+)"#, in: source.url) {
                links = ["nflx://www.netflix.com/title/\(id)", "nflx://www.netflix.com/watch/\(id)"]
            }
        case "youtube":
            if let id = youTubeID(source.url) {
                links = ["youtube://www.youtube.com/watch?v=\(id)", "youtube://watch/\(id)"]
            }
        case "disney", "hulu", "max", "peacock", "paramount", "tubi", "plex":
            // These apps generally accept their web path under their own scheme.
            if let url = URL(string: source.url), let scheme = Services[source.service].schemes.first {
                let path = url.path + (url.query.map { "?\($0)" } ?? "")
                links = ["\(scheme)://\(url.host ?? "")\(path)"]
            }
        default:
            break
        }
        return links.compactMap(URL.init(string:))
    }

    private static func firstMatch(_ pattern: String, in s: String) -> String? {
        guard let re = try? NSRegularExpression(pattern: pattern),
              let m = re.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)),
              let r = Range(m.range(at: 1), in: s) else { return nil }
        return String(s[r])
    }
}
