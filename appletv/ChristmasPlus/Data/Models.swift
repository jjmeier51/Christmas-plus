import Foundation

/// The whole content list. The same catalog.json the Fire TV app uses.
struct Catalog: Codable {
    var version: Int
    var updated: String
    var titles: [Title]

    init(version: Int = 1, updated: String = "", titles: [Title] = []) {
        self.version = version
        self.updated = updated
        self.titles = titles
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        version = try c.decodeIfPresent(Int.self, forKey: .version) ?? 1
        updated = try c.decodeIfPresent(String.self, forKey: .updated) ?? ""
        titles = try c.decodeIfPresent([Title].self, forKey: .titles) ?? []
    }
}

/// Where a title can be watched: a service key (see Services.swift) and a link into that service.
struct Source: Codable, Hashable {
    let service: String
    let url: String
    let note: String?
}

/// One movie, show, episode, special, music video or yule log.
struct Title: Codable, Hashable, Identifiable {
    let id: String
    let title: String
    let year: Int?
    /// movie | series | special | short | music | ambience | channel | episode
    let type: String
    let genres: [String]
    let rating: String?
    let runtimeMinutes: Int?
    let description: String
    let sources: [Source]
    let image: String?
    let featured: Bool
    /// Position in the user's own picks list (1 = first); 0 if not a pick.
    let pick: Int
    let show: String?
    let season: Int?
    let episode: Int?
    let network: String?

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        title = try c.decode(String.self, forKey: .title)
        year = try c.decodeIfPresent(Int.self, forKey: .year)
        type = try c.decodeIfPresent(String.self, forKey: .type) ?? "movie"
        genres = try c.decodeIfPresent([String].self, forKey: .genres) ?? []
        rating = try c.decodeIfPresent(String.self, forKey: .rating)
        runtimeMinutes = try c.decodeIfPresent(Int.self, forKey: .runtimeMinutes)
        description = try c.decodeIfPresent(String.self, forKey: .description) ?? ""
        sources = try c.decodeIfPresent([Source].self, forKey: .sources) ?? []
        image = try c.decodeIfPresent(String.self, forKey: .image)
        featured = try c.decodeIfPresent(Bool.self, forKey: .featured) ?? false
        pick = try c.decodeIfPresent(Int.self, forKey: .pick) ?? 0
        show = try c.decodeIfPresent(String.self, forKey: .show)
        season = try c.decodeIfPresent(Int.self, forKey: .season)
        episode = try c.decodeIfPresent(Int.self, forKey: .episode)
        network = try c.decodeIfPresent(String.self, forKey: .network)
    }

    var isEpisode: Bool { type == "episode" }
    var isHallmark: Bool { network?.localizedCaseInsensitiveContains("Hallmark") == true }
    var isFree: Bool { sources.contains { Title.freeServices.contains($0.service) } }

    /// "S7 E10", for episodes.
    var episodeCode: String? {
        guard let season, let episode else { return nil }
        return "S\(season) E\(episode)"
    }

    /// Best image to show for this title, if any.
    var imageURL: URL? {
        if let image { return URL(string: image) }
        for s in sources where s.service == "youtube" {
            if let id = youTubeID(s.url) { return URL(string: "https://i.ytimg.com/vi/\(id)/hqdefault.jpg") }
        }
        return nil
    }

    var metaLine: String {
        var parts: [String] = []
        if let year { parts.append(String(year)) }
        if let rating { parts.append(rating) }
        if let m = runtimeMinutes { parts.append(m >= 60 ? "\(m / 60)h \(m % 60)m" : "\(m)m") }
        if !isEpisode { parts.append(Title.typeLabels[type] ?? type.capitalized) }
        return parts.joined(separator: "  •  ")
    }

    /// Short label shown above a title, e.g. "FRIENDS · S7 E10" or "HALLMARK CHANNEL".
    var kicker: String? {
        if isEpisode { return [show, episodeCode].compactMap { $0 }.joined(separator: "  ·  ") }
        return network
    }

    static let freeServices: Set<String> = ["youtube", "tubi", "pluto", "roku", "plex"]
    static let typeLabels = [
        "movie": "Movie", "series": "Series", "special": "TV Special", "short": "Short",
        "music": "Music", "ambience": "Ambience", "channel": "Live Channel", "episode": "Episode",
    ]
}

private let ytPatterns = [
    #"[?&]v=([A-Za-z0-9_-]{11})"#,
    #"youtu\.be/([A-Za-z0-9_-]{11})"#,
    #"youtube\.com/(?:embed|shorts|live)/([A-Za-z0-9_-]{11})"#,
].compactMap { try? NSRegularExpression(pattern: $0) }

func youTubeID(_ url: String) -> String? {
    let range = NSRange(url.startIndex..., in: url)
    for re in ytPatterns {
        if let m = re.firstMatch(in: url, range: range), let r = Range(m.range(at: 1), in: url) {
            return String(url[r])
        }
    }
    return nil
}
