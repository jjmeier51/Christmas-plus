import Foundation

/// A labelled row of titles on a screen.
struct Shelf: Identifiable {
    let id: String
    let label: String
    let titles: [Title]
}

enum Section: String, CaseIterable, Identifiable {
    case home = "Home"
    case movies = "Movies"
    case shows = "TV Shows"
    case hallmark = "Hallmark"
    case free = "Free"
    case music = "Music"
    case myList = "My List"

    var id: String { rawValue }
}

/// Builds the rows for each section. Same rules as the Fire TV app (data/Shelves.kt).
enum Shelves {
    private static let nonVideo: Set<String> = ["music", "ambience", "channel"]

    /// The shows asked for, in the order asked; any others follow alphabetically.
    private static let showOrder = [
        "Lizzie McGuire", "Even Stevens", "Friends", "Seinfeld", "Desperate Housewives",
        "The Office", "How I Met Your Mother",
    ]

    static func build(_ section: Section, all: [Title], myList: Set<String>, myServices: Set<String>) -> [Shelf] {
        let watchable = all.filter { !nonVideo.contains($0.type) && !$0.isEpisode }
        let films = watchable.filter { !$0.isHallmark }
        func genre(_ g: String, _ from: [Title]? = nil) -> [Title] { (from ?? films).filter { $0.genres.contains(g) } }
        let picks = all.filter { $0.pick > 0 }.sorted { $0.pick < $1.pick }
        let episodes = all.filter(\.isEpisode)
        let hallmark = watchable.filter(\.isHallmark)
        let music = all.filter { $0.type == "music" || $0.type == "ambience" }

        var shelves: [Shelf]
        switch section {
        case .home:
            shelves = [
                Shelf(id: "picks", label: "Your Picks", titles: picks),
                Shelf(id: "mylist", label: "My List", titles: all.filter { myList.contains($0.id) }),
                Shelf(id: "featured", label: "Featured This Season", titles: all.filter(\.featured)),
                Shelf(id: "episodes", label: "Holiday Episodes of Your Favorite Shows", titles: byShowThenEpisode(episodes)),
                Shelf(id: "hallmark", label: "Hallmark Christmas", titles: Array(byYearDesc(hallmark).prefix(40))),
                Shelf(id: "classic", label: "Christmas Classics", titles: classicsFirst(genre("classic"))),
                Shelf(id: "family", label: "Family Movie Night", titles: byTitle(genre("family"))),
                Shelf(id: "animated", label: "Animated & Kids", titles: byTitle(unique(genre("animated") + genre("kids")))),
                Shelf(id: "comedy", label: "Holiday Comedies", titles: byTitle(genre("comedy"))),
                Shelf(id: "romance", label: "Holiday Romance", titles: byTitle(genre("romance"))),
                Shelf(id: "specials", label: "TV Specials", titles: byTitle(all.filter { $0.type == "special" })),
                Shelf(id: "new", label: "New This Year", titles: byYearDesc(watchable.filter { ($0.year ?? 0) >= 2025 })),
                Shelf(id: "free", label: "Free to Watch", titles: byTitle(watchable.filter(\.isFree))),
                Shelf(id: "channels", label: "Free 24/7 Holiday Channels", titles: all.filter { $0.type == "channel" }),
                Shelf(id: "music", label: "Music & Yule Logs", titles: music),
            ] + Services.all
                .sorted { Services.order($0.key, mine: myServices) < Services.order($1.key, mine: myServices) }
                .map { Shelf(id: "svc-\($0.key)", label: "On \($0.name)", titles: onService(watchable, $0.key)) }

        case .movies:
            let movies = films.filter { $0.type == "movie" }
            shelves = [
                Shelf(id: "m-picks", label: "Your Picks", titles: picks.filter { $0.type == "movie" }),
                Shelf(id: "m-classic", label: "Classics", titles: classicsFirst(genre("classic", movies))),
                Shelf(id: "m-family", label: "Family", titles: byTitle(genre("family", movies))),
                Shelf(id: "m-comedy", label: "Comedy", titles: byTitle(genre("comedy", movies))),
                Shelf(id: "m-animated", label: "Animated", titles: byTitle(genre("animated", movies))),
                Shelf(id: "m-romance", label: "Romance", titles: byTitle(genre("romance", movies))),
                Shelf(id: "m-drama", label: "Drama", titles: byTitle(genre("drama", movies))),
                Shelf(id: "m-musical", label: "Musicals", titles: byTitle(genre("musical", movies))),
                Shelf(id: "m-new", label: "Newest", titles: byYearDesc(movies.filter { ($0.year ?? 0) >= 2020 })),
                Shelf(id: "m-all", label: "All Movies A–Z", titles: byTitle(movies)),
            ]

        case .shows:
            var order: [String] = []
            var byShow: [String: [Title]] = [:]
            for e in byShowThenEpisode(episodes) {
                let show = e.show ?? ""
                if byShow[show] == nil { order.append(show) }
                byShow[show, default: []].append(e)
            }
            shelves = order.map { Shelf(id: "show-\($0)", label: "\($0) · Holiday Episodes", titles: byShow[$0] ?? []) } + [
                Shelf(id: "s-specials", label: "TV Specials", titles: byTitle(all.filter { $0.type == "special" })),
                Shelf(id: "s-series", label: "Holiday Series", titles: byTitle(all.filter { $0.type == "series" })),
                Shelf(id: "s-shorts", label: "Shorts & Cartoons", titles: byTitle(all.filter { $0.type == "short" })),
            ]

        case .hallmark:
            let mystery = byYearDesc(hallmark.filter { $0.network?.contains("Myster") == true })
            let years = Set(hallmark.map { $0.year ?? 0 }).sorted(by: >)
            shelves = [Shelf(id: "h-mystery", label: "Hallmark Mystery Holiday Movies", titles: mystery)] + years.map { y in
                Shelf(id: "h-\(y)", label: y > 0 ? "Hallmark Christmas \(y)" : "More Hallmark Christmas",
                      titles: byTitle(hallmark.filter { ($0.year ?? 0) == y }))
            }

        case .free:
            shelves = [
                Shelf(id: "f-youtube", label: "Free on YouTube", titles: onService(watchable, "youtube")),
                Shelf(id: "f-tubi", label: "Free on Tubi", titles: onService(watchable, "tubi")),
                Shelf(id: "f-roku", label: "Free on The Roku Channel", titles: onService(watchable, "roku")),
                Shelf(id: "f-plex", label: "Free on Plex", titles: onService(watchable, "plex")),
                Shelf(id: "f-channels", label: "24/7 Holiday Channels", titles: all.filter { $0.type == "channel" }),
                Shelf(id: "f-classic", label: "Free Classics",
                      titles: watchable.filter { $0.isFree && $0.genres.contains("classic") }.sorted { ($0.year ?? 0) < ($1.year ?? 0) }),
                Shelf(id: "f-music", label: "Music & Yule Logs", titles: music),
            ]

        case .music:
            shelves = [
                Shelf(id: "mu-ambience", label: "Yule Logs & Ambience", titles: all.filter { $0.type == "ambience" }),
                Shelf(id: "mu-music", label: "Holiday Music", titles: all.filter { $0.type == "music" }),
                Shelf(id: "mu-channels", label: "Music Channels", titles: all.filter { $0.type == "channel" && $0.genres.contains("music") }),
            ]

        case .myList:
            shelves = [Shelf(id: "l-all", label: "My List", titles: byTitle(all.filter { myList.contains($0.id) }))]
        }
        return shelves.filter { !$0.titles.isEmpty }
    }

