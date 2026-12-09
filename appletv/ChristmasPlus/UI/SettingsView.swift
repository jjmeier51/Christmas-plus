import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var prefs: Prefs

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Heading("My services")
                Text("Switch on the services you subscribe to. They come first on every title, and you can hide the rest below.")
                    .font(Typo.inter(26)).foregroundColor(Holiday.frost)
                    .padding(.bottom, 10)
                ForEach(Services.all) { s in
                    ToggleRow(label: s.name + (s.free ? "  ·  Free" : ""),
                              detail: nil,
                              on: prefs.hasService(s.key),
                              dot: s.color) { prefs.toggleService(s.key) }
                }
                Heading("Display").padding(.top, 30)
                ToggleRow(label: "Only show titles on my services",
                          detail: "Hide titles you can't watch with the services above",
                          on: prefs.onlyMyServices) { prefs.onlyMyServices.toggle() }
                ToggleRow(label: "Falling snow", detail: "A little snow drifting over the screen",
                          on: prefs.snowEnabled) { prefs.snowEnabled.toggle() }
                Heading("About").padding(.top, 30)
                let cat = model.store.catalog ?? Catalog()
                let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""
                Text("Christmas+ \(version)  ·  Catalog v\(cat.version)\(cat.updated.isEmpty ? "" : " (updated \(cat.updated))")  ·  \(cat.titles.count) titles\nChristmas+ doesn't play or store video. Each title opens in the official app for its service. What's on each service changes often, so a few links may go stale.")
                    .font(Typo.inter(24)).foregroundColor(Holiday.frost)
                    .frame(width: 1400, alignment: .leading)
            }
            .frame(width: 1400, alignment: .leading)
            .padding(.horizontal, contentInset)
            .padding(.vertical, 40)
        }
        .scrollClipDisabled()
        .background(Holiday.ink.ignoresSafeArea())
    }
}

private struct Heading: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View {
        Text(text.uppercased()).font(Typo.inter(22, .semibold)).tracking(3).foregroundColor(Holiday.gold)
    }
}

private struct ToggleRow: View {
    let label: String
    let detail: String?
    let on: Bool
    var dot: Color?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            RowBody(label: label, detail: detail, on: on, dot: dot)
        }
        .buttonStyle(BareButtonStyle())
    }

    private struct RowBody: View {
        let label: String
        let detail: String?
        let on: Bool
        let dot: Color?
        @Environment(\.isFocused) private var focused

        var body: some View {
            HStack(spacing: 24) {
                if let dot { Circle().fill(dot).frame(width: 22, height: 22) }
                VStack(alignment: .leading, spacing: 4) {
                    Text(label).font(Typo.inter(30, .semibold))
                    if let detail { Text(detail).font(Typo.inter(22)).opacity(0.65) }
                }
                Spacer()
                Capsule()
                    .fill(on ? Holiday.crimson : Color.gray.opacity(0.45))
                    .frame(width: 84, height: 46)
                    .overlay(Circle().fill(.white).padding(6), alignment: on ? .trailing : .leading)
            }
            .foregroundColor(focused ? Holiday.ink : Holiday.snow)
            .padding(.horizontal, 36).padding(.vertical, 22)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(focused ? Holiday.snow : Color.white.opacity(0.05))
            )
            .scaleEffect(focused ? 1.02 : 1)
            .animation(.easeOut(duration: 0.15), value: focused)
        }
    }
}
