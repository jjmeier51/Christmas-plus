import SwiftUI

/// Notes that only repeat the episode number, already shown above.
private let episodeNote = try! NSRegularExpression(pattern: #"^Season \d+, Episode \d+\.?$"#)

/// Full-screen title page: backdrop art, details, a button per service and related titles.
struct DetailView: View {
    let title: Title
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var prefs: Prefs

    var body: some View {
        let sources = title.sources.sorted {
            Services.order($0.service, mine: prefs.myServices) < Services.order($1.service, mine: prefs.myServices)
        }
        let related = Shelves.moreLike(model.visibleTitles, title)
        let note = sources.compactMap(\.note).first {
            episodeNote.firstMatch(in: $0, range: NSRange($0.startIndex..., in: $0)) == nil
        }

        ZStack(alignment: .topLeading) {
            Holiday.ink.ignoresSafeArea()
            Backdrop(title: title, widthFraction: 0.78, height: 1080)

            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 0) {
                    VStack(alignment: .leading, spacing: 0) {
                        Wordmark(size: 44).padding(.bottom, 40)
                        if let kicker = title.kicker {
                            Text(kicker.uppercased())
                                .font(Typo.inter(24, .semibold)).tracking(3)
                                .foregroundColor(Holiday.gold)
                                .padding(.bottom, 6)
                        }
                        DisplayTitle(text: title.title, large: 150, small: 104, limit: 20)
                        if title.isEpisode, let show = title.show, let s = title.season, let e = title.episode {
                            Text("\(show) — Season \(s), Episode \(e)")
                                .font(Typo.inter(34, .semibold))
                                .foregroundColor(Holiday.snow)
                        }
                        MetaRow(title: title).padding(.top, 18)
                        if !title.genres.isEmpty {
                            Text(title.genres.map(\.capitalized).joined(separator: "  ·  "))
                                .font(Typo.inter(26, .medium))
                                .foregroundColor(Holiday.mist)
                                .padding(.top, 10)
                        }
                        Text(title.description)
                            .font(Typo.inter(32))
                            .foregroundColor(Holiday.snow.opacity(0.9))
                            .lineLimit(5)
                            .padding(.top, 24)

                        if sources.isEmpty {
                            Text("Not streaming on any supported service right now.")
                                .font(Typo.inter(28)).foregroundColor(Holiday.frost)
                                .padding(.top, 30)
                        }
                        HStack(spacing: 24) {
                            ForEach(Array(sources.enumerated()), id: \.offset) { i, src in
                                let service = Services[src.service]
                                Button { model.play(title, src) } label: {
                                    if i == 0 {
                                        Label("Watch on \(service.name)", systemImage: "play.fill")
                                    } else {
                                        Text(service.name)
                                    }
                                }
                                .buttonStyle(ActionButtonStyle(primary: i == 0))
                            }
                            Button { prefs.toggleList(title.id) } label: {
                                Label("My List", systemImage: prefs.myList.contains(title.id) ? "checkmark" : "plus")
                            }
                            .buttonStyle(ActionButtonStyle())
                        }
                        .padding(.top, 40)
                        .focusSection()

                        if let note {
                            Text(note).font(Typo.inter(24)).foregroundColor(Holiday.frost).padding(.top, 18)
                        }
                        if let message = model.notice(for: title) {
                            Text(message)
                                .font(Typo.inter(28))
                                .foregroundColor(Holiday.snow)
                                .padding(.horizontal, 30).padding(.vertical, 20)
                                .background(Color.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 12))
                                .padding(.top, 24)
                        }
                    }
                    .frame(width: 1300, alignment: .leading)
                    .padding(.leading, 128)
                    .padding(.top, 90)
                    .frame(minHeight: 800, alignment: .bottom)

                    if !related.isEmpty {
                        TitleRow(
                            label: title.isEpisode && title.show != nil ? "More from \(title.show!)" : "More Like This",
                            titles: related,
                            onOpen: { model.open($0) }
                        )
                        .padding(.top, 50)
                        .padding(.leading, 128 - contentInset)
                    }
                }
                .padding(.bottom, 120)
            }
            .scrollClipDisabled()
        }
        .ignoresSafeArea()
    }
}
