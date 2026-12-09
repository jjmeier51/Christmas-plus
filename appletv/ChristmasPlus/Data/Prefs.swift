import Foundation

/// The viewer's settings, kept in UserDefaults.
@MainActor
final class Prefs: ObservableObject {
    private let defaults = UserDefaults.standard

    @Published var myServices: Set<String> { didSet { defaults.set(Array(myServices), forKey: "services") } }
    @Published var onlyMyServices: Bool { didSet { defaults.set(onlyMyServices, forKey: "only_mine") } }
    @Published var snowEnabled: Bool { didSet { defaults.set(snowEnabled, forKey: "snow") } }
    @Published var myList: Set<String> { didSet { defaults.set(Array(myList), forKey: "my_list") } }

    init() {
        myServices = Set(defaults.stringArray(forKey: "services") ?? [])
        onlyMyServices = defaults.bool(forKey: "only_mine")
        snowEnabled = defaults.object(forKey: "snow") as? Bool ?? true
        myList = Set(defaults.stringArray(forKey: "my_list") ?? [])
    }

    var hasChosenServices: Bool { !myServices.isEmpty }

    /// With nothing chosen yet, every service counts as "mine".
    func hasService(_ key: String) -> Bool { myServices.isEmpty || myServices.contains(key) }

    func toggleService(_ key: String) {
        var base = myServices.isEmpty ? Set(Services.all.map(\.key)) : myServices
        if base.contains(key) { base.remove(key) } else { base.insert(key) }
        myServices = base
    }

    func toggleList(_ id: String) {
        if myList.contains(id) { myList.remove(id) } else { myList.insert(id) }
    }

    func isVisible(_ title: Title) -> Bool {
        !onlyMyServices || !hasChosenServices || title.sources.contains { myServices.contains($0.service) }
    }
}