    static func search(_ all: [Title], _ query: String) -> [Title] {
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        if q.isEmpty { return [] }
        if q == "free" { return all.filter(\.isFree) }
        if q == "animated" { return all.filter { $0.genres.contains("animated") } }
        func rank(_ t: Title) -> Int { t.title.lowercased().hasPrefix(q) ? 0 : t.title.lowercased().contains(q) ? 1 : 2 }
        return all.filter { t in
            t.title.lowercased().contains(q) ||
                t.description.lowercased().contains(q) ||
                t.genres.contains { $0.contains(q) } ||
                t.sources.contains { Services[$0.service].name.lowercased().contains(q) } ||
                (t.show?.lowercased().contains(q) ?? false) ||
                (t.network?.lowercased().contains(q) ?? false) ||
                t.year.map(String.init) == q
        }.enumerated().sorted { (rank($0.element), $0.offset) < (rank($1.element), $1.offset) }.map { $0.element }
    }

    /// Episodes: the rest of that show. Otherwise titles sharing the most genres.
    static func moreLike(_ all: [Title], _ title: Title, limit: Int = 15) -> [Title] {
        if title.isEpisode { return byShowThenEpisode(all.filter { $0.show == title.show && $0.id != title.id }) }
        let scored = all.filter { !$0.isEpisode && $0.id != title.id }.map { t in
            (t, t.genres.filter { title.genres.contains($0) }.count + (t.type == title.type ? 1 : 0))
        }
        return scored.filter { $0.1 > 1 }.enumerated()
            .sorted { ($1.element.1, $0.offset) < ($0.element.1, $1.offset) }
            .prefix(limit).map { $0.element.0 }
    }

