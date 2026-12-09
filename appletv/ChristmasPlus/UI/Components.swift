import SwiftUI

let cardSize = CGSize(width: 432, height: 243)
let contentInset: CGFloat = 90

/// CHRISTMAS+ wordmark in the display face.
struct Wordmark: View {
    var size: CGFloat = 68
    var body: some View {
        (Text("CHRISTMAS").foregroundColor(Holiday.crimson) + Text("+").foregroundColor(Holiday.gold))
            .font(Typo.display(size))
            .tracking(2)
    }
}

/// Artwork for a title: its image if it has one, otherwise a designed title card.
struct TitleArt: View {
    let title: Title
    var showTitle = true

    private static let ornaments = ["❄", "✦", "❅", "✧", "❆"]

    var body: some View {
        let palette = Holiday.cardPalettes[stableHash(title.id) % Holiday.cardPalettes.count]
        ZStack(alignment: .bottomLeading) {
            LinearGradient(colors: palette, startPoint: .topLeading, endPoint: .bottomTrailing)
            if let url = title.imageURL {
                AsyncImage(url: url, transaction: Transaction(animation: .easeOut(duration: 0.3))) { phase in
                    if let image = phase.image {
                        image.resizable().aspectRatio(contentMode: .fill)
                    } else {
                        Color.clear
                    }
                }
            } else {
                GeometryReader { geo in
                    Text(Self.ornaments[(stableHash(title.id) / 7) % Self.ornaments.count])
                        .font(.system(size: geo.size.height * 1.0))
                        .foregroundColor(.white.opacity(0.08))
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
                        .padding(.trailing, 12)
                }
                if showTitle {
                    VStack(alignment: .leading, spacing: 2) {
                        if let kicker = title.kicker {
                            Text(kicker.uppercased())
                                .font(Typo.inter(20, .semibold)).tracking(2)
                                .foregroundColor(Holiday.gold).lineLimit(1)
                        }
                        Text(title.title.uppercased())
                            .font(Typo.display(58)).lineSpacing(-12)
                            .foregroundColor(Holiday.snow).lineLimit(2)
                    }
                    .padding(24)
                }
            }
        }
        .clipped()
    }
}

/// A focus style with no system highlight: each view draws its own focused look.
struct BareButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.97 : 1)
    }
}

/// A 16:9 card with the title underneath, like a streaming app row.
struct TitleCard: View {
    let title: Title
    var onFocused: (Title) -> Void = { _ in }
    let onOpen: (Title) -> Void

    @FocusState private var focused: Bool

    var body: some View {
        Button { onOpen(title) } label: {
            VStack(alignment: .leading, spacing: focused ? 22 : 14) {
                TitleArt(title: title)
                    .frame(width: cardSize.width, height: cardSize.height)
                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(Holiday.snow, lineWidth: focused ? 5 : 0)
                    )
                    .shadow(color: .black.opacity(focused ? 0.6 : 0), radius: 24, y: 12)
                    .scaleEffect(focused ? 1.08 : 1)
                Text(title.isEpisode ? [title.episodeCode, title.title].compactMap { $0 }.joined(separator: "  ·  ") : title.title)
                    .font(Typo.inter(26, .medium))
                    .foregroundColor(focused ? Holiday.snow : Holiday.mist)
                    .lineLimit(1)
                    .frame(width: cardSize.width, alignment: .leading)
            }
            .animation(.easeOut(duration: 0.18), value: focused)
        }
        .buttonStyle(BareButtonStyle())
        .focused($focused)
        .onChange(of: focused) { _, isFocused in
            if isFocused { onFocused(title) }
        }
    }
}

/// A labelled horizontal row of title cards.
struct TitleRow: View {
    let label: String
    let titles: [Title]
    var onFocused: (Title) -> Void = { _ in }
    let onOpen: (Title) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(Typo.inter(34, .semibold))
                .foregroundColor(Holiday.snow)
                .padding(.leading, contentInset)
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(alignment: .top, spacing: 30) {
                    ForEach(titles) { t in
                        TitleCard(title: t, onFocused: onFocused, onOpen: onOpen)
                    }
                }
                .padding(.horizontal, contentInset)
                .padding(.vertical, 26)
            }
            .scrollClipDisabled()
        }
        .focusSection()
    }
}

/// White when focused, glass otherwise (Netflix-style action button).
struct ActionButtonStyle: ButtonStyle {
    var primary = false

    func makeBody(configuration: Configuration) -> some View {
        StyledBody(configuration: configuration, primary: primary)
    }

    private struct StyledBody: View {
        let configuration: Configuration
        let primary: Bool
        @Environment(\.isFocused) private var focused

        var body: some View {
            configuration.label
                .font(Typo.inter(30, .semibold))
                .foregroundColor(focused ? Holiday.ink : Holiday.snow)
                .padding(.horizontal, 42)
                .frame(height: 86)
                .background(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(focused ? Holiday.snow : Color.white.opacity(primary ? 0.24 : 0.13))
                )
                .scaleEffect(focused ? 1.05 : (configuration.isPressed ? 0.97 : 1))
                .animation(.easeOut(duration: 0.15), value: focused)
        }
    }
}

/// Year · rating · runtime, plus a gold FREE tag when it costs nothing to watch.
struct MetaRow: View {
    let title: Title
    var body: some View {
        HStack(spacing: 18) {
            if title.isFree {
                Text("FREE")
                    .font(Typo.inter(22, .bold))
                    .foregroundColor(Holiday.ink)
                    .padding(.horizontal, 14).padding(.vertical, 5)
                    .background(Holiday.gold, in: RoundedRectangle(cornerRadius: 6))
            }
            Text(title.metaLine)
                .font(Typo.inter(28, .semibold))
                .foregroundColor(Holiday.snow.opacity(0.85))
                .lineLimit(1)
        }
    }
}

struct CountdownPill: View {
    let text: String
    var body: some View {
        HStack(spacing: 14) {
            Text("❄").foregroundColor(Holiday.gold)
            Text(text).foregroundColor(Holiday.snow)
        }
        .font(Typo.inter(26, .medium))
        .padding(.horizontal, 30).padding(.vertical, 14)
        .background(Color.black.opacity(0.45), in: Capsule())
    }
}

/// Big condensed title text that shrinks for long names.
struct DisplayTitle: View {
    let text: String
    var large: CGFloat = 124
    var small: CGFloat = 88
    var limit = 22

    var body: some View {
        let big = text.count <= limit
        Text(text.uppercased())
            .font(Typo.display(big ? large : small))
            .lineSpacing(big ? -large * 0.12 : -small * 0.1)
            .foregroundColor(Holiday.snow)
            .lineLimit(2)
            .minimumScaleFactor(0.7)
    }
}
