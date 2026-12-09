import SwiftUI

private let suggestions = [
    "Elf", "Santa Clause", "Grinch", "Home Alone", "Friends", "The Office", "Hallmark", "Scrooge", "Animated", "Free",
]

struct SearchView: View {
    @EnvironmentObject private var model: AppModel
    @State private var query = ""

    var body: some View {
        let results = Shelves.search(model.visibleTitles, query)
        ScrollView {
            VStack(alignment: .leading, spacing: 30) {
                if query.isEmpty {
                    Text("Try one of these")
                        .font(Typo.inter(30, .semibold)).foregroundColor(Holiday.frost)
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 24), count: 5), spacing: 24) {
                        ForEach(suggestions, id: \.self) { s in
                            Button(s) { query = s }.buttonStyle(ActionButtonStyle())
                        }
                    }
                } else {
                    Text(results.isEmpty ? "No matches for “\(query)”." : "Results for “\(query)”  ·  \(results.count)")
                        .font(Typo.inter(30, .semibold)).foregroundColor(Holiday.frost)
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: cardSize.width), spacing: 30)], alignment: .leading, spacing: 40) {
                        ForEach(results) { t in
                            TitleCard(title: t, onOpen: { model.open($0) })
                        }
                    }
                }
            }
            .padding(.horizontal, contentInset)
            .padding(.vertical, 30)
        }
        .scrollClipDisabled()
        .searchable(text: $query, prompt: "Movies, shows, Hallmark, services…")
        .background(Holiday.ink.ignoresSafeArea())
    }
}