    /// "17 sleeps until Christmas", "Christmas Eve — 1 sleep to go!", "Merry Christmas!"
    static func countdown(year: Int, month: Int, day: Int) -> String {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(identifier: "UTC")!
        func date(_ y: Int, _ m: Int, _ d: Int) -> Date { cal.date(from: DateComponents(year: y, month: m, day: d))! }
        let today = date(year, month, day)
        var xmas = date(year, 12, 25)
        if today > xmas { xmas = date(year + 1, 12, 25) }
        let days = cal.dateComponents([.day], from: today, to: xmas).day ?? 0
        switch days {
        case 0: return "Merry Christmas!"
        case 1: return "Christmas Eve — 1 sleep to go!"
        default: return "\(days) sleeps until Christmas"
        }
    }

    static func countdown(now: Date = Date()) -> String {
        let c = Calendar.current.dateComponents([.year, .month, .day], from: now)
        return countdown(year: c.year!, month: c.month!, day: c.day!)
    }

    // MARK: - Sorting helpers

    private static func showRank(_ show: String?) -> Int { showOrder.firstIndex(of: show ?? "") ?? showOrder.count }

    static func byShowThenEpisode(_ list: [Title]) -> [Title] {
        list.sorted {
            (showRank($0.show), $0.show ?? "", $0.season ?? 0, $0.episode ?? 0) <
                (showRank($1.show), $1.show ?? "", $1.season ?? 0, $1.episode ?? 0)
        }
    }

    private static func sortKey(_ t: Title) -> String {
        var s = t.title
        if s.hasPrefix("The ") { s.removeFirst(4) }
        if s.hasPrefix("A ") { s.removeFirst(2) }
        return s.lowercased()
    }

    private static func byTitle(_ list: [Title]) -> [Title] { list.sorted { sortKey($0) < sortKey($1) } }

    private static func byYearDesc(_ list: [Title]) -> [Title] {
        list.enumerated().sorted { (($1.element.year ?? 0), $0.offset) < (($0.element.year ?? 0), $1.offset) }.map { $0.element }
    }

    /// Well-known feature films first (picks, featured), then the rest by year.
    private static func classicsFirst(_ list: [Title]) -> [Title] {
        list.filter { $0.type != "short" }.enumerated().sorted { a, b in
            let fa = a.element.pick > 0 || a.element.featured ? 0 : 1
            let fb = b.element.pick > 0 || b.element.featured ? 0 : 1
            return (fa, a.element.year ?? 0, a.offset) < (fb, b.element.year ?? 0, b.offset)
        }.map { $0.element }
    }

    private static func onService(_ list: [Title], _ key: String) -> [Title] {
        byTitle(list.filter { $0.sources.contains { $0.service == key } })
    }

    private static func unique(_ list: [Title]) -> [Title] {
        var seen = Set<String>()
        return list.filter { seen.insert($0.id).inserted }
    }
}
