import SwiftUI

extension Color {
    init(hex: UInt32, alpha: Double = 1) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: alpha)
    }
}

/// Same palette as the Fire TV app (ui/Theme.kt).
enum Holiday {
    static let ink = Color(hex: 0x09090B)
    static let surface = Color(hex: 0x1B1B20)
    static let crimson = Color(hex: 0xE21A3A)
    static let gold = Color(hex: 0xF4C25B)
    static let snow = Color(hex: 0xF5F5F7)
    static let frost = Color(hex: 0xB4B4BC)
    static let mist = Color(hex: 0x7C7C86)

    /// Base colors for the generated artwork used when a title has no image.
    static let cardPalettes: [[Color]] = [
        [Color(hex: 0x8E1428), Color(hex: 0x2A040B)],
        [Color(hex: 0x15583A), Color(hex: 0x04140D)],
        [Color(hex: 0x1D3F73), Color(hex: 0x060E1E)],
        [Color(hex: 0x8A6018), Color(hex: 0x221603)],
        [Color(hex: 0x5C1F63), Color(hex: 0x16061A)],
        [Color(hex: 0x285F6E), Color(hex: 0x07171C)],
        [Color(hex: 0x8C3B1C), Color(hex: 0x240C04)],
    ]
}

/// Inter (close to Netflix Sans) for text, Bebas Neue for big titles. Sizes are in tvOS points (1920×1080).
enum Typo {
    static func inter(_ size: CGFloat, _ weight: Font.Weight = .regular) -> Font {
        let name: String
        switch weight {
        case .medium: name = "Inter-Medium"
        case .semibold: name = "Inter-SemiBold"
        case .bold: name = "Inter-Bold"
        case .heavy, .black: name = "Inter-ExtraBold"
        default: name = "Inter-Regular"
        }
        return .custom(name, fixedSize: size)
    }

    static func display(_ size: CGFloat) -> Font { .custom("BebasNeue-Regular", fixedSize: size) }
}

/// Stable per-title choice (String.hashValue changes between launches, so don't use it).
func stableHash(_ s: String) -> Int {
    var h: UInt32 = 5381
    for b in s.utf8 { h = (h &* 33) &+ UInt32(b) }
    return Int(h % 1_000_000)
}
