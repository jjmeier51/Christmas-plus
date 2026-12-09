import SwiftUI

private let spotlightHeight: CGFloat = 600

/// A browse page (Home, Movies, Hallmark…): a spotlight showing whatever title is focused,
/// with rows of cards underneath.
struct BrowseView: View {
    let section: Section
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var prefs: Prefs

    @State private var spotlight: Title?
    @State private var pending: Title?

    var body: some View {
        let all = model.visibleTitles
        let shelves = Shelves.build(section, all: all, myList: prefs.myList, myServices: prefs.myServices)
        let shown = spotlight ?? defaultSpotlight(all, shelves)

        ZStack(alignment: .topLeading) {
            Holiday.ink.ignoresSafeArea()
            if let shown { Backdrop(title: shown) }

            VStack(alignment: .leading, spacing: 0) {
                ZStack(alignment: .bottomLeading) {
                    Color.clear
                    if let shown {
                        SpotlightInfo(title: shown)
                            .padding(.leading, contentInset)
                            .padding(.bottom, 20)
                    }
                }
                .frame(height: spotlightHeight)
                .focusSection()

                if shelves.isEmpty {
                    Text(section == .myList
                         ? "Nothing here yet. Open any title and choose “My List” to save it."
                         : "Nothing to show. Check which services are switched on in Settings.")
                        .font(Typo.inter(30))
                        .foregroundColor(Holiday.frost)
                        .padding(.leading, contentInset)
                        .padding(.top, 40)
                    Spacer()
                } else {
                    ScrollView(.vertical, showsIndicators: false) {
                        LazyVStack(alignment: .leading, spacing: 30) {
                            ForEach(shelves) { shelf in
                                TitleRow(label: shelf.label, titles: shelf.titles,
                                         onFocused: { pending = $0 },
                                         onOpen: { model.open($0) })
                            }
                        }
                        .padding(.bottom, 200)
                    }
                    .scrollClipDisabled()
                }
            }

            CountdownPill(text: Shelves.countdown())
                .frame(maxWidth: .infinity, alignment: .trailing)
                .padding(.trailing, contentInset)
                .padding(.top, 150)
        }
        .ignoresSafeArea(edges: .top)
        // Update the spotlight shortly after focus settles, so scrolling quickly stays smooth.
        .task(id: pending?.id) {
            guard let p = pending else { return }
            try? await Task.sleep(for: .milliseconds(220))
            if !Task.isCancelled { withAnimation(.easeInOut(duration: 0.35)) { spotlight = p } }
        }
    }

    /// Home opens on a featured title that changes daily; other sections on their first title.
    private func defaultSpotlight(_ all: [Title], _ shelves: [Shelf]) -> Title? {
        if section == .home {
            let featured = all.filter(\.featured)
            if !featured.isEmpty {
                let day = Calendar.current.ordinality(of: .day, in: .year, for: Date()) ?? 0
                return featured[day % featured.count]
            }
        }
        return shelves.first?.titles.first
    }
}

/// Title art across the top right, fading into the page.
struct Backdrop: View {
    let title: Title
    var widthFraction: CGFloat = 0.66
    var height: CGFloat = spotlightHeight + 140

    var body: some View {
        GeometryReader { geo in
            TitleArt(title: title, showTitle: false, maxPixel: 1920)
                .frame(width: geo.size.width * widthFraction, height: height)
                .overlay(
                    LinearGradient(stops: [
                        .init(color: Holiday.ink, location: 0),
                        .init(color: Holiday.ink.opacity(0.6), location: 0.35),
                        .init(color: .clear, location: 0.7),
                    ], startPoint: .leading, endPoint: .trailing)
                )
                .overlay(
                    LinearGradient(stops: [
                        .init(color: .clear, location: 0.45),
                        .init(color: Holiday.ink, location: 1),
                    ], startPoint: .top, endPoint: .bottom)
                )
                .frame(maxWidth: .infinity, alignment: .trailing)
                .id(title.id)
                .transition(.opacity)
        }
        .ignoresSafeArea()
    }
}

private struct SpotlightInfo: View {
    let title: Title
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var prefs: Prefs

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            let kicker = title.kicker ?? (title.pick > 0 ? "Your pick" : title.featured ? "Featured" : title.genres.first)
            if let kicker {
                Text(kicker.uppercased())
                    .font(Typo.inter(24, .semibold)).tracking(3)
                    .foregroundColor(Holiday.gold)
                    .lineLimit(1)
                    .padding(.bottom, 6)
            }
            DisplayTitle(text: title.title)
            MetaRow(title: title).padding(.top, 12)
            Text(title.description)
                .font(Typo.inter(28))
                .foregroundColor(Holiday.frost)
                .lineLimit(2)
                .padding(.top, 18)
            HStack(spacing: 24) {
                if let best = model.bestSource(title) {
                    Button { model.play(title, best) } label: {
                        Label("Watch on \(Services[best.service].name)", systemImage: "play.fill")
                    }
                    .buttonStyle(ActionButtonStyle(primary: true))
                }
                Button { model.open(title) } label: {
                    Label("More Info", systemImage: "info.circle")
                }
                .buttonStyle(ActionButtonStyle())
            }
            .padding(.top, 30)
        }
        .frame(width: 1120, alignment: .leading)
    }
}
